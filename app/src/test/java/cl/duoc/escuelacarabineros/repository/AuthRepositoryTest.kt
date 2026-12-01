package cl.duoc.escuelacarabineros.repository

import cl.duoc.escuelacarabineros.data.local.dao.DocenteDao
import cl.duoc.escuelacarabineros.data.local.entity.DocenteEntity
import cl.duoc.escuelacarabineros.data.repository.AuthRepository
import cl.duoc.escuelacarabineros.data.repository.ResultadoAuth
import cl.duoc.escuelacarabineros.data.session.SessionManager
import cl.duoc.escuelacarabineros.model.RolDocente
import cl.duoc.escuelacarabineros.utils.Seguridad
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Login y administración de cuentas con el DAO de Room simulado (MockK). */
class AuthRepositoryTest {

    private lateinit var dao: DocenteDao
    private lateinit var session: SessionManager
    private lateinit var repository: AuthRepository

    private val admin = DocenteEntity(1, "Admin Esfocar", "admin@esfocar.cl", Seguridad.hash("admin123"), "Administrador")
    private val docente = DocenteEntity(2, "Docente Demo", "docente@esfocar.cl", Seguridad.hash("demo123"), "Docente")

    @Before
    fun setUp() {
        dao = mockk(relaxed = true)
        session = mockk(relaxed = true)
        every { session.docenteId } returns MutableStateFlow(1L) // sesión del admin
        repository = AuthRepository(dao, session)
    }

    // ---------- Login ----------

    @Test
    fun `login con correo inexistente`() = runTest {
        coEvery { dao.buscarPorCorreo(any()) } returns null
        val r = repository.login("nadie@esfocar.cl", "abc123")
        assertEquals("No existe una cuenta con ese correo", (r as ResultadoAuth.Error).mensaje)
    }

    @Test
    fun `login con contrasena incorrecta`() = runTest {
        coEvery { dao.buscarPorCorreo("docente@esfocar.cl") } returns docente
        val r = repository.login("docente@esfocar.cl", "otra123")
        assertEquals("Contraseña incorrecta", (r as ResultadoAuth.Error).mensaje)
    }

    @Test
    fun `login con cuenta desactivada`() = runTest {
        coEvery { dao.buscarPorCorreo(any()) } returns docente.copy(activo = false)
        val r = repository.login("docente@esfocar.cl", "demo123")
        assertTrue((r as ResultadoAuth.Error).mensaje.contains("desactivada"))
    }

    @Test
    fun `login correcto normaliza el correo e inicia la sesion`() = runTest {
        coEvery { dao.buscarPorCorreo("docente@esfocar.cl") } returns docente
        val r = repository.login("  DOCENTE@esfocar.cl ", "demo123")
        assertTrue(r is ResultadoAuth.Exito)
        verify { session.iniciar(2, "Docente Demo", "Docente", "docente@esfocar.cl") }
    }

    @Test
    fun `cerrar sesion`() {
        repository.cerrarSesion()
        verify { session.cerrar() }
    }

    @Test
    fun `observar y obtener cuentas delegan en el DAO`() = runTest {
        every { dao.observarTodos() } returns flowOf(listOf(admin, docente))
        coEvery { dao.buscarPorId(2) } returns docente
        assertEquals(2, repository.observarCuentas().first().size)
        assertEquals(docente, repository.obtenerCuenta(2))
    }

    // ---------- Crear ----------

    @Test
    fun `crear cuenta con correo repetido`() = runTest {
        coEvery { dao.buscarPorCorreo("docente@esfocar.cl") } returns docente
        val r = repository.crearCuenta("Ana Soto", "docente@esfocar.cl", "abc123", RolDocente.DOCENTE)
        assertEquals("Ya existe una cuenta con ese correo", (r as ResultadoAuth.Error).mensaje)
    }

    @Test
    fun `crear cuenta guarda la contrasena como hash`() = runTest {
        val guardada = slot<DocenteEntity>()
        coEvery { dao.buscarPorCorreo(any()) } returns null
        coEvery { dao.insertar(capture(guardada)) } returns 9
        val r = repository.crearCuenta(" Ana Soto ", "ANA@esfocar.cl", "abc123", RolDocente.INSTRUCTOR)
        assertEquals(9L, (r as ResultadoAuth.Exito).docente.id)
        assertEquals("Ana Soto", guardada.captured.nombre)
        assertEquals("ana@esfocar.cl", guardada.captured.correo)
        assertEquals(Seguridad.hash("abc123"), guardada.captured.passwordHash)
        assertEquals("Instructor", guardada.captured.rol)
    }

