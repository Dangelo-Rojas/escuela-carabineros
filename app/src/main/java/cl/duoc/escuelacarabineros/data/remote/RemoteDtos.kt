package cl.duoc.escuelacarabineros.data.remote

import com.google.gson.annotations.SerializedName

/*
 * DTO (Data Transfer Object = objeto de transferencia de datos):
 * clases que viajan como JSON entre la app y los servidores.
 * Gson convierte JSON <-> objeto Kotlin automáticamente.
 */

// ---------------- ms-evaluaciones (puerto 8082) ----------------

data class EvaluacionDto(
    val id: Long? = null,
    val rubrica: String,
    val docenteCorreo: String,
    val evaluado: String,
    val tipo: String,
    val sede: String,
    val notaCentesimas: Int,
    val porcentajeLogro: Int,
    val detalle: String? = null,
    val comentario: String? = null,
    val latitud: Double? = null,
    val longitud: Double? = null,
    val fecha: Long? = null
)

// ---------------- ms-usuarios (puerto 8081) ----------------

/** Lo que devuelve el servidor (nunca trae la contraseña). */
data class UsuarioDto(
    val id: Long,
    val nombre: String,
    val correo: String,
    val rol: String,
    val activo: Boolean
)

/** Lo que la app envía para crear o editar (password vacía = no cambiarla). */
data class UsuarioRequest(
    val nombre: String,
    val correo: String,
    val password: String?,
    val rol: String,
    val activo: Boolean
)

data class LoginRequest(val correo: String, val password: String)

/** Cuerpo de error que devuelve el GlobalExceptionHandler de los microservicios. */
data class ErrorApi(val status: Int? = null, val mensaje: String? = null)

// ---------------- API externa: Open-Meteo (clima) ----------------

data class ClimaRespuesta(
    val latitude: Double? = null,
    val longitude: Double? = null,
    @SerializedName("current") val actual: ClimaActual? = null
)

data class ClimaActual(
    @SerializedName("temperature_2m") val temperatura: Double? = null,
    @SerializedName("relative_humidity_2m") val humedad: Int? = null,
    @SerializedName("wind_speed_10m") val viento: Double? = null,
    @SerializedName("weather_code") val codigo: Int? = null
)
