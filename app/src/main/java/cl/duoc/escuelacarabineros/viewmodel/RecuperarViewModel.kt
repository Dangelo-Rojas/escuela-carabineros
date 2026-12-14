package cl.duoc.escuelacarabineros.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.escuelacarabineros.data.repository.AuthRepository
import cl.duoc.escuelacarabineros.data.repository.ResultadoAuth
import cl.duoc.escuelacarabineros.utils.Validadores
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RecuperarUiState(
    val paso: Int = 1, // 1: ingresar correo · 2: responder y crear la nueva contraseña
    val correo: String = "",
    val pregunta: String = "",
    val respuesta: String = "",
    val nueva: String = "",
    val confirmacion: String = "",
    val correoError: String? = null,
    val respuestaError: String? = null,
    val nuevaError: String? = null,
    val confirmacionError: String? = null,
    val errorGeneral: String? = null,
    val cargando: Boolean = false,
    val completado: Boolean = false
)

/** Recuperación de contraseña en dos pasos con pregunta de seguridad. */
class RecuperarViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(RecuperarUiState())
    val uiState: StateFlow<RecuperarUiState> = _uiState.asStateFlow()

    fun onCorreoChange(v: String) = _uiState.update {
        it.copy(correo = v, correoError = Validadores.correo(v), errorGeneral = null)
    }

    fun onRespuestaChange(v: String) = _uiState.update {
        it.copy(respuesta = v, respuestaError = Validadores.respuestaSeguridad(v), errorGeneral = null)
    }

    fun onNuevaChange(v: String) = _uiState.update {
        it.copy(
            nueva = v,
            nuevaError = Validadores.passwordNueva(v),
            confirmacionError = if (it.confirmacion.isNotEmpty()) Validadores.confirmarPassword(v, it.confirmacion) else null
        )
    }

    fun onConfirmacionChange(v: String) = _uiState.update {
        it.copy(confirmacion = v, confirmacionError = Validadores.confirmarPassword(it.nueva, v))
    }

    /** Paso 1: busca la pregunta de seguridad de la cuenta. */
    fun buscarCuenta() {
        val error = Validadores.correo(_uiState.value.correo)
        _uiState.update { it.copy(correoError = error) }
        if (error != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, errorGeneral = null) }
            val pregunta = authRepository.preguntaDeRecuperacion(_uiState.value.correo)
            _uiState.update {
                if (pregunta == null) {
                    it.copy(cargando = false, errorGeneral = "No hay una cuenta con pregunta de seguridad para ese correo. Contacta al administrador.")
                } else {
                    it.copy(cargando = false, paso = 2, pregunta = pregunta)
                }
            }
        }
    }

    /** Paso 2: valida la respuesta y guarda la nueva contraseña. */
    fun cambiarPassword() {
        val e = _uiState.value
        val validado = e.copy(
            respuestaError = Validadores.respuestaSeguridad(e.respuesta),
            nuevaError = Validadores.passwordNueva(e.nueva),
            confirmacionError = Validadores.confirmarPassword(e.nueva, e.confirmacion)
        )
        _uiState.value = validado
        if (listOf(validado.respuestaError, validado.nuevaError, validado.confirmacionError).any { it != null }) return

        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, errorGeneral = null) }
            val resultado = authRepository.recuperarPassword(e.correo, e.respuesta, e.nueva)
            _uiState.update {
                when (resultado) {
                    is ResultadoAuth.Exito -> it.copy(cargando = false, completado = true)
                    is ResultadoAuth.Error -> it.copy(cargando = false, errorGeneral = resultado.mensaje)
                }
            }
        }
    }

    fun volverAlPaso1() = _uiState.update { RecuperarUiState(correo = it.correo) }
}
