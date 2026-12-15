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
    fun `crea una cuenta demo por rol la primera vez`() = runTest {
        coEvery { dao.buscarPorCorreo(any()) } returns null
        coEvery { dao.insertar(any()) } returnsMany listOf(1L, 2L, 3L, 4L)
        // Orden: Administrador, Coordinador, Docente (id 3), Instructor
        assertEquals(3L, repository.crearCuentasDemoSiNoExisten())
        coVerify(exactly = 4) { dao.insertar(any()) }
    }

    @Test
    fun `si las cuentas demo existen no las duplica`() = runTest {
        coEvery { dao.buscarPorCorreo(AuthRepository.CORREO_ADMIN) } returns admin
        coEvery { dao.buscarPorCorreo(AuthRepository.CORREO_DEMO) } returns docente
        coEvery { dao.buscarPorCorreo(AuthRepository.CORREO_COORDINADOR) } returns admin.copy(id = 5, rol = "Coordinador")
        coEvery { dao.buscarPorCorreo(AuthRepository.CORREO_INSTRUCTOR) } returns docente.copy(id = 6, rol = "Instructor")
        assertEquals(2L, repository.crearCuentasDemoSiNoExisten())
        coVerify(exactly = 0) { dao.insertar(any()) }
    }

    // ---------- Registro ----------

    @Test
    fun `registro crea la cuenta inactiva con hash de contrasena y respuesta`() = runTest {
        val guardada = slot<DocenteEntity>()
        coEvery { dao.buscarPorCorreo(any()) } returns null
        coEvery { dao.insertar(capture(guardada)) } returns 10
        val r = repository.registrar(" Ana Soto ", "ANA@esfocar.cl", "abc123", RolDocente.INSTRUCTOR, "¿Pregunta?", " Talca ")
        assertEquals(10L, (r as ResultadoAuth.Exito).docente.id)
        assertEquals(false, guardada.captured.activo) // pendiente de aprobación
        assertEquals("ana@esfocar.cl", guardada.captured.correo)
        assertEquals(Seguridad.hash("abc123"), guardada.captured.passwordHash)
        assertEquals(Seguridad.hash("talca"), guardada.captured.respuestaHash)
        assertEquals("Instructor", guardada.captured.rol)
    }

    @Test
    fun `registro no permite pedir el rol de administrador o coordinador`() = runTest {
        val r1 = repository.registrar("Ana Soto", "ana@esfocar.cl", "abc123", RolDocente.ADMINISTRADOR, "P", "resp")
        val r2 = repository.registrar("Ana Soto", "ana@esfocar.cl", "abc123", RolDocente.COORDINADOR, "P", "resp")
        assertTrue(r1 is ResultadoAuth.Error)
        assertTrue(r2 is ResultadoAuth.Error)
        coVerify(exactly = 0) { dao.insertar(any()) }
    }

    @Test
    fun `registro con correo existente`() = runTest {
        coEvery { dao.buscarPorCorreo("docente@esfocar.cl") } returns docente
        val r = repository.registrar("Ana Soto", "docente@esfocar.cl", "abc123", RolDocente.DOCENTE, "P", "resp")
        assertEquals("Ya existe una cuenta con ese correo", (r as ResultadoAuth.Error).mensaje)
    }

    // ---------- Recuperación ----------

    private val conPregunta = docente.copy(preguntaSeguridad = "¿Ciudad?", respuestaHash = Seguridad.hash("talca"))

    @Test
    fun `pregunta de recuperacion`() = runTest {
        coEvery { dao.buscarPorCorreo("docente@esfocar.cl") } returns conPregunta
        coEvery { dao.buscarPorCorreo("nadie@esfocar.cl") } returns null
        assertEquals("¿Ciudad?", repository.preguntaDeRecuperacion(" DOCENTE@esfocar.cl "))
        assertNull(repository.preguntaDeRecuperacion("nadie@esfocar.cl"))
    }

    @Test
    fun `cuenta sin pregunta no se puede recuperar`() = runTest {
        coEvery { dao.buscarPorCorreo(any()) } returns docente
        assertNull(repository.preguntaDeRecuperacion("docente@esfocar.cl"))
        assertTrue(repository.recuperarPassword("docente@esfocar.cl", "talca", "nueva123") is ResultadoAuth.Error)
    }

    @Test
    fun `recuperar con respuesta correcta cambia la contrasena`() = runTest {
        val guardada = slot<DocenteEntity>()
        coEvery { dao.buscarPorCorreo(any()) } returns conPregunta
        coEvery { dao.actualizar(capture(guardada)) } returns Unit
        val r = repository.recuperarPassword("docente@esfocar.cl", " TALCA ", "nueva123")
        assertTrue(r is ResultadoAuth.Exito)
        assertEquals(Seguridad.hash("nueva123"), guardada.captured.passwordHash)
    }

    @Test
    fun `recuperar con respuesta incorrecta o correo inexistente`() = runTest {
        coEvery { dao.buscarPorCorreo("docente@esfocar.cl") } returns conPregunta
        coEvery { dao.buscarPorCorreo("nadie@esfocar.cl") } returns null
        val r1 = repository.recuperarPassword("docente@esfocar.cl", "santiago", "nueva123")
        val r2 = repository.recuperarPassword("nadie@esfocar.cl", "talca", "nueva123")
        assertEquals("La respuesta de seguridad no es correcta", (r1 as ResultadoAuth.Error).mensaje)
        assertEquals("No existe una cuenta con ese correo", (r2 as ResultadoAuth.Error).mensaje)
        coVerify(exactly = 0) { dao.actualizar(any()) }
    }

    // ---------- Mi perfil ----------

    @Test
    fun `perfil actualiza datos y refresca la sesion`() = runTest {
        val guardada = slot<DocenteEntity>()
        coEvery { dao.buscarPorId(1) } returns admin
        coEvery { dao.buscarPorCorreo(any()) } returns null
        coEvery { dao.actualizar(capture(guardada)) } returns Unit
        val r = repository.actualizarPerfil("Jefe Esfocar", "jefe@esfocar.cl", "", "", "¿Ciudad?", "talca")
        assertTrue(r is ResultadoAuth.Exito)
        assertEquals(admin.passwordHash, guardada.captured.passwordHash) // sin cambio de clave
        assertEquals(Seguridad.hash("talca"), guardada.captured.respuestaHash)
        verify { session.iniciar(1, "Jefe Esfocar", "Administrador", "jefe@esfocar.cl") }
    }

    @Test
    fun `perfil cambia la contrasena solo con la actual correcta`() = runTest {
        coEvery { dao.buscarPorId(1) } returns admin
        coEvery { dao.buscarPorCorreo(any()) } returns admin
        val mal = repository.actualizarPerfil("Admin Esfocar", "admin@esfocar.cl", "otra999", "nueva123", "", "")
        assertEquals("La contraseña actual no es correcta", (mal as ResultadoAuth.Error).mensaje)

        val guardada = slot<DocenteEntity>()
        coEvery { dao.actualizar(capture(guardada)) } returns Unit
        val bien = repository.actualizarPerfil("Admin Esfocar", "admin@esfocar.cl", "admin123", "nueva123", "", "")
        assertTrue(bien is ResultadoAuth.Exito)
        assertEquals(Seguridad.hash("nueva123"), guardada.captured.passwordHash)
    }

    @Test
    fun `perfil con correo de otra cuenta o sin sesion`() = runTest {
        coEvery { dao.buscarPorId(1) } returns admin
        coEvery { dao.buscarPorCorreo("docente@esfocar.cl") } returns docente
        val r1 = repository.actualizarPerfil("Admin Esfocar", "docente@esfocar.cl", "", "", "", "")
        assertEquals("Ya existe otra cuenta con ese correo", (r1 as ResultadoAuth.Error).mensaje)

        coEvery { dao.buscarPorId(1) } returns null
        assertTrue(repository.actualizarPerfil("A", "a@b.cl", "", "", "", "") is ResultadoAuth.Error)
        assertNull(repository.obtenerCuentaActual())
    }
}
