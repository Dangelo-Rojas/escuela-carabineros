package cl.duoc.escuelacarabineros.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/*
 * Interfaces de Retrofit: cada función es un endpoint (verbo HTTP + ruta).
 * Retrofit genera el código que hace la petición y convierte el JSON.
 */

/** Microservicio propio ms-usuarios → http://10.0.2.2:8081/api/v1/usuarios */
interface UsuarioApiService {

    @GET("api/v1/usuarios")
    suspend fun listar(): List<UsuarioDto>

    @GET("api/v1/usuarios/{id}")
    suspend fun buscar(@Path("id") id: Long): UsuarioDto

    @POST("api/v1/usuarios")
    suspend fun crear(@Body usuario: UsuarioRequest): UsuarioDto

    @PUT("api/v1/usuarios/{id}")
    suspend fun actualizar(@Path("id") id: Long, @Body usuario: UsuarioRequest): UsuarioDto

    @DELETE("api/v1/usuarios/{id}")
    suspend fun eliminar(@Path("id") id: Long): Response<Unit>

    @POST("api/v1/usuarios/login")
    suspend fun login(@Body datos: LoginRequest): UsuarioDto
}

/** Microservicio propio ms-evaluaciones → http://10.0.2.2:8082/api/v1/evaluaciones */
interface EvaluacionApiService {

    @GET("api/v1/evaluaciones")
    suspend fun listar(@Query("docente") docenteCorreo: String? = null): List<EvaluacionDto>

    @GET("api/v1/evaluaciones/{id}")
    suspend fun buscar(@Path("id") id: Long): EvaluacionDto

    @POST("api/v1/evaluaciones")
    suspend fun crear(
        @Body evaluacion: EvaluacionDto,
        @Header("Idempotency-Key") clave: String? = null
    ): EvaluacionDto

    @PUT("api/v1/evaluaciones/{id}")
    suspend fun actualizar(@Path("id") id: Long, @Body evaluacion: EvaluacionDto): EvaluacionDto

    @DELETE("api/v1/evaluaciones/{id}")
    suspend fun eliminar(@Path("id") id: Long): Response<Unit>
}

/** API externa Open-Meteo (gratuita, sin API key) → https://api.open-meteo.com/v1/forecast */
interface ClimaApiService {

    @GET("v1/forecast")
    suspend fun climaActual(
        @Query("latitude") latitud: Double,
        @Query("longitude") longitud: Double,
        @Query("current") variables: String = "temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m",
        @Query("timezone") zonaHoraria: String = "auto"
    ): ClimaRespuesta
}
