package cl.duoc.escuelacarabineros.data.remote

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Crea los clientes Retrofit (uno por servidor).
 * 10.0.2.2 es la dirección con que el EMULADOR ve el "localhost" del PC,
 * donde corren los microservicios Spring Boot.
 */
object RetrofitClient {

    const val URL_USUARIOS = "http://10.0.2.2:8081/"
    const val URL_EVALUACIONES = "http://10.0.2.2:8082/"
    const val URL_CLIMA = "https://api.open-meteo.com/"

    // Muestra cada petición y respuesta en Logcat (filtro: "okhttp")
    private val cliente: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY })
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    private fun crear(baseUrl: String): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(cliente)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val usuarioApi: UsuarioApiService by lazy { crear(URL_USUARIOS).create(UsuarioApiService::class.java) }
    val evaluacionApi: EvaluacionApiService by lazy { crear(URL_EVALUACIONES).create(EvaluacionApiService::class.java) }
    val climaApi: ClimaApiService by lazy { crear(URL_CLIMA).create(ClimaApiService::class.java) }
}
