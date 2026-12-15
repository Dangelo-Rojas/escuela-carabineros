package cl.duoc.escuelacarabineros.repository

import cl.duoc.escuelacarabineros.data.local.dao.EvaluacionDao
import cl.duoc.escuelacarabineros.data.local.entity.EstadoEnvio
import cl.duoc.escuelacarabineros.data.local.entity.EvaluacionEntity
import cl.duoc.escuelacarabineros.data.repository.EvaluacionRemotaRepository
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
    private val programados = mutableListOf<Long>()
    private val repository = EvaluacionRepository(dao, fotos) { programados.add(it) }
    private val remoto = mockk<EvaluacionRemotaRepository>()

    private val evaluacion = EvaluacionEntity(
        id = 1, rubricaId = 2, docenteId = 1, evaluado = "Juan Pérez", tipo = "Individual",
        notaCentesimas = 500, porcentajeLogro = 70, detalle = "", comentario = "",
        fotoPath = "/fotos/1.jpg", latitud = null, longitud = null
    )

    private val pendiente = evaluacion.copy(
        claveEnvio = "clave", correoEnvio = "original@esfocar.cl",
        rubricaEnvio = "Prueba", estadoEnvio = EstadoEnvio.PENDIENTE
    )

    @Test
    fun `programa al guardar y recupera pendientes al iniciar`() = runTest {
        coEvery { dao.insertar(pendiente) } returns 1L
        repository.guardar(pendiente)
        assertEquals(listOf(1L), programados)
        programados.clear()
        coEvery { dao.idsPendientes() } returns listOf(1L, 2L)
        repository.recuperarPendientes()
        assertEquals(listOf(1L, 2L), programados)
    }

    @Test
    fun `reintenta con la misma clave y los datos originales hasta recibir confirmacion`() = runTest {
        coEvery { dao.pendiente(1L) } returns pendiente
        val dto = EvaluacionRemotaRepository.aDto(pendiente, "Prueba", "original@esfocar.cl")
        coEvery { remoto.crear(dto, "clave") } returnsMany listOf(
            Result.failure(Exception("Sin conexión")), Result.success(dto.copy(id = 19))
        )
        assertEquals(EstadoEnvio.PENDIENTE, repository.enviar(1L, remoto))
        coVerify(exactly = 0) { dao.registrarEnvio(any(), any()) }
        assertEquals(EstadoEnvio.ENVIADA, repository.enviar(1L, remoto))
        coVerify(exactly = 1) { dao.registrarEnvio(1L, EstadoEnvio.ENVIADA) }
    }

    @Test
    fun `no reenvia una evaluacion eliminada o confirmada`() = runTest {
        coEvery { dao.pendiente(1L) } returns null
        assertEquals(null, repository.enviar(1L, remoto))
        coVerify(exactly = 0) { remoto.crear(any(), any()) }
    }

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
