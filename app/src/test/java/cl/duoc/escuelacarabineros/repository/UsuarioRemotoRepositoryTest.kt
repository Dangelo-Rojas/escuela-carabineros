package cl.duoc.escuelacarabineros.repository

import cl.duoc.escuelacarabineros.data.remote.LoginRequest
import cl.duoc.escuelacarabineros.data.remote.ManejoErrores
import cl.duoc.escuelacarabineros.data.remote.UsuarioApiService
import cl.duoc.escuelacarabineros.data.remote.UsuarioDto
import cl.duoc.escuelacarabineros.data.remote.UsuarioRequest
import cl.duoc.escuelacarabineros.data.repository.UsuarioRemotoRepository
import cl.duoc.escuelacarabineros.errorHttp
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import retrofit2.Response

class UsuarioRemotoRepositoryTest {

    private lateinit var api: UsuarioApiService
    private lateinit var repository: UsuarioRemotoRepository

    private val admin = UsuarioDto(1, "Admin Esfocar", "admin@esfocar.cl", "Administrador", true)

    @Before
    fun setUp() {
        api = mockk()
        repository = UsuarioRemotoRepository(api)
    }

    @Test
    fun `listar devuelve los usuarios`() = runTest {
        coEvery { api.listar() } returns listOf(admin)

        assertEquals(listOf(admin), repository.listar().getOrThrow())
    }

    @Test
    fun `crear limpia espacios y deja el correo en minusculas`() = runTest {
        val enviado = slot<UsuarioRequest>()
        coEvery { api.crear(capture(enviado)) } returns admin

        repository.crear(UsuarioRequest("  Juan Pérez ", " JUAN@Esfocar.CL ", "abc123", "Docente", true))

        assertEquals("Juan Pérez", enviado.captured.nombre)
        assertEquals("juan@esfocar.cl", enviado.captured.correo)
        assertEquals("abc123", enviado.captured.password)
    }

    @Test
    fun `actualizar con contrasena vacia envia null para no cambiarla`() = runTest {
        val enviado = slot<UsuarioRequest>()
        coEvery { api.actualizar(1, capture(enviado)) } returns admin

        repository.actualizar(1, UsuarioRequest("Admin Esfocar", "admin@esfocar.cl", "", "Administrador", true))

        assertNull(enviado.captured.password)
    }

    @Test
    fun `correo repetido devuelve el mensaje 409 del microservicio`() = runTest {
        coEvery { api.crear(any()) } throws errorHttp(409, "Ya existe un usuario con ese correo")

        val resultado = repository.crear(UsuarioRequest("Ana Soto", "admin@esfocar.cl", "abc123", "Docente", true))

        assertTrue(resultado.isFailure)
        assertEquals("Ya existe un usuario con ese correo", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun `servidor apagado devuelve error de conexion`() = runTest {
        coEvery { api.listar() } throws IOException()

        assertEquals(ManejoErrores.SIN_CONEXION, repository.listar().exceptionOrNull()?.message)
    }

    @Test
    fun `eliminar con 204 es exito`() = runTest {
        coEvery { api.eliminar(2) } returns Response.success(204, Unit)

        assertTrue(repository.eliminar(2).isSuccess)
        coVerify { api.eliminar(2) }
    }

    @Test
    fun `login normaliza el correo`() = runTest {
        coEvery { api.login(LoginRequest("admin@esfocar.cl", "admin123")) } returns admin

        assertEquals(admin, repository.login(" ADMIN@esfocar.cl ", "admin123").getOrThrow())
    }
}
