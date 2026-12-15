package cl.duoc.escuelacarabineros.data.remote

import com.google.gson.Gson
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException

/**
 * Ejecuta una llamada de red y la envuelve en un Result:
 * - éxito  -> Result.success(dato)
 * - error  -> Result.failure con un mensaje entendible para el usuario.
 */
object ManejoErrores {

    const val SIN_CONEXION = "No se pudo conectar con el servidor. Revisa que los microservicios estén encendidos."

    suspend fun <T> ejecutar(bloque: suspend () -> T): Result<T> = try {
        Result.success(bloque())
    } catch (e: CancellationException) {
        throw e // no se atrapa: la corrutina fue cancelada (ej. se cerró la pantalla)
    } catch (e: HttpException) {
        Result.failure(Exception(mensajeDe(e), e))
    } catch (e: IOException) {
        Result.failure(Exception(SIN_CONEXION))
    } catch (e: Exception) {
        Result.failure(Exception(e.message ?: "Error inesperado"))
    }

    /** Lee el campo "mensaje" del JSON de error del microservicio (404, 409, 400...). */
    fun mensajeDe(e: HttpException): String {
        val cuerpo = try {
            e.response()?.errorBody()?.string()
        } catch (ex: Exception) {
            null
        }
        val mensaje = cuerpo?.let {
            try {
                Gson().fromJson(it, ErrorApi::class.java)?.mensaje
            } catch (ex: Exception) {
                null
            }
        }
        return if (mensaje.isNullOrBlank()) "Error del servidor (${e.code()})" else mensaje
    }
}
