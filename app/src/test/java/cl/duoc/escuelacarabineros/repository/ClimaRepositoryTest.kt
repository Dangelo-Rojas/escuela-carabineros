package cl.duoc.escuelacarabineros.repository

import cl.duoc.escuelacarabineros.data.remote.ClimaActual
import cl.duoc.escuelacarabineros.data.remote.ClimaApiService
import cl.duoc.escuelacarabineros.data.remote.ClimaRespuesta
import cl.duoc.escuelacarabineros.data.remote.ManejoErrores
import cl.duoc.escuelacarabineros.data.repository.ClimaRepository
import cl.duoc.escuelacarabineros.errorHttp
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

/** Prueba el repositorio de la API externa con un mock (MockK): no se llama a internet. */
class ClimaRepositoryTest {

    private lateinit var api: ClimaApiService
    private lateinit var repository: ClimaRepository

    @Before
    fun setUp() {
        api = mockk()
        repository = ClimaRepository(api)
    }

    @Test
    fun `obtenerClima convierte la respuesta de Open-Meteo`() = runTest {
        coEvery { api.climaActual(-33.45, -70.66, any(), any()) } returns
            ClimaRespuesta(actual = ClimaActual(temperatura = 18.5, humedad = 40, viento = 12.0, codigo = 0))

        val clima = repository.obtenerClima(-33.45, -70.66).getOrThrow()

        assertEquals(18.5, clima.temperatura, 0.001)
        assertEquals(40, clima.humedad)
        assertEquals("Despejado", clima.descripcion)
        coVerify(exactly = 1) { api.climaActual(-33.45, -70.66, any(), any()) }
    }

    @Test
    fun `sin internet devuelve error de conexion`() = runTest {
        coEvery { api.climaActual(any(), any(), any(), any()) } throws IOException("sin red")

        val resultado = repository.obtenerClima(0.0, 0.0)

        assertTrue(resultado.isFailure)
        assertEquals(ManejoErrores.SIN_CONEXION, resultado.exceptionOrNull()?.message)
    }

    @Test
    fun `respuesta sin datos actuales es un error`() = runTest {
        coEvery { api.climaActual(any(), any(), any(), any()) } returns ClimaRespuesta(actual = null)

        assertTrue(repository.obtenerClima(0.0, 0.0).isFailure)
    }

    @Test
    fun `respuesta sin temperatura es un error`() = runTest {
        coEvery { api.climaActual(any(), any(), any(), any()) } returns
            ClimaRespuesta(actual = ClimaActual(temperatura = null))

        assertTrue(repository.obtenerClima(0.0, 0.0).isFailure)
    }

    @Test
    fun `error HTTP de la API se informa con su codigo`() = runTest {
        coEvery { api.climaActual(any(), any(), any(), any()) } throws errorHttp(400, "")

        assertEquals("Error del servidor (400)", repository.obtenerClima(0.0, 0.0).exceptionOrNull()?.message)
    }

    @Test
    fun `describir traduce los codigos WMO`() {
        assertEquals("Despejado", ClimaRepository.describir(0))
        assertEquals("Parcialmente nublado", ClimaRepository.describir(2))
        assertEquals("Nublado", ClimaRepository.describir(3))
        assertEquals("Niebla", ClimaRepository.describir(45))
        assertEquals("Llovizna", ClimaRepository.describir(53))
        assertEquals("Lluvia", ClimaRepository.describir(63))
        assertEquals("Nieve", ClimaRepository.describir(73))
        assertEquals("Chubascos", ClimaRepository.describir(81))
        assertEquals("Tormenta", ClimaRepository.describir(95))
        assertEquals("Sin información", ClimaRepository.describir(null))
    }
}
