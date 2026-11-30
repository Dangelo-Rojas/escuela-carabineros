package cl.duoc.escuelacarabineros.data.repository

import cl.duoc.escuelacarabineros.data.remote.ClimaApiService
import cl.duoc.escuelacarabineros.data.remote.ManejoErrores

/** Clima ya "traducido" para mostrarlo en pantalla. */
data class Clima(
    val temperatura: Double,
    val humedad: Int?,
    val viento: Double?,
    val descripcion: String
)

/**
 * Repositorio de la API EXTERNA Open-Meteo: obtiene el clima actual
 * en la ubicación GPS donde se aplica la evaluación en terreno.
 */
class ClimaRepository(private val api: ClimaApiService) {

    suspend fun obtenerClima(latitud: Double, longitud: Double): Result<Clima> = ManejoErrores.ejecutar {
        val actual = api.climaActual(latitud, longitud).actual
            ?: throw IllegalStateException("La API del clima no envió datos")
        val temperatura = actual.temperatura
            ?: throw IllegalStateException("La API del clima no envió la temperatura")
        Clima(
            temperatura = temperatura,
            humedad = actual.humedad,
            viento = actual.viento,
            descripcion = describir(actual.codigo)
        )
    }

    companion object {
        /** Traduce el código WMO (estándar meteorológico) que entrega Open-Meteo. */
        fun describir(codigo: Int?): String = when (codigo) {
            0 -> "Despejado"
            1, 2 -> "Parcialmente nublado"
            3 -> "Nublado"
            45, 48 -> "Niebla"
            in 51..57 -> "Llovizna"
            in 61..67 -> "Lluvia"
            in 71..77 -> "Nieve"
            in 80..82 -> "Chubascos"
            in 95..99 -> "Tormenta"
            else -> "Sin información"
        }
    }
}
