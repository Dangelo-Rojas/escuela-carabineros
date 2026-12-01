package cl.duoc.escuelacarabineros.repository

import cl.duoc.escuelacarabineros.data.local.dao.EvaluacionDao
import cl.duoc.escuelacarabineros.data.local.entity.EvaluacionEntity
import cl.duoc.escuelacarabineros.data.repository.EvaluacionRepository
import cl.duoc.escuelacarabineros.utils.FotoStorage
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EvaluacionRepositoryTest {

    private val dao: EvaluacionDao = mockk(relaxed = true)
    private val fotos: FotoStorage = mockk(relaxed = true)
    private val repository = EvaluacionRepository(dao, fotos)

    private val evaluacion = EvaluacionEntity(
        id = 1, rubricaId = 2, docenteId = 1, evaluado = "Juan Pérez", tipo = "Individual",
        notaCentesimas = 500, porcentajeLogro = 70, detalle = "", comentario = "",
        fotoPath = "/fotos/1.jpg", latitud = null, longitud = null
    )

    @Test
    fun `guardar inserta en Room`() = runTest {
        coEvery { dao.insertar(evaluacion) } returns 1
        assertEquals(1L, repository.guardar(evaluacion))
    }

    @Test
    fun `eliminar borra la evaluacion y su foto`() = runTest {
        repository.eliminar(evaluacion)
        coVerify { dao.eliminar(evaluacion) }
        verify { fotos.eliminar("/fotos/1.jpg") }
    }

    @Test
    fun `observar historial`() = runTest {
        every { dao.observarConRubrica() } returns flowOf(emptyList())
        assertTrue(repository.observarHistorial().first().isEmpty())
    }
}
