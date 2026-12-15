package cl.duoc.escuelacarabineros.viewmodel

import cl.duoc.escuelacarabineros.MainDispatcherRule
import cl.duoc.escuelacarabineros.data.remote.EvaluacionDto
import cl.duoc.escuelacarabineros.data.remote.UsuarioDto
import cl.duoc.escuelacarabineros.data.repository.EvaluacionRemotaRepository
import cl.duoc.escuelacarabineros.data.repository.UsuarioRemotoRepository
import cl.duoc.escuelacarabineros.model.RolDocente
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Pruebas del ViewModel de la pantalla "Servidor" con repositorios simulados (MockK). */
class NubeViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private lateinit var evaluaciones: EvaluacionRemotaRepository
    private lateinit var usuarios: UsuarioRemotoRepository

    private val ev = EvaluacionDto(
        id = 1, rubrica = "Tiro", docenteCorreo = "docente@esfocar.cl", evaluado = "Juan Pérez",
        tipo = "Individual", sede = "Santiago", notaCentesimas = 550, porcentajeLogro = 75, comentario = ""
    )
    private val docente = UsuarioDto(2, "Docente Demo", "docente@esfocar.cl", "Docente", true)

    @Before
    fun setUp() {
        evaluaciones = mockk()
        usuarios = mockk()
        coEvery { evaluaciones.listar(any()) } returns Result.success(listOf(ev))
        coEvery { usuarios.listar() } returns Result.success(listOf(docente))
    }

    private fun crearViewModel() = NubeViewModel(evaluaciones, usuarios, RolDocente.ADMINISTRADOR, "admin@esfocar.cl")

    @Test
    fun `docente solo consulta y modifica sus evaluaciones`() = runTest {
        val ajena = ev.copy(id = 2, docenteCorreo = "otro@esfocar.cl")
        coEvery { evaluaciones.listar(any()) } returns Result.success(listOf(ev, ajena))
        val vm = NubeViewModel(evaluaciones, usuarios, RolDocente.DOCENTE, ev.docenteCorreo)
        vm.onFiltroDocenteChange(ajena.docenteCorreo)
        vm.recargar()
        vm.abrirEditarEvaluacion(ajena)
        vm.eliminarEvaluacion(ajena)
        assertNull(vm.uiState.value.evaluacionForm)
        assertEquals(listOf(ev), vm.uiState.value.evaluaciones)
        coVerify(exactly = 2) { evaluaciones.listar(ev.docenteCorreo) }
        coVerify(exactly = 0) { evaluaciones.eliminar(any()) }
        coVerify(exactly = 0) { usuarios.listar() }
    }

    @Test
    fun `coordinador ve evaluaciones sin gestionar usuarios`() = runTest {
        val vm = NubeViewModel(evaluaciones, usuarios, RolDocente.COORDINADOR, "coord@esfocar.cl")
        vm.cambiarPestana(PestanaNube.USUARIOS)
        vm.abrirNuevoUsuario()
        vm.eliminarUsuario(docente)
        assertEquals(PestanaNube.EVALUACIONES, vm.uiState.value.pestana)
        assertNull(vm.uiState.value.usuarioForm)
        assertEquals(listOf(ev), vm.uiState.value.evaluaciones)
        coVerify(exactly = 0) { usuarios.listar() }
        coVerify(exactly = 0) { usuarios.eliminar(any()) }
    }

    @Test
    fun `instructor y docente sin correo no consultan el servidor`() = runTest {
        NubeViewModel(evaluaciones, usuarios, RolDocente.INSTRUCTOR, ev.docenteCorreo)
        NubeViewModel(evaluaciones, usuarios, RolDocente.DOCENTE, "")
        coVerify(exactly = 0) { evaluaciones.listar(any()) }
        coVerify(exactly = 0) { usuarios.listar() }
    }

    @Test
    fun `buscar evaluaciones filtra por correo del docente`() = runTest {
        val vm = crearViewModel()
        vm.onFiltroDocenteChange(" docente@esfocar.cl ")
        vm.recargar()

        assertEquals(" docente@esfocar.cl ", vm.uiState.value.filtroDocente)
        coVerify(exactly = 1) { evaluaciones.listar("docente@esfocar.cl") }
    }

    @Test
    fun `al iniciar carga datos de ambos microservicios`() = runTest {
        val vm = crearViewModel()

        val estado = vm.uiState.value
        assertEquals(listOf(ev), estado.evaluaciones)
        assertEquals(listOf(docente), estado.usuarios)
        assertNull(estado.error)
        assertEquals(false, estado.cargando)
    }

    @Test
    fun `si el servidor no responde muestra el error`() = runTest {
        coEvery { evaluaciones.listar(any()) } returns Result.failure(Exception("Sin conexión"))

        val vm = crearViewModel()

        assertEquals("Sin conexión", vm.uiState.value.error)
        assertTrue(vm.uiState.value.evaluaciones.isEmpty())
    }

    @Test
    fun `cambiar pestana`() {
        val vm = crearViewModel()
        vm.cambiarPestana(PestanaNube.USUARIOS)
        assertEquals(PestanaNube.USUARIOS, vm.uiState.value.pestana)
    }

    // ---------- Evaluaciones ----------

    @Test
    fun `editar evaluacion hace PUT y actualiza la lista`() = runTest {
        coEvery { evaluaciones.actualizar(1, any()) } answers { Result.success(secondArg()) }
        val vm = crearViewModel()

        vm.abrirEditarEvaluacion(ev)
        vm.onEvaluacionFormChange(vm.uiState.value.evaluacionForm!!.copy(evaluado = "Pedro Soto", comentario = "Mejoró"))
        vm.guardarEvaluacion()

        val estado = vm.uiState.value
        assertNull(estado.evaluacionForm)
        assertEquals("Pedro Soto", estado.evaluaciones.first().evaluado)
        assertEquals("Evaluación actualizada en el servidor", estado.mensaje)
    }

    @Test
    fun `editar evaluacion invalida no llama al servidor`() = runTest {
        val vm = crearViewModel()

        vm.abrirEditarEvaluacion(ev)
        vm.onEvaluacionFormChange(vm.uiState.value.evaluacionForm!!.copy(evaluado = "A"))
        vm.guardarEvaluacion()

        assertNotNull(vm.uiState.value.evaluacionForm?.error)
        coVerify(exactly = 0) { evaluaciones.actualizar(any(), any()) }
    }

    @Test
    fun `error del servidor al editar queda en el formulario`() = runTest {
        coEvery { evaluaciones.actualizar(any(), any()) } returns Result.failure(Exception("No existe"))
        val vm = crearViewModel()

        vm.abrirEditarEvaluacion(ev)
        vm.guardarEvaluacion()

        assertEquals("No existe", vm.uiState.value.evaluacionForm?.error)
    }

    @Test
    fun `eliminar evaluacion la quita de la lista`() = runTest {
        coEvery { evaluaciones.eliminar(1) } returns Result.success(Unit)
        val vm = crearViewModel()

        vm.eliminarEvaluacion(ev)

        assertTrue(vm.uiState.value.evaluaciones.isEmpty())
        coVerify { evaluaciones.eliminar(1) }
    }

    @Test
    fun `error al eliminar evaluacion se muestra`() = runTest {
        coEvery { evaluaciones.eliminar(1) } returns Result.failure(Exception("Sin conexión"))
        val vm = crearViewModel()

        vm.eliminarEvaluacion(ev)

        assertEquals(1, vm.uiState.value.evaluaciones.size)
        assertEquals("Sin conexión", vm.uiState.value.mensaje)
        vm.mensajeMostrado()
        assertNull(vm.uiState.value.mensaje)
    }

    // ---------- Usuarios ----------

    @Test
    fun `crear usuario valido hace POST y lo agrega`() = runTest {
        val nuevo = UsuarioDto(3, "Ana Soto", "ana@esfocar.cl", "Instructor", true)
        coEvery { usuarios.crear(any()) } returns Result.success(nuevo)
        val vm = crearViewModel()

        vm.abrirNuevoUsuario()
        vm.onUsuarioFormChange(UsuarioForm(nombre = "Ana Soto", correo = "ana@esfocar.cl", password = "abc123", rol = "Instructor"))
        vm.guardarUsuario()

        assertEquals(2, vm.uiState.value.usuarios.size)
        assertNull(vm.uiState.value.usuarioForm)
        assertEquals("Usuario creado en el servidor", vm.uiState.value.mensaje)
    }

    @Test
    fun `crear usuario con datos invalidos no llama al servidor`() = runTest {
        val vm = crearViewModel()

        vm.abrirNuevoUsuario()
        vm.onUsuarioFormChange(UsuarioForm(nombre = "Ana Soto", correo = "correo-malo", password = "abc123"))
        vm.guardarUsuario()

        assertNotNull(vm.uiState.value.usuarioForm?.error)
        coVerify(exactly = 0) { usuarios.crear(any()) }
    }

    @Test
    fun `correo repetido muestra el mensaje 409 del servidor`() = runTest {
        coEvery { usuarios.crear(any()) } returns Result.failure(Exception("Ya existe un usuario con ese correo"))
        val vm = crearViewModel()

        vm.abrirNuevoUsuario()
        vm.onUsuarioFormChange(UsuarioForm(nombre = "Ana Soto", correo = "docente@esfocar.cl", password = "abc123"))
        vm.guardarUsuario()

        assertEquals("Ya existe un usuario con ese correo", vm.uiState.value.usuarioForm?.error)
    }

    @Test
    fun `editar usuario hace PUT y reemplaza en la lista`() = runTest {
        coEvery { usuarios.actualizar(2, any()) } returns Result.success(docente.copy(rol = "Instructor"))
        val vm = crearViewModel()

        vm.abrirEditarUsuario(docente)
        vm.onUsuarioFormChange(vm.uiState.value.usuarioForm!!.copy(rol = "Instructor"))
        vm.guardarUsuario()

        assertEquals("Instructor", vm.uiState.value.usuarios.first().rol)
        assertEquals("Usuario actualizado", vm.uiState.value.mensaje)
    }

    @Test
    fun `eliminar usuario lo quita de la lista`() = runTest {
        coEvery { usuarios.eliminar(2) } returns Result.success(Unit)
        val vm = crearViewModel()

        vm.eliminarUsuario(docente)

        assertTrue(vm.uiState.value.usuarios.isEmpty())
    }

    @Test
    fun `error al eliminar usuario se muestra`() = runTest {
        coEvery { usuarios.eliminar(2) } returns Result.failure(Exception("No se puede eliminar"))
        val vm = crearViewModel()

        vm.eliminarUsuario(docente)

        assertEquals("No se puede eliminar", vm.uiState.value.mensaje)
    }

    @Test
    fun `cerrar formularios`() {
        val vm = crearViewModel()
        vm.abrirNuevoUsuario()
        vm.cerrarFormularios()
        assertNull(vm.uiState.value.usuarioForm)
    }

    // ---------- Validaciones ----------

    @Test
    fun `validarUsuario exige contrasena solo al crear`() {
        val base = UsuarioForm(nombre = "Ana Soto", correo = "ana@esfocar.cl")
        assertNotNull(NubeViewModel.validarUsuario(base))                       // nuevo sin clave
        assertNull(NubeViewModel.validarUsuario(base.copy(id = 5)))             // editar sin clave
        assertNotNull(NubeViewModel.validarUsuario(base.copy(id = 5, password = "abc")))
        assertNull(NubeViewModel.validarUsuario(base.copy(password = "abc123")))
        assertNotNull(NubeViewModel.validarUsuario(base.copy(nombre = "A1")))
    }

    @Test
    fun `validarEvaluacion`() {
        assertNull(NubeViewModel.validarEvaluacion("Juan", ""))
        assertNotNull(NubeViewModel.validarEvaluacion(" ", ""))
        assertNotNull(NubeViewModel.validarEvaluacion("Juan", "x".repeat(501)))
    }
}
