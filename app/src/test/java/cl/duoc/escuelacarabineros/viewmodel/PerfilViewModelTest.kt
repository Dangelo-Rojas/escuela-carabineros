package cl.duoc.escuelacarabineros.viewmodel

import cl.duoc.escuelacarabineros.MainDispatcherRule
import cl.duoc.escuelacarabineros.data.local.entity.DocenteEntity
import cl.duoc.escuelacarabineros.data.repository.AuthRepository
import cl.duoc.escuelacarabineros.data.repository.ResultadoAuth
import cl.duoc.escuelacarabineros.data.session.SessionManager
import cl.duoc.escuelacarabineros.model.RolDocente
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class PerfilViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val auth: AuthRepository = mockk()
    private val session: SessionManager = mockk()
    private val cuenta = DocenteEntity(
        2, "Docente Demo", "docente@esfocar.cl", "x", "Docente", preguntaSeguridad = "¿Ciudad?"
    )

    @Before
    fun setUp() {
        every { session.rolActual } returns RolDocente.DOCENTE
        coEvery { auth.obtenerCuentaActual() } returns cuenta
    }

    @Test
    fun `carga los datos de la cuenta y su rol`() = runTest {
        val vm = PerfilViewModel(auth, session)
        with(vm.uiState.value) {
            assertFalse(cargando)
            assertEquals("Docente Demo", nombre)
            assertEquals("¿Ciudad?", pregunta)
            assertEquals(RolDocente.DOCENTE, rol)
            assertFalse(cambiaPassword)
        }
    }

    @Test
    fun `sin cuenta muestra error`() = runTest {
        coEvery { auth.obtenerCuentaActual() } returns null
        val vm = PerfilViewModel(auth, session)
        assertNotNull(vm.uiState.value.errorGeneral)
    }

    @Test
    fun `guardar datos sin cambiar contrasena`() = runTest {
        coEvery { auth.actualizarPerfil(any(), any(), any(), any(), any(), any()) } returns ResultadoAuth.Exito(cuenta)
        val vm = PerfilViewModel(auth, session)
        vm.onNombreChange("Docente Nuevo")
        vm.onPreguntaChange("¿En qué ciudad naciste?")
        vm.onRespuestaChange("Talca")
        vm.guardar()
        assertEquals("Perfil actualizado", vm.uiState.value.mensaje)
        coVerify { auth.actualizarPerfil("Docente Nuevo", "docente@esfocar.cl", "", "", "¿En qué ciudad naciste?", "Talca") }
        vm.mensajeMostrado()
        assertNull(vm.uiState.value.mensaje)
    }

    @Test
    fun `cambiar contrasena exige la actual y la confirmacion`() = runTest {
        val vm = PerfilViewModel(auth, session)
        vm.onNuevaChange("nueva123")
        assertTrue(vm.uiState.value.cambiaPassword)
        vm.guardar()
        assertNotNull(vm.uiState.value.passwordActualError)
        assertNotNull(vm.uiState.value.confirmacionError)
        coVerify(exactly = 0) { auth.actualizarPerfil(any(), any(), any(), any(), any(), any()) }
    }

    @Test
    fun `contrasena actual incorrecta se informa`() = runTest {
        coEvery { auth.actualizarPerfil(any(), any(), any(), any(), any(), any()) } returns
            ResultadoAuth.Error("La contraseña actual no es correcta")
        val vm = PerfilViewModel(auth, session)
        vm.onPasswordActualChange("otra999")
        vm.onNuevaChange("nueva123")
        vm.onConfirmacionChange("nueva123")
        vm.guardar()
        assertEquals("La contraseña actual no es correcta", vm.uiState.value.errorGeneral)
    }

    @Test
    fun `datos invalidos no se guardan`() = runTest {
        val vm = PerfilViewModel(auth, session)
        vm.onNombreChange("A1")
        vm.onCorreoChange("malo")
        vm.onRespuestaChange("ab")
        vm.guardar()
        with(vm.uiState.value) {
            assertNotNull(nombreError); assertNotNull(correoError); assertNotNull(respuestaError)
        }
        coVerify(exactly = 0) { auth.actualizarPerfil(any(), any(), any(), any(), any(), any()) }
    }
}
