package cl.duoc.escuelacarabineros.viewmodel

import androidx.lifecycle.SavedStateHandle
import cl.duoc.escuelacarabineros.MainDispatcherRule
import cl.duoc.escuelacarabineros.data.local.entity.CriterioEntity
import cl.duoc.escuelacarabineros.data.local.entity.RubricaConCriterios
import cl.duoc.escuelacarabineros.data.local.entity.RubricaEntity
import cl.duoc.escuelacarabineros.data.repository.CriterioInput
import cl.duoc.escuelacarabineros.data.repository.RubricaRepository
import cl.duoc.escuelacarabineros.data.session.SessionManager
import cl.duoc.escuelacarabineros.model.NivelLogro
import cl.duoc.escuelacarabineros.navigation.Rutas
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class CrearRubricaViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val repo: RubricaRepository = mockk(relaxed = true)
    private val session: SessionManager = mockk()

    @Before
    fun setUp() {
        every { session.docenteId } returns MutableStateFlow(1L)
    }

    private fun nuevo() = CrearRubricaViewModel(SavedStateHandle(), repo, session)

    private fun llenarValido(vm: CrearRubricaViewModel) {
        vm.onNombreChange("Control vehicular")
        vm.onAsignaturaChange("Técnicas Policiales")
        vm.onDescripcionChange("Evaluación práctica")
        val primero = vm.uiState.value.criterios.first().idLocal
        vm.onCriterioDescripcionChange(primero, "Aproximación segura")
        vm.onCriterioPonderacionChange(primero, "60")
        vm.agregarCriterio()
        val segundo = vm.uiState.value.criterios.last().idLocal
        vm.onCriterioDescripcionChange(segundo, "Comunicación")
        vm.onCriterioPonderacionChange(segundo, "40")
        vm.onDescNivelChange(segundo, NivelLogro.LOGRADO, "Se comunica con claridad")
    }

    @Test
    fun `crear rubrica valida`() = runTest {
        val criterios = slot<List<CriterioInput>>()
        coEvery { repo.crear(any(), any(), any(), any(), capture(criterios)) } returns 1
        val vm = nuevo()
        llenarValido(vm)
        assertEquals(100, vm.uiState.value.sumaPonderaciones)
        vm.guardar()
        assertTrue(vm.uiState.value.guardado)
        assertEquals(2, criterios.captured.size)
        assertEquals("Se comunica con claridad", criterios.captured[1].descLogrado)
    }

    @Test
    fun `formulario vacio no guarda`() = runTest {
        val vm = nuevo()
        vm.guardar()
        with(vm.uiState.value) {
            assertNotNull(nombreError); assertNotNull(asignaturaError); assertNotNull(criteriosError)
            assertNotNull(criterios.first().descripcionError)
            assertFalse(guardado)
        }
        coVerify(exactly = 0) { repo.crear(any(), any(), any(), any(), any()) }
    }

    @Test
    fun `ponderaciones que no suman 100`() = runTest {
        val vm = nuevo()
        llenarValido(vm)
        vm.onCriterioPonderacionChange(vm.uiState.value.criterios.first().idLocal, "10")
        vm.guardar()
        assertNotNull(vm.uiState.value.criteriosError)
    }

    @Test
    fun `la ponderacion solo acepta 3 digitos`() {
        val vm = nuevo()
        val id = vm.uiState.value.criterios.first().idLocal
        vm.onCriterioPonderacionChange(id, "1a2b34")
        assertEquals("123", vm.uiState.value.criterios.first().ponderacion)
        assertNotNull(vm.uiState.value.criterios.first().ponderacionError) // mayor a 100
    }

    @Test
    fun `agregar, eliminar y limites de criterios`() {
        val vm = nuevo()
        vm.eliminarCriterio(vm.uiState.value.criterios.first().idLocal)
        assertEquals("La rúbrica necesita al menos un criterio", vm.uiState.value.criteriosError)
        repeat(9) { vm.agregarCriterio() }
        assertEquals(CrearRubricaViewModel.MAX_CRITERIOS, vm.uiState.value.criterios.size)
        vm.agregarCriterio()
        assertNotNull(vm.uiState.value.criteriosError)
        vm.eliminarCriterio(vm.uiState.value.criterios.last().idLocal)
        assertEquals(9, vm.uiState.value.criterios.size)
        assertNull(vm.uiState.value.criteriosError)
    }

    @Test
    fun `repartir ponderacion equitativa`() {
        val vm = nuevo()
        vm.agregarCriterio(); vm.agregarCriterio()
        vm.repartirPonderacionEquitativa()
        assertEquals(listOf("34", "33", "33"), vm.uiState.value.criterios.map { it.ponderacion })
        assertEquals(100, vm.uiState.value.sumaPonderaciones)
    }

    @Test
    fun `descripcion de nivel demasiado larga`() {
        val vm = nuevo()
        val id = vm.uiState.value.criterios.first().idLocal
        vm.onDescNivelChange(id, NivelLogro.ACEPTABLE, "x".repeat(151))
        assertTrue(vm.uiState.value.criterios.first().descNivelesError.containsKey(NivelLogro.ACEPTABLE))
        vm.onDescNivelChange(id, NivelLogro.ACEPTABLE, "ok")
        assertTrue(vm.uiState.value.criterios.first().descNivelesError.isEmpty())
    }

    @Test
    fun `editar carga la rubrica y guarda con actualizar`() = runTest {
        val original = RubricaEntity(id = 5, nombre = "Tiro", asignatura = "Armamento", descripcion = "", docenteId = 1)
        coEvery { repo.obtener(5) } returns RubricaConCriterios(
            original, listOf(CriterioEntity(id = 1, rubricaId = 5, descripcion = "Postura correcta", ponderacion = 100, descLogrado = "Firme"))
        )
        val vm = CrearRubricaViewModel(SavedStateHandle(mapOf(Rutas.ARG_RUBRICA_ID to 5L)), repo, session)
        assertTrue(vm.uiState.value.esEdicion)
        assertEquals("Tiro", vm.uiState.value.nombre)
        assertEquals("Firme", vm.uiState.value.criterios.first().descNiveles[NivelLogro.LOGRADO])
        vm.onNombreChange("Tiro avanzado")
        vm.guardar()
        assertTrue(vm.uiState.value.guardado)
        coVerify { repo.actualizar(original, "Tiro avanzado", "Armamento", "", any()) }
    }

    @Test
    fun `editar una rubrica que no existe`() = runTest {
        coEvery { repo.obtener(9) } returns null
        val vm = CrearRubricaViewModel(SavedStateHandle(mapOf(Rutas.ARG_RUBRICA_ID to 9L)), repo, session)
        assertFalse(vm.uiState.value.cargando)
        assertEquals("", vm.uiState.value.nombre)
    }
}
