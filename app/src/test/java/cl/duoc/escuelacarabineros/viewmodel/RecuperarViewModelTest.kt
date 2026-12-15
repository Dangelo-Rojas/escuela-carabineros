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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RecuperarViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val auth: AuthRepository = mockk()
    private val vm = RecuperarViewModel(auth)

    @Test
    fun `correo invalido no busca la cuenta`() = runTest {
        vm.onCorreoChange("malo")
        vm.buscarCuenta()
        assertNotNull(vm.uiState.value.correoError)
        coVerify(exactly = 0) { auth.preguntaDeRecuperacion(any()) }
    }

    @Test
    fun `correo sin pregunta muestra error y sigue en paso 1`() = runTest {
        coEvery { auth.preguntaDeRecuperacion("nadie@esfocar.cl") } returns null
        vm.onCorreoChange("nadie@esfocar.cl")
        vm.buscarCuenta()
        assertEquals(1, vm.uiState.value.paso)
        assertNotNull(vm.uiState.value.errorGeneral)
    }

    @Test
    fun `flujo completo de recuperacion`() = runTest {
        coEvery { auth.preguntaDeRecuperacion("docente@esfocar.cl") } returns "¿Ciudad?"
        coEvery { auth.recuperarPassword("docente@esfocar.cl", "Talca", "nueva123") } returns
            ResultadoAuth.Exito(DocenteEntity(2, "Docente Demo", "docente@esfocar.cl", "x", "Docente"))
        vm.onCorreoChange("docente@esfocar.cl")
        vm.buscarCuenta()
        assertEquals(2, vm.uiState.value.paso)
        assertEquals("¿Ciudad?", vm.uiState.value.pregunta)

        vm.onRespuestaChange("Talca")
        vm.onNuevaChange("nueva123")
        vm.onConfirmacionChange("nueva123")
        vm.cambiarPassword()
        assertTrue(vm.uiState.value.completado)
    }

    @Test
    fun `respuesta incorrecta muestra el error`() = runTest {
        coEvery { auth.recuperarPassword(any(), any(), any()) } returns ResultadoAuth.Error("La respuesta de seguridad no es correcta")
        vm.onCorreoChange("docente@esfocar.cl")
        vm.onRespuestaChange("Mala")
        vm.onNuevaChange("nueva123")
        vm.onConfirmacionChange("nueva123")
        vm.cambiarPassword()
        assertEquals("La respuesta de seguridad no es correcta", vm.uiState.value.errorGeneral)
    }

    @Test
    fun `nueva contrasena invalida no llama al repositorio y se puede volver`() = runTest {
        vm.onCorreoChange("docente@esfocar.cl")
        vm.onNuevaChange("abc")
        vm.onConfirmacionChange("abd")
        vm.cambiarPassword()
        assertNotNull(vm.uiState.value.nuevaError)
        assertNotNull(vm.uiState.value.respuestaError)
        coVerify(exactly = 0) { auth.recuperarPassword(any(), any(), any()) }
        vm.volverAlPaso1()
        assertEquals(1, vm.uiState.value.paso)
        assertEquals("docente@esfocar.cl", vm.uiState.value.correo)
    }
}
