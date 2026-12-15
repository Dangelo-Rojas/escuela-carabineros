package cl.duoc.escuelacarabineros.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.escuelacarabineros.data.remote.EvaluacionDto
import cl.duoc.escuelacarabineros.data.remote.UsuarioDto
import cl.duoc.escuelacarabineros.data.remote.UsuarioRequest
import cl.duoc.escuelacarabineros.data.repository.EvaluacionRemotaRepository
import cl.duoc.escuelacarabineros.data.repository.UsuarioRemotoRepository
import cl.duoc.escuelacarabineros.model.RolDocente
import cl.duoc.escuelacarabineros.utils.Validadores
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PestanaNube(val titulo: String) {
    EVALUACIONES("Evaluaciones"),
    USUARIOS("Usuarios")
}

/** Formulario (diálogo) para crear o editar un usuario del microservicio. id == null -> crear. */
data class UsuarioForm(
    val id: Long? = null,
    val nombre: String = "",
    val correo: String = "",
    val password: String = "",
    val rol: String = "Docente",
    val activo: Boolean = true,
    val error: String? = null
) {
    val esNuevo: Boolean get() = id == null
}

/** Formulario (diálogo) para editar una evaluación guardada en el microservicio. */
data class EvaluacionForm(
    val original: EvaluacionDto,
    val evaluado: String = original.evaluado,
    val comentario: String = original.comentario.orEmpty(),
    val error: String? = null
)

data class NubeUiState(
    val pestana: PestanaNube = PestanaNube.EVALUACIONES,
    val filtroDocente: String = "",
    val evaluaciones: List<EvaluacionDto> = emptyList(),
    val usuarios: List<UsuarioDto> = emptyList(),
    val cargando: Boolean = false,
    val error: String? = null,          // problema de conexión (se muestra en la pantalla)
    val mensaje: String? = null,        // confirmaciones (Snackbar)
    val usuarioForm: UsuarioForm? = null,
    val evaluacionForm: EvaluacionForm? = null,
    val guardando: Boolean = false
)

/**
 * ViewModel de la pantalla "Servidor": CRUD completo contra los microservicios
 * ms-evaluaciones (GET, PUT, DELETE; el POST se hace al guardar una evaluación)
 * y ms-usuarios (GET, POST, PUT, DELETE).
 */
