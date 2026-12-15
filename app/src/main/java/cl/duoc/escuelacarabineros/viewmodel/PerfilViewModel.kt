package cl.duoc.escuelacarabineros.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.escuelacarabineros.data.repository.AuthRepository
import cl.duoc.escuelacarabineros.data.repository.ResultadoAuth
import cl.duoc.escuelacarabineros.data.session.SessionManager
import cl.duoc.escuelacarabineros.model.RolDocente
import cl.duoc.escuelacarabineros.utils.Validadores
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PerfilUiState(
    val cargando: Boolean = true,
    val rol: RolDocente = RolDocente.DOCENTE,
    val nombre: String = "",
    val correo: String = "",
    val pregunta: String = "",
    val respuesta: String = "",
    val passwordActual: String = "",
    val nueva: String = "",
    val confirmacion: String = "",
    val nombreError: String? = null,
    val correoError: String? = null,
    val respuestaError: String? = null,
    val passwordActualError: String? = null,
    val nuevaError: String? = null,
    val confirmacionError: String? = null,
    val errorGeneral: String? = null,
    val mensaje: String? = null,
    val guardando: Boolean = false
) {
    val cambiaPassword: Boolean get() = nueva.isNotEmpty()
}

/** "Mi perfil": cada usuario edita sus datos, su contraseña y su pregunta de seguridad. */
class PerfilViewModel(
    private val authRepository: AuthRepository,
    private val session: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(PerfilUiState(rol = session.rolActual))
    val uiState: StateFlow<PerfilUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val cuenta = authRepository.obtenerCuentaActual()
            _uiState.update {
                if (cuenta == null) it.copy(cargando = false, errorGeneral = "No se encontró tu cuenta")
                else it.copy(
                    cargando = false,
                    nombre = cuenta.nombre,
                    correo = cuenta.correo,
                    pregunta = cuenta.preguntaSeguridad,
                    rol = RolDocente.desdeEtiqueta(cuenta.rol)
                )
            }
        }
    }

    fun onNombreChange(v: String) = _uiState.update { it.copy(nombre = v, nombreError = Validadores.nombrePersona(v)) }

    fun onCorreoChange(v: String) = _uiState.update { it.copy(correo = v, correoError = Validadores.correo(v), errorGeneral = null) }

    fun onPreguntaChange(v: String) = _uiState.update { it.copy(pregunta = v) }

    fun onRespuestaChange(v: String) = _uiState.update {
        it.copy(respuesta = v, respuestaError = if (v.isEmpty()) null else Validadores.respuestaSeguridad(v))
    }

    fun onPasswordActualChange(v: String) = _uiState.update { it.copy(passwordActual = v, passwordActualError = null, errorGeneral = null) }

    fun onNuevaChange(v: String) = _uiState.update {
        it.copy(
            nueva = v,
            nuevaError = if (v.isEmpty()) null else Validadores.passwordNueva(v),
            confirmacionError = if (it.confirmacion.isNotEmpty()) Validadores.confirmarPassword(v, it.confirmacion) else null
        )
    }

    fun onConfirmacionChange(v: String) = _uiState.update {
        it.copy(confirmacion = v, confirmacionError = Validadores.confirmarPassword(it.nueva, v))
    }

    fun mensajeMostrado() = _uiState.update { it.copy(mensaje = null) }

    fun guardar() {
        val e = _uiState.value
        val validado = e.copy(
            nombreError = Validadores.nombrePersona(e.nombre),
            correoError = Validadores.correo(e.correo),
            respuestaError = if (e.respuesta.isEmpty()) null else Validadores.respuestaSeguridad(e.respuesta),
            passwordActualError = if (e.cambiaPassword) Validadores.passwordLogin(e.passwordActual) else null,
            nuevaError = if (e.cambiaPassword) Validadores.passwordNueva(e.nueva) else null,
            confirmacionError = if (e.cambiaPassword) Validadores.confirmarPassword(e.nueva, e.confirmacion) else null
        )
        _uiState.value = validado
        val hayErrores = listOf(
            validado.nombreError, validado.correoError, validado.respuestaError,
            validado.passwordActualError, validado.nuevaError, validado.confirmacionError
        ).any { it != null }
        if (hayErrores) return

        viewModelScope.launch {
            _uiState.update { it.copy(guardando = true, errorGeneral = null) }
            val resultado = authRepository.actualizarPerfil(
                e.nombre, e.correo, e.passwordActual, e.nueva, e.pregunta, e.respuesta
            )
            _uiState.update {
                when (resultado) {
                    is ResultadoAuth.Exito -> it.copy(
                        guardando = false,
                        mensaje = "Perfil actualizado",
                        passwordActual = "", nueva = "", confirmacion = "", respuesta = ""
                    )
                    is ResultadoAuth.Error -> it.copy(guardando = false, errorGeneral = resultado.mensaje)
                }
            }
        }
    }
}
