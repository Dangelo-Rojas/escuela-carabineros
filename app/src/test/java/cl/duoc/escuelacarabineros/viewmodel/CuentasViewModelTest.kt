package cl.duoc.escuelacarabineros.viewmodel

import cl.duoc.escuelacarabineros.MainDispatcherRule
import cl.duoc.escuelacarabineros.data.local.entity.DocenteEntity
import cl.duoc.escuelacarabineros.data.repository.AuthRepository
import cl.duoc.escuelacarabineros.data.session.SessionManager
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class CuentasViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val auth: AuthRepository = mockk()
    private val session: SessionManager = mockk()
    private val admin = DocenteEntity(1, "Admin Esfocar", "admin@esfocar.cl", "x", "Administrador")
    private val docente = DocenteEntity(2, "Docente Demo", "docente@esfocar.cl", "x", "Docente")
    private lateinit var vm: CuentasViewModel

    @Before
    fun setUp() {
        every { session.docenteId } returns MutableStateFlow(1L)
        every { auth.observarCuentas() } returns flowOf(listOf(admin, docente))
        vm = CuentasViewModel(auth, session)
    }

    @Test
    fun `lista y busca cuentas`() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        assertEquals(1L, vm.miId)
        assertEquals(2, vm.uiState.value.cuentas.size)
        vm.onBusquedaChange("docente")
        assertEquals(listOf(docente), vm.uiState.value.cuentas)
    }

    @Test
    fun `activar y desactivar muestran mensaje`() = runTest {
        coEvery { auth.cambiarActivo(any(), any()) } returns null
        vm.cambiarActivo(docente, false)
        assertEquals("Acceso de Docente Demo desactivado", vm.mensaje.value)
        vm.cambiarActivo(docente, true)
        assertEquals("Acceso de Docente Demo activado", vm.mensaje.value)
        vm.mensajeMostrado()
        assertNull(vm.mensaje.value)
    }

    @Test
    fun `regla de negocio se muestra como mensaje`() = runTest {
        coEvery { auth.cambiarActivo(admin, false) } returns "No puedes desactivar tu propia cuenta"
        vm.cambiarActivo(admin, false)
        assertEquals("No puedes desactivar tu propia cuenta", vm.mensaje.value)
    }

    @Test
    fun `eliminar cuenta`() = runTest {
        coEvery { auth.eliminarCuenta(docente) } returns null
        coEvery { auth.eliminarCuenta(admin) } returns "No puedes eliminar tu propia cuenta"
        vm.eliminar(docente)
        assertEquals("Cuenta de Docente Demo eliminada", vm.mensaje.value)
        vm.eliminar(admin)
        assertEquals("No puedes eliminar tu propia cuenta", vm.mensaje.value)
    }
}
