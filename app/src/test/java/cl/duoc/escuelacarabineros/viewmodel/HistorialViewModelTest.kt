package cl.duoc.escuelacarabineros.viewmodel

import cl.duoc.escuelacarabineros.MainDispatcherRule
import cl.duoc.escuelacarabineros.data.local.entity.EvaluacionConRubrica
import cl.duoc.escuelacarabineros.data.local.entity.EvaluacionEntity
import cl.duoc.escuelacarabineros.data.repository.EvaluacionRepository
import cl.duoc.escuelacarabineros.data.session.SessionManager
import cl.duoc.escuelacarabineros.utils.PdfGenerator
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.File

class HistorialViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val repo: EvaluacionRepository = mockk(relaxed = true)
    private val pdf: PdfGenerator = mockk()
    private val session: SessionManager = mockk(relaxed = true)

    private fun item(id: Long, evaluado: String, rubrica: String, sede: String) = EvaluacionConRubrica(
        EvaluacionEntity(
            id = id, rubricaId = 1, docenteId = 1, evaluado = evaluado, tipo = "Individual", sede = sede,
            notaCentesimas = 500, porcentajeLogro = 70, detalle = "", comentario = "",
            fotoPath = null, latitud = null, longitud = null
        ),
        rubrica
    )

    private val juan = item(1, "Juan Pérez", "Tiro", "Santiago")
    private val ana = item(2, "Ana Soto", "Control vehicular", "Ñuble")
    private lateinit var vm: HistorialViewModel

    @Before
    fun setUp() {
        every { repo.observarHistorial() } returns flowOf(listOf(juan, ana))
        every { session.nombreDocente } returns "Docente Demo"
        vm = HistorialViewModel(repo, pdf, session)
    }

    @Test
    fun `busca por alumno, rubrica o sede`() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        assertEquals(2, vm.uiState.value.evaluaciones.size)
        vm.onBusquedaChange("juan")
        assertEquals(listOf(juan), vm.uiState.value.evaluaciones)
        vm.onBusquedaChange("vehicular")
        assertEquals(listOf(ana), vm.uiState.value.evaluaciones)
        vm.onBusquedaChange("ñuble")
        assertEquals(listOf(ana), vm.uiState.value.evaluaciones)
    }

    @Test
    fun `genera el PDF para compartir`() = runTest {
        val archivo = File("evaluacion.pdf")
        coEvery { pdf.generar(juan, "Docente Demo") } returns archivo
        vm.generarPdf(juan)
        assertEquals(archivo, vm.pdfListo.value)
        assertNull(vm.generandoPdfId.value)
        vm.pdfCompartido()
        assertNull(vm.pdfListo.value)
    }

    @Test
    fun `si falla el PDF muestra error`() = runTest {
        coEvery { pdf.generar(any(), any()) } throws RuntimeException("disco lleno")
        vm.generarPdf(juan)
        assertEquals("No se pudo generar el PDF", vm.error.value)
        vm.errorMostrado()
        assertNull(vm.error.value)
    }

    @Test
    fun `eliminar evaluacion`() = runTest {
        vm.eliminar(juan)
        coVerify { repo.eliminar(juan.evaluacion) }
    }
}
