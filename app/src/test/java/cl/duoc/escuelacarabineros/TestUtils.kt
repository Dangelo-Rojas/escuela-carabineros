package cl.duoc.escuelacarabineros

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import retrofit2.HttpException
import retrofit2.Response

/**
 * Regla JUnit: reemplaza Dispatchers.Main (que no existe fuera de Android)
 * por un dispatcher de prueba, para poder probar los ViewModel.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    val dispatcher: TestDispatcher = UnconfinedTestDispatcher()
) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)
    override fun finished(description: Description) = Dispatchers.resetMain()
}

/** Crea el error HTTP que devolvería un microservicio (ej. 404 o 409 con su JSON). */
fun errorHttp(codigo: Int, mensaje: String): HttpException = HttpException(
    Response.error<Any>(
        codigo,
        """{"status":$codigo,"mensaje":"$mensaje"}""".toResponseBody("application/json".toMediaType())
    )
)
