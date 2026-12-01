package cl.duoc.escuelacarabineros.viewmodel

import androidx.lifecycle.SavedStateHandle
import cl.duoc.escuelacarabineros.MainDispatcherRule
import cl.duoc.escuelacarabineros.data.local.entity.DocenteEntity
import cl.duoc.escuelacarabineros.data.repository.AuthRepository
import cl.duoc.escuelacarabineros.data.repository.ResultadoAuth
import cl.duoc.escuelacarabineros.model.RolDocente
import cl.duoc.escuelacarabineros.navigation.Rutas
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

class CuentaFormViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val auth: AuthRepository = mockk()
    private val docente = DocenteEntity(2, "Docente Demo", "docente@esfocar.cl", "x", "Instructor")

    private fun nuevo() = CuentaFormViewModel(SavedStateHandle(), auth)
    private fun editar(id: Long) = CuentaFormViewModel(SavedStateHandle(mapOf(Rutas.ARG_CUENTA_ID to id)), auth)

    private fun llenar(vm: CuentaFormViewModel, password: String = "abc123", confirmacion: String = password) {
        vm.onNombreChange("Ana Soto")
        vm.onCorreoChange("ana@esfocar.cl")
        vm.onPasswordChange(password)
        vm.onConfirmacionChange(confirmacion)
        vm.onRolChange(RolDocente.INSTRUCTOR)
    }

    @Test
    fun `crear cuenta valida`() = runTest {
        coEvery { auth.crearCuenta(any(), any(), any(), any()) } returns ResultadoAuth.Exito(docente)
        val vm = nuevo()
        assertFalse(vm.uiState.value.esEdicion)
        llenar(vm)
        vm.guardar()
        assertTrue(vm.uiState.value.guardado)
        coVerify { auth.crearCuenta("Ana Soto", "ana@esfocar.cl", "abc123", RolDocente.INSTRUCTOR) }
    }

    @Test
    fun `formulario vacio muestra errores`() = runTest {
        val vm = nuevo()
        vm.guardar()
        with(vm.uiState.value) {
            assertNotNull(nombreError); assertNotNull(correoError); assertNotNull(passwordError); assertNotNull(confirmacionError)
        }
        coVerify(exactly = 0) { auth.crearCuenta(any(), any(), any(), any()) }
    }

    @Test
    fun `contrasenas distintas`() = runTest {
        val vm = nuevo()
        llenar(vm, "abc123", "abc124")
        vm.onPasswordChange("abc125") // revalida la confirmación ya escrita
        assertNotNull(vm.uiState.value.confirmacionError)
    }

    @Test
    fun `error del repositorio se muestra`() = runTest {
        coEvery { auth.crearCuenta(any(), any(), any(), any()) } returns ResultadoAuth.Error("Ya existe una cuenta con ese correo")
        val vm = nuevo()
        llenar(vm)
        vm.guardar()
        assertEquals("Ya existe una cuenta con ese correo", vm.uiState.value.errorGeneral)
        assertFalse(vm.uiState.value.guardado)
    }

    @Test
    fun `editar carga la cuenta y permite guardar sin contrasena`() = runTest {
        coEvery { auth.obtenerCuenta(2) } returns docente
        coEvery { auth.actualizarCuenta(any(), any(), any(), any(), any()) } returns ResultadoAuth.Exito(docente)
        val vm = editar(2)
        assertTrue(vm.uiState.value.esEdicion)
        assertEquals("Docente Demo", vm.uiState.value.nombre)
        assertEquals(RolDocente.INSTRUCTOR, vm.uiState.value.rol)
        vm.onPasswordChange("")
        assertNull(vm.uiState.value.passwordError)
        vm.guardar()
        assertTrue(vm.uiState.value.guardado)
        coVerify { auth.actualizarCuenta(docente, "Docente Demo", "docente@esfocar.cl", RolDocente.INSTRUCTOR, "") }
    }

    @Test
    fun `editar una cuenta que no existe`() = runTest {
        coEvery { auth.obtenerCuenta(99) } returns null
        val vm = editar(99)
        assertEquals("La cuenta no existe", vm.uiState.value.errorGeneral)
    }
}
