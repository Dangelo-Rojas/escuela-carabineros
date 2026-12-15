package cl.duoc.escuelacarabineros.viewmodel

import androidx.lifecycle.SavedStateHandle
import cl.duoc.escuelacarabineros.MainDispatcherRule
import cl.duoc.escuelacarabineros.data.local.entity.CriterioEntity
import cl.duoc.escuelacarabineros.data.local.entity.RubricaConCriterios
import cl.duoc.escuelacarabineros.data.local.entity.RubricaEntity
import cl.duoc.escuelacarabineros.data.local.entity.EstadoEnvio
import cl.duoc.escuelacarabineros.data.local.entity.EvaluacionEntity
import cl.duoc.escuelacarabineros.data.repository.Clima
import cl.duoc.escuelacarabineros.data.repository.ClimaRepository
import cl.duoc.escuelacarabineros.data.repository.EvaluacionRemotaRepository
import cl.duoc.escuelacarabineros.data.repository.EvaluacionRepository
import cl.duoc.escuelacarabineros.data.repository.RubricaRepository
import cl.duoc.escuelacarabineros.data.session.SessionManager
import cl.duoc.escuelacarabineros.model.NivelLogro
import cl.duoc.escuelacarabineros.model.TipoEvaluacion
import cl.duoc.escuelacarabineros.navigation.Rutas
import cl.duoc.escuelacarabineros.utils.FotoStorage
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Pruebas del ViewModel de evaluación: guardado local + POST al microservicio + API del clima. */
class EvaluarViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val rubricaRepo: RubricaRepository = mockk()
    private val evaluacionRepo: EvaluacionRepository = mockk()
    private val fotos: FotoStorage = mockk(relaxed = true)
    private val session: SessionManager = mockk(relaxed = true)
    private val remoto: EvaluacionRemotaRepository = mockk()
    private val climaRepo: ClimaRepository = mockk()

    private val rubrica = RubricaConCriterios(
        rubrica = RubricaEntity(id = 7, nombre = "Tiro", asignatura = "Armamento", descripcion = "", docenteId = 1),
        criterios = listOf(
            CriterioEntity(id = 1, rubricaId = 7, descripcion = "Postura", ponderacion = 50),
            CriterioEntity(id = 2, rubricaId = 7, descripcion = "Precisión", ponderacion = 50)
        )
    )

    @Before
    fun setUp() {
        coEvery { rubricaRepo.obtener(7) } returns rubrica
        coEvery { evaluacionRepo.guardar(any()) } returns 1L
        every { session.ultimaSede } returns ""
        every { session.docenteId } returns MutableStateFlow(1L)
        every { session.correo } returns "docente@esfocar.cl"
    }

    private fun crearViewModel() = EvaluarViewModel(
        SavedStateHandle(mapOf(Rutas.ARG_RUBRICA_ID to 7L)),
        rubricaRepo, evaluacionRepo, fotos, session, remoto, climaRepo
    )

    private fun completarFormulario(vm: EvaluarViewModel) {
        vm.onEvaluadoChange("Juan Pérez")
        vm.onSedeChange("Santiago")
        vm.onNivelSeleccionado(1, NivelLogro.LOGRADO)
        vm.onNivelSeleccionado(2, NivelLogro.ACEPTABLE)
    }

    @Test
    fun `carga la rubrica al iniciar`() {
        val vm = crearViewModel()
        assertEquals(rubrica, vm.uiState.value.rubrica)
        assertFalse(vm.uiState.value.cargando)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `dos llamadas antes de iniciar la corrutina guardan y envian una sola vez`() {
        val cola = StandardTestDispatcher()
        Dispatchers.setMain(cola)
        try {
            coEvery { evaluacionRepo.enviar(1L, remoto) } returns EstadoEnvio.PENDIENTE
            val vm = crearViewModel()
            cola.scheduler.runCurrent()
            vm.guardar() // La validación fallida debe permitir corregir el formulario.
            completarFormulario(vm)

            vm.guardar()
            vm.guardar()
            cola.scheduler.runCurrent()
            vm.guardar()

            assertTrue(vm.uiState.value.guardado)
            coVerify(exactly = 1) { evaluacionRepo.guardar(any()) }
            coVerify(exactly = 1) { evaluacionRepo.enviar(1L, remoto) }
        } finally {
            Dispatchers.setMain(mainRule.dispatcher)
        }
    }

    @Test
    fun `guardar conserva los datos del envío e intenta enviarlo de inmediato`() = runTest {
        val enviado = slot<EvaluacionEntity>()
        coEvery { evaluacionRepo.guardar(capture(enviado)) } returns 1L
        coEvery { evaluacionRepo.enviar(1L, remoto) } returns EstadoEnvio.ENVIADA
        val vm = crearViewModel()
        completarFormulario(vm)

        vm.guardar()

        coVerify(exactly = 1) { evaluacionRepo.guardar(any()) }
        assertEquals("Tiro", enviado.captured.rubricaEnvio)
        assertEquals("docente@esfocar.cl", enviado.captured.correoEnvio)
        assertEquals(EstadoEnvio.PENDIENTE, enviado.captured.estadoEnvio)
        assertTrue(!enviado.captured.claveEnvio.isNullOrBlank())
        assertEquals(80, enviado.captured.porcentajeLogro) // 50 % logrado + 50 % aceptable(60) = 80
        assertTrue(vm.uiState.value.guardado)
        assertEquals("Evaluación guardada y enviada al servidor", vm.uiState.value.avisoServidor)
    }

    @Test
    fun `si el servidor falla la evaluacion igual queda en el telefono`() = runTest {
        coEvery { evaluacionRepo.enviar(1L, remoto) } returns EstadoEnvio.PENDIENTE
        val vm = crearViewModel()
        completarFormulario(vm)

        vm.guardar()

        coVerify(exactly = 1) { evaluacionRepo.guardar(any()) }
        assertTrue(vm.uiState.value.guardado)
        assertTrue(vm.uiState.value.avisoServidor!!.startsWith("Guardada en el teléfono"))
    }

    @Test
    fun `formulario incompleto no guarda ni llama al servidor`() = runTest {
        val vm = crearViewModel()

        vm.guardar()

        assertNotNull(vm.uiState.value.evaluadoError)
        assertNotNull(vm.uiState.value.nivelesError)
        coVerify(exactly = 0) { evaluacionRepo.guardar(any()) }
        coVerify(exactly = 0) { evaluacionRepo.enviar(any(), remoto) }
    }

    @Test
    fun `al obtener la ubicacion consulta el clima de la API externa`() = runTest {
        val clima = Clima(17.0, 50, 8.0, "Despejado")
        coEvery { climaRepo.obtenerClima(-33.4, -70.6) } returns Result.success(clima)
        val vm = crearViewModel()

        vm.onUbicacionObtenida(-33.4, -70.6)

        assertEquals(-33.4, vm.uiState.value.latitud!!, 0.0001)
        assertEquals(clima, vm.uiState.value.clima)
        assertFalse(vm.uiState.value.cargandoClima)
    }

    @Test
    fun `si la API del clima falla se muestra el error`() = runTest {
        coEvery { climaRepo.obtenerClima(any(), any()) } returns Result.failure(Exception("Sin conexión"))
        val vm = crearViewModel()

        vm.cargarClima(1.0, 2.0)

        assertNull(vm.uiState.value.clima)
        assertEquals("Clima no disponible: Sin conexión", vm.uiState.value.climaError)
    }

    @Test
    fun `ubicacion nula no consulta el clima`() = runTest {
        val vm = crearViewModel()

        vm.onUbicacionObtenida(null, null)

        assertNull(vm.uiState.value.latitud)
        coVerify(exactly = 0) { climaRepo.obtenerClima(any(), any()) }
    }

    @Test
    fun `cambios del formulario y mensajes de recursos nativos`() {
        val vm = crearViewModel()
        vm.onTipoChange(TipoEvaluacion.GRUPAL)
        vm.onEvaluadoChange("Grupo A")
        assertNull(vm.uiState.value.evaluadoError)
        vm.onComentarioChange("x".repeat(501))
        assertNotNull(vm.uiState.value.comentarioError)
        vm.onBuscandoUbicacion()
        assertTrue(vm.uiState.value.obteniendoUbicacion)
        vm.onPermisoDenegado("ubicación")
        assertFalse(vm.uiState.value.obteniendoUbicacion)
        assertTrue(vm.uiState.value.mensaje!!.contains("ubicación"))
        vm.onGpsDesactivado()
        assertNotNull(vm.uiState.value.mensaje)
        vm.mensajeMostrado()
        assertNull(vm.uiState.value.mensaje)
    }

    @Test
    fun `quitar foto elimina el archivo`() {
        val vm = crearViewModel()
        vm.quitarFoto()
        assertNull(vm.uiState.value.fotoPath)
        verify { fotos.eliminar(null) }
    }
}
