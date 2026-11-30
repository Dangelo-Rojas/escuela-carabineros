package cl.duoc.escuelacarabineros.repository

import cl.duoc.escuelacarabineros.data.local.entity.EvaluacionEntity
import cl.duoc.escuelacarabineros.data.remote.EvaluacionApiService
import cl.duoc.escuelacarabineros.data.remote.EvaluacionDto
import cl.duoc.escuelacarabineros.data.repository.EvaluacionRemotaRepository
import cl.duoc.escuelacarabineros.errorHttp
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response

class EvaluacionRemotaRepositoryTest {

    private lateinit var api: EvaluacionApiService
    private lateinit var repository: EvaluacionRemotaRepository

    private val dto = EvaluacionDto(
        id = 1, rubrica = "Tiro", docenteCorreo = "docente@esfocar.cl", evaluado = "Juan Pérez",
        tipo = "Individual", sede = "Santiago", notaCentesimas = 550, porcentajeLogro = 75
    )

    @Before
    fun setUp() {
        api = mockk()
        repository = EvaluacionRemotaRepository(api)
    }

    @Test
    fun `listar devuelve las evaluaciones del microservicio`() = runTest {
        coEvery { api.listar(null) } returns listOf(dto)

        val lista = repository.listar().getOrThrow()

        assertEquals(1, lista.size)
        assertEquals("Juan Pérez", lista.first().evaluado)
    }

    @Test
    fun `crear envia un POST y devuelve la evaluacion con id`() = runTest {
        coEvery { api.crear(any()) } returns dto

        val creada = repository.crear(dto.copy(id = null)).getOrThrow()

        assertEquals(1L, creada.id)
        coVerify { api.crear(dto.copy(id = null)) }
    }

    @Test
    fun `actualizar envia un PUT`() = runTest {
        coEvery { api.actualizar(1, any()) } returns dto.copy(evaluado = "Pedro Soto")

        assertEquals("Pedro Soto", repository.actualizar(1, dto).getOrThrow().evaluado)
    }

    @Test
    fun `eliminar con respuesta 204 es exito`() = runTest {
        coEvery { api.eliminar(1) } returns Response.success(204, Unit)

        assertTrue(repository.eliminar(1).isSuccess)
    }

    @Test
    fun `eliminar un id que no existe devuelve el mensaje del servidor`() = runTest {
        coEvery { api.eliminar(99) } returns Response.error(
            404,
            """{"status":404,"mensaje":"No existe una evaluación con id 99"}""".toResponseBody("application/json".toMediaType())
        )

        val resultado = repository.eliminar(99)

        assertTrue(resultado.isFailure)
        assertEquals("No existe una evaluación con id 99", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun `error 400 de validacion se informa con el mensaje del servidor`() = runTest {
        coEvery { api.crear(any()) } throws errorHttp(400, "La nota máxima es 7,00")

        assertEquals("La nota máxima es 7,00", repository.crear(dto).exceptionOrNull()?.message)
    }

    @Test
    fun `aDto convierte la evaluacion local de Room`() {
        val local = EvaluacionEntity(
            id = 5, rubricaId = 2, docenteId = 1, evaluado = "Ana Rojas", tipo = "Individual",
            sede = "Santiago", notaCentesimas = 436, porcentajeLogro = 62, detalle = "Criterio|Logrado",
            comentario = "Bien", fotoPath = "/foto.jpg", latitud = -33.4, longitud = -70.6, fecha = 1000L
        )

        val remoto = EvaluacionRemotaRepository.aDto(local, "Tiro", "docente@esfocar.cl")

        assertEquals(null, remoto.id) // el id lo asigna MySQL
        assertEquals("Tiro", remoto.rubrica)
        assertEquals("docente@esfocar.cl", remoto.docenteCorreo)
        assertEquals(436, remoto.notaCentesimas)
        assertEquals(-33.4, remoto.latitud!!, 0.0001)
        assertEquals(1000L, remoto.fecha)
    }
}
