package cl.duoc.escuelacarabineros.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.escuelacarabineros.data.repository.AuthRepository
import cl.duoc.escuelacarabineros.data.repository.ResultadoAuth
import cl.duoc.escuelacarabineros.model.RolDocente
import cl.duoc.escuelacarabineros.utils.Validadores
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RegistroUiState(
    val nombre: String = "",
    val correo: String = "",
    val password: String = "",
    val confirmacion: String = "",
    val rol: RolDocente = RolDocente.DOCENTE,
    val pregunta: String = "",
    val respuesta: String = "",
    val nombreError: String? = null,
    val correoError: String? = null,
    val passwordError: String? = null,
    val confirmacionError: String? = null,
    val preguntaError: String? = null,
    val respuestaError: String? = null,
    val errorGeneral: String? = null,
    val guardando: Boolean = false,
    val registrado: Boolean = false
)

/**
 * Registro público de una cuenta (Docente o Instructor).
 * La cuenta queda pendiente hasta que el Administrador la active.
 */
class RegistroViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(RegistroUiState())
    val uiState: StateFlow<RegistroUiState> = _uiState.asStateFlow()

    fun onNombreChange(v: String) = _uiState.update { it.copy(nombre = v, nombreError = Validadores.nombrePersona(v)) }

    fun onCorreoChange(v: String) = _uiState.update {
        it.copy(correo = v, correoError = Validadores.correo(v), errorGeneral = null)
    }

    fun onPasswordChange(v: String) = _uiState.update {
        it.copy(
            password = v,
            passwordError = Validadores.passwordNueva(v),
            confirmacionError = if (it.confirmacion.isNotEmpty()) Validadores.confirmarPassword(v, it.confirmacion) else null
        )
    }

    fun onConfirmacionChange(v: String) = _uiState.update {
        it.copy(confirmacion = v, confirmacionError = Validadores.confirmarPassword(it.password, v))
    }

    fun onRolChange(rol: RolDocente) = _uiState.update { it.copy(rol = rol, errorGeneral = null) }

    fun onPreguntaChange(v: String) = _uiState.update { it.copy(pregunta = v, preguntaError = Validadores.preguntaSeguridad(v)) }

    fun onRespuestaChange(v: String) = _uiState.update { it.copy(respuesta = v, respuestaError = Validadores.respuestaSeguridad(v)) }

    fun registrar() {
        val e = _uiState.value
        val validado = e.copy(
            nombreError = Validadores.nombrePersona(e.nombre),
            correoError = Validadores.correo(e.correo),
            passwordError = Validadores.passwordNueva(e.password),
            confirmacionError = Validadores.confirmarPassword(e.password, e.confirmacion),
            preguntaError = Validadores.preguntaSeguridad(e.pregunta),
            respuestaError = Validadores.respuestaSeguridad(e.respuesta)
        )
        _uiState.value = validado
        val hayErrores = listOf(
            validado.nombreError, validado.correoError, validado.passwordError,
            validado.confirmacionError, validado.preguntaError, validado.respuestaError
        ).any { it != null }
        if (hayErrores) return

        viewModelScope.launch {
            _uiState.update { it.copy(guardando = true, errorGeneral = null) }
            val resultado = authRepository.registrar(e.nombre, e.correo, e.password, e.rol, e.pregunta, e.respuesta)
            _uiState.update {
                when (resultado) {
                    is ResultadoAuth.Exito -> it.copy(guardando = false, registrado = true)
                    is ResultadoAuth.Error -> it.copy(guardando = false, errorGeneral = resultado.mensaje)
                }
            }
        }
    }
}
