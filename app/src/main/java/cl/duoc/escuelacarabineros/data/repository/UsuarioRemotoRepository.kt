package cl.duoc.escuelacarabineros.data.repository

import cl.duoc.escuelacarabineros.data.remote.LoginRequest
import cl.duoc.escuelacarabineros.data.remote.ManejoErrores
import cl.duoc.escuelacarabineros.data.remote.UsuarioApiService
import cl.duoc.escuelacarabineros.data.remote.UsuarioDto
import cl.duoc.escuelacarabineros.data.remote.UsuarioRequest
import retrofit2.HttpException

/** Repositorio REMOTO de usuarios: CRUD contra el microservicio ms-usuarios. */
class UsuarioRemotoRepository(private val api: UsuarioApiService) {

    suspend fun listar(): Result<List<UsuarioDto>> = ManejoErrores.ejecutar { api.listar() }

    suspend fun crear(usuario: UsuarioRequest): Result<UsuarioDto> =
        ManejoErrores.ejecutar { api.crear(normalizar(usuario)) }

    suspend fun actualizar(id: Long, usuario: UsuarioRequest): Result<UsuarioDto> =
        ManejoErrores.ejecutar { api.actualizar(id, normalizar(usuario)) }

    suspend fun eliminar(id: Long): Result<Unit> = ManejoErrores.ejecutar {
        val respuesta = api.eliminar(id)
        if (!respuesta.isSuccessful) throw HttpException(respuesta)
    }

    suspend fun login(correo: String, password: String): Result<UsuarioDto> =
        ManejoErrores.ejecutar { api.login(LoginRequest(correo.trim().lowercase(), password)) }

    /** Limpia espacios y deja el correo en minúsculas antes de enviarlo. */
    private fun normalizar(u: UsuarioRequest) = u.copy(
        nombre = u.nombre.trim(),
        correo = u.correo.trim().lowercase(),
        password = u.password?.takeIf { it.isNotBlank() }
    )
}
