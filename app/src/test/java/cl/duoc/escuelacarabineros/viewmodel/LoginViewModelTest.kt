package cl.duoc.escuelacarabineros.viewmodel

import cl.duoc.escuelacarabineros.MainDispatcherRule
import cl.duoc.escuelacarabineros.data.local.entity.DocenteEntity
import cl.duoc.escuelacarabineros.data.repository.AuthRepository
import cl.duoc.escuelacarabineros.data.repository.ResultadoAuth
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LoginViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val auth: AuthRepository = mockk()
    private val vm = LoginViewModel(auth)

    @Test
    fun `campos vacios muestran errores y no llaman al repositorio`() = runTest {
        vm.login()
        assertNotNull(vm.uiState.value.correoError)
        assertNotNull(vm.uiState.value.passwordError)
        coVerify(exactly = 0) { auth.login(any(), any()) }
    }

    @Test
    fun `login correcto`() = runTest {
        coEvery { auth.login(any(), any()) } returns ResultadoAuth.Exito(DocenteEntity(1, "Demo", "docente@esfocar.cl", "x", "Docente"))
        vm.usarCuentaDemo()
        assertTrue(vm.uiState.value.formularioValido)
        vm.login()
        assertTrue(vm.uiState.value.loginExitoso)
        assertFalse(vm.uiState.value.cargando)
    }

    @Test
    fun `login con error muestra el mensaje`() = runTest {
        coEvery { auth.login(any(), any()) } returns ResultadoAuth.Error("Contraseña incorrecta")
        vm.usarCuentaAdmin()
        assertEquals(AuthRepository.CORREO_ADMIN, vm.uiState.value.correo)
        vm.login()
        assertEquals("Contraseña incorrecta", vm.uiState.value.errorGeneral)
        assertFalse(vm.uiState.value.loginExitoso)
    }

    @Test
    fun `correo invalido`() {
        vm.onCorreoChange("correo-malo")
        vm.onPasswordChange("abc")
        assertNotNull(vm.uiState.value.correoError)
        assertFalse(vm.uiState.value.formularioValido)
    }
}