class NubeViewModel(
    private val evaluacionRemota: EvaluacionRemotaRepository,
    private val usuarioRemoto: UsuarioRemotoRepository,
    val rol: RolDocente,
    private val correo: String
) : ViewModel() {

    private val _uiState = MutableStateFlow(NubeUiState())
    val uiState: StateFlow<NubeUiState> = _uiState.asStateFlow()

    init {
        recargar()
    }

    fun cambiarPestana(pestana: PestanaNube) {
        if (pestana == PestanaNube.USUARIOS && !rol.puedeGestionarCuentas) return
        _uiState.update { it.copy(pestana = pestana) }
    }

    private fun visible(ev: EvaluacionDto) = rol.puedeUsarServidor &&
        (rol.puedeVerTodasLasEvaluaciones || (correo.isNotBlank() && correo.equals(ev.docenteCorreo, true)))

    private fun permitida(ev: EvaluacionDto) = visible(ev) && ev in _uiState.value.evaluaciones

    fun onFiltroDocenteChange(texto: String) {
        if (rol.puedeVerTodasLasEvaluaciones) _uiState.update { it.copy(filtroDocente = texto) }
    }

    /** Consulta solo los datos autorizados para el rol. */
    fun recargar() {
        if (!rol.puedeUsarServidor) return
        if (!rol.puedeVerTodasLasEvaluaciones && correo.isBlank()) {
            _uiState.update { it.copy(error = "Falta el correo de sesión. Vuelve a iniciar sesión.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, error = null) }
            val filtro = if (rol.puedeVerTodasLasEvaluaciones) {
                _uiState.value.filtroDocente.trim().ifBlank { null }
            } else correo
            val evaluaciones = evaluacionRemota.listar(filtro)
            val usuarios = if (rol.puedeGestionarCuentas) usuarioRemoto.listar() else null
            _uiState.update {
                it.copy(
                    cargando = false,
                    evaluaciones = evaluaciones.getOrDefault(it.evaluaciones).filter(::visible),
                    usuarios = usuarios?.getOrDefault(it.usuarios).orEmpty(),
                    error = (evaluaciones.exceptionOrNull() ?: usuarios?.exceptionOrNull())?.message
                )
            }
        }
    }

    fun mensajeMostrado() = _uiState.update { it.copy(mensaje = null) }

    // ---------------- Evaluaciones (PUT / DELETE) ----------------

    fun abrirEditarEvaluacion(evaluacion: EvaluacionDto) {
        if (permitida(evaluacion)) {
            _uiState.update { it.copy(evaluacionForm = EvaluacionForm(evaluacion)) }
        }
    }

    fun onEvaluacionFormChange(form: EvaluacionForm) {
        if (permitida(form.original)) {
            _uiState.update { it.copy(evaluacionForm = form.copy(error = null)) }
        }
    }

    fun guardarEvaluacion() {
        val form = _uiState.value.evaluacionForm ?: return
        if (!permitida(form.original)) return
        val error = validarEvaluacion(form.evaluado, form.comentario)
        if (error != null) {
            _uiState.update { it.copy(evaluacionForm = form.copy(error = error)) }
            return
        }
        val id = form.original.id ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(guardando = true) }
            val cambios = form.original.copy(evaluado = form.evaluado.trim(), comentario = form.comentario.trim())
            evaluacionRemota.actualizar(id, cambios)
                .onSuccess { actualizada ->
                    _uiState.update { s ->
                        s.copy(
                            guardando = false,
                            evaluacionForm = null,
                            evaluaciones = s.evaluaciones.map { if (it.id == id) actualizada else it },
                            mensaje = "Evaluación actualizada en el servidor"
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(guardando = false, evaluacionForm = form.copy(error = e.message)) }
                }
        }
    }

    fun eliminarEvaluacion(evaluacion: EvaluacionDto) {
        if (!permitida(evaluacion)) return
        val id = evaluacion.id ?: return
        viewModelScope.launch {
            evaluacionRemota.eliminar(id)
                .onSuccess {
                    _uiState.update { s ->
                        s.copy(
                            evaluaciones = s.evaluaciones.filterNot { it.id == id },
                            mensaje = "Evaluación eliminada del servidor"
                        )
                    }
                }
                .onFailure { e -> _uiState.update { it.copy(mensaje = e.message) } }
        }
    }

    // ---------------- Usuarios (POST / PUT / DELETE) ----------------

    private inline fun gestionarCuentas(accion: () -> Unit) {
        if (rol.puedeGestionarCuentas) accion()
    }

    fun abrirNuevoUsuario() = gestionarCuentas {
        _uiState.update { it.copy(usuarioForm = UsuarioForm()) }
    }

    fun abrirEditarUsuario(u: UsuarioDto) = gestionarCuentas {
        _uiState.update {
            it.copy(usuarioForm = UsuarioForm(u.id, u.nombre, u.correo, "", u.rol, u.activo))
        }
    }

    fun onUsuarioFormChange(form: UsuarioForm) = gestionarCuentas {
        _uiState.update { it.copy(usuarioForm = form.copy(error = null)) }
    }

    fun cerrarFormularios() = _uiState.update { it.copy(usuarioForm = null, evaluacionForm = null) }

    fun guardarUsuario() {
        if (!rol.puedeGestionarCuentas) return
        val form = _uiState.value.usuarioForm ?: return
        val error = validarUsuario(form)
        if (error != null) {
            _uiState.update { it.copy(usuarioForm = form.copy(error = error)) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(guardando = true) }
            val datos = UsuarioRequest(form.nombre, form.correo, form.password, form.rol, form.activo)
            val resultado = if (form.id == null) usuarioRemoto.crear(datos) else usuarioRemoto.actualizar(form.id, datos)
            resultado
                .onSuccess { guardado ->
                    _uiState.update { s ->
                        val lista = if (form.id == null) s.usuarios + guardado
                        else s.usuarios.map { if (it.id == guardado.id) guardado else it }
                        s.copy(
                            guardando = false,
                            usuarioForm = null,
                            usuarios = lista,
                            mensaje = if (form.id == null) "Usuario creado en el servidor" else "Usuario actualizado"
                        )
                    }
                }
                .onFailure { e ->
                    // Ej.: 409 "Ya existe un usuario con ese correo" viene desde el microservicio
                    _uiState.update { it.copy(guardando = false, usuarioForm = form.copy(error = e.message)) }
                }
        }
    }

    fun eliminarUsuario(u: UsuarioDto) {
        if (!rol.puedeGestionarCuentas) return
        viewModelScope.launch {
            usuarioRemoto.eliminar(u.id)
                .onSuccess {
                    _uiState.update { s ->
                        s.copy(usuarios = s.usuarios.filterNot { it.id == u.id }, mensaje = "Usuario eliminado del servidor")
                    }
                }
                .onFailure { e -> _uiState.update { it.copy(mensaje = e.message) } }
        }
    }

    companion object {
        /** Validación local antes de llamar al servidor (mismas reglas que el microservicio). */
        fun validarUsuario(form: UsuarioForm): String? =
            Validadores.nombrePersona(form.nombre)
                ?: Validadores.correo(form.correo)
                ?: when {
                    form.esNuevo -> Validadores.passwordNueva(form.password)
                    form.password.isNotEmpty() -> Validadores.passwordNueva(form.password)
                    else -> null
                }

        fun validarEvaluacion(evaluado: String, comentario: String): String? = when {
            evaluado.trim().length !in 2..80 -> "El evaluado debe tener entre 2 y 80 caracteres"
            comentario.length > 500 -> "El comentario admite máximo 500 caracteres"
            else -> null
        }
    }
}