    // ---------- Actualizar ----------

    @Test
    fun `actualizar con correo de otra cuenta`() = runTest {
        coEvery { dao.buscarPorCorreo("admin@esfocar.cl") } returns admin
        val r = repository.actualizarCuenta(docente, "Docente Demo", "admin@esfocar.cl", RolDocente.DOCENTE, "")
        assertEquals("Ya existe otra cuenta con ese correo", (r as ResultadoAuth.Error).mensaje)
    }

    @Test
    fun `no se puede quitar el rol al ultimo administrador`() = runTest {
        coEvery { dao.buscarPorCorreo(any()) } returns admin
        coEvery { dao.contarAdministradoresActivos() } returns 1
        val r = repository.actualizarCuenta(admin, "Admin Esfocar", "admin@esfocar.cl", RolDocente.DOCENTE, "")
        assertEquals("Debe quedar al menos un administrador activo", (r as ResultadoAuth.Error).mensaje)
    }

    @Test
    fun `actualizar sin contrasena mantiene la anterior`() = runTest {
        val guardada = slot<DocenteEntity>()
        coEvery { dao.buscarPorCorreo(any()) } returns null
        coEvery { dao.actualizar(capture(guardada)) } returns Unit
        repository.actualizarCuenta(docente, "Docente Nuevo", "docente@esfocar.cl", RolDocente.INSTRUCTOR, "")
        assertEquals(docente.passwordHash, guardada.captured.passwordHash)
        assertEquals("Instructor", guardada.captured.rol)
        verify(exactly = 0) { session.iniciar(any(), any(), any(), any()) } // no es su propia cuenta
    }

    @Test
    fun `el admin que se edita a si mismo refresca su sesion y cambia la contrasena`() = runTest {
        val guardada = slot<DocenteEntity>()
        coEvery { dao.buscarPorCorreo(any()) } returns admin
        coEvery { dao.actualizar(capture(guardada)) } returns Unit
        val r = repository.actualizarCuenta(admin, "Jefe Esfocar", "admin@esfocar.cl", RolDocente.ADMINISTRADOR, "nueva123")
        assertTrue(r is ResultadoAuth.Exito)
        assertEquals(Seguridad.hash("nueva123"), guardada.captured.passwordHash)
        verify { session.iniciar(1, "Jefe Esfocar", "Administrador", "admin@esfocar.cl") }
    }

    // ---------- Activar / eliminar ----------

    @Test
    fun `no puede desactivarse a si mismo`() = runTest {
        assertEquals("No puedes desactivar tu propia cuenta", repository.cambiarActivo(admin, false))
    }

    @Test
    fun `no se puede desactivar al ultimo administrador`() = runTest {
        coEvery { dao.contarAdministradoresActivos() } returns 1
        val otroAdmin = admin.copy(id = 5)
        assertEquals("Debe quedar al menos un administrador activo", repository.cambiarActivo(otroAdmin, false))
    }

    @Test
    fun `desactivar a un docente`() = runTest {
        assertNull(repository.cambiarActivo(docente, false))
        coVerify { dao.actualizar(docente.copy(activo = false)) }
    }

    @Test
    fun `no puede eliminarse a si mismo`() = runTest {
        assertEquals("No puedes eliminar tu propia cuenta", repository.eliminarCuenta(admin))
    }

    @Test
    fun `no se puede eliminar al ultimo administrador`() = runTest {
        coEvery { dao.contarAdministradoresActivos() } returns 1
        assertEquals("Debe quedar al menos un administrador activo", repository.eliminarCuenta(admin.copy(id = 5)))
    }

    @Test
    fun `eliminar a un docente`() = runTest {
        assertNull(repository.eliminarCuenta(docente))
        coVerify { dao.eliminar(docente) }
    }

    // ---------- Datos demo ----------

    @Test
    fun `crea las cuentas demo la primera vez`() = runTest {
        coEvery { dao.buscarPorCorreo(any()) } returns null
        coEvery { dao.insertar(any()) } returnsMany listOf(1L, 2L)
        assertEquals(2L, repository.crearCuentasDemoSiNoExisten())
        coVerify(exactly = 2) { dao.insertar(any()) }
    }

    @Test
    fun `si las cuentas demo existen no las duplica`() = runTest {
        coEvery { dao.buscarPorCorreo(AuthRepository.CORREO_ADMIN) } returns admin
        coEvery { dao.buscarPorCorreo(AuthRepository.CORREO_DEMO) } returns docente
        assertEquals(2L, repository.crearCuentasDemoSiNoExisten())
        coVerify(exactly = 0) { dao.insertar(any()) }
    }
}
