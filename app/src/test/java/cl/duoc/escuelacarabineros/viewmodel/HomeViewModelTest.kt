package cl.duoc.escuelacarabineros.viewmodel

import cl.duoc.escuelacarabineros.MainDispatcherRule
import cl.duoc.escuelacarabineros.data.local.entity.RubricaConCriterios
import cl.duoc.escuelacarabineros.data.local.entity.RubricaEntity
import cl.duoc.escuelacarabineros.data.repository.AuthRepository
import cl.duoc.escuelacarabineros.data.repository.RubricaRepository
import cl.duoc.escuelacarabineros.data.session.SessionManager
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HomeViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val rubricas: RubricaRepository = mockk(relaxed = true)
    private val auth: AuthRepository = mockk(relaxed = true)
    private val session: SessionManager = mockk(relaxed = true)
    private val rubrica = RubricaConCriterios(RubricaEntity(1, "Tiro", "Armamento", "", 1), emptyList())

    @Test
    fun `muestra las rubricas y datos de la sesion`() = runTest {
        every { rubricas.observarRubricas() } returns flowOf(listOf(rubrica))
        every { session.nombreDocente } returns "Docente Demo"
        every { session.esAdministrador } returns true
        val vm = HomeViewModel(rubricas, auth, session)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        assertEquals(listOf(rubrica), vm.uiState.value.rubricas)
        assertFalse(vm.uiState.value.cargando)
        assertEquals("Docente Demo", vm.nombreDocente)
        assertTrue(vm.esAdministrador)
    }

    @Test
    fun `eliminar y cerrar sesion`() = runTest {
        every { rubricas.observarRubricas() } returns flowOf(emptyList())
        val vm = HomeViewModel(rubricas, auth, session)
        vm.eliminar(rubrica)
        vm.cerrarSesion()
        coVerify { rubricas.eliminar(rubrica.rubrica) }
        verify { auth.cerrarSesion() }
    }
}
