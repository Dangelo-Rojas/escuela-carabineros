package cl.duoc.escuelacarabineros.viewmodel

import cl.duoc.escuelacarabineros.MainDispatcherRule
import cl.duoc.escuelacarabineros.data.local.entity.DocenteEntity
import cl.duoc.escuelacarabineros.data.repository.AuthRepository
import cl.duoc.escuelacarabineros.data.repository.ResultadoAuth
import cl.duoc.escuelacarabineros.model.RolDocente
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RegistroViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val auth: AuthRepository = mockk()
    private val vm = RegistroViewModel(auth)

    private fun llenar() {
        vm.onNombreChange("Ana Soto")
        vm.onCorreoChange("ana@esfocar.cl")
        vm.onPasswordChange("abc123")
        vm.onConfirmacionChange("abc123")
        vm.onRolChange(RolDocente.INSTRUCTOR)
        vm.onPreguntaChange("¿En qué ciudad naciste?")
        vm.onRespuestaChange("Talca")
    }

    @Test
    fun `formulario vacio muestra errores en todos los campos`() = runTest {
        vm.registrar()
        with(vm.uiState.value) {
            assertNotNull(nombreError); assertNotNull(correoError); assertNotNull(passwordError)
            assertNotNull(confirmacionError); assertNotNull(preguntaError); assertNotNull(respuestaError)
        }
        coVerify(exactly = 0) { auth.registrar(any(), any(), any(), any(), any(), any()) }
    }

    @Test
    fun `registro valido queda enviado`() = runTest {
        coEvery { auth.registrar(any(), any(), any(), any(), any(), any()) } returns
            ResultadoAuth.Exito(DocenteEntity(5, "Ana Soto", "ana@esfocar.cl", "x", "Instructor", activo = false))
        llenar()
        vm.registrar()
        assertTrue(vm.uiState.value.registrado)
        coVerify { auth.registrar("Ana Soto", "ana@esfocar.cl", "abc123", RolDocente.INSTRUCTOR, "¿En qué ciudad naciste?", "Talca") }
    }

    @Test
    fun `error del repositorio se muestra`() = runTest {
        coEvery { auth.registrar(any(), any(), any(), any(), any(), any()) } returns ResultadoAuth.Error("Ya existe una cuenta con ese correo")
        llenar()
        vm.registrar()
        assertFalse(vm.uiState.value.registrado)
        assertEquals("Ya existe una cuenta con ese correo", vm.uiState.value.errorGeneral)
    }

    @Test
    fun `contrasenas distintas y revalidacion`() {
        vm.onConfirmacionChange("abc124")
        vm.onPasswordChange("abc123")
        assertNotNull(vm.uiState.value.confirmacionError)
        vm.onConfirmacionChange("abc123")
        assertNull(vm.uiState.value.confirmacionError)
    }
}
