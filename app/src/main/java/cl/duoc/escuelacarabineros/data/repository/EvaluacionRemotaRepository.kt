package cl.duoc.escuelacarabineros.data.repository

import cl.duoc.escuelacarabineros.data.local.entity.EvaluacionEntity
import cl.duoc.escuelacarabineros.data.remote.EvaluacionApiService
import cl.duoc.escuelacarabineros.data.remote.EvaluacionDto
import cl.duoc.escuelacarabineros.data.remote.ManejoErrores
import retrofit2.HttpException

/**
 * Repositorio REMOTO de evaluaciones: CRUD contra el microservicio ms-evaluaciones.
 * El ViewModel no sabe si los datos vienen de Room o de la red; solo llama a estas funciones.
 */
class EvaluacionRemotaRepository(private val api: EvaluacionApiService) {

    suspend fun listar(docenteCorreo: String? = null): Result<List<EvaluacionDto>> =
        ManejoErrores.ejecutar { api.listar(docenteCorreo) }

    suspend fun crear(evaluacion: EvaluacionDto, clave: String? = null): Result<EvaluacionDto> =
        ManejoErrores.ejecutar { api.crear(evaluacion, clave) }

    suspend fun actualizar(id: Long, evaluacion: EvaluacionDto): Result<EvaluacionDto> =
        ManejoErrores.ejecutar { api.actualizar(id, evaluacion) }

    suspend fun eliminar(id: Long): Result<Unit> = ManejoErrores.ejecutar {
        val respuesta = api.eliminar(id)
        if (!respuesta.isSuccessful) throw HttpException(respuesta)
    }

    companion object {
        /** Convierte la evaluación guardada en Room al JSON que espera el microservicio. */
        fun aDto(local: EvaluacionEntity, nombreRubrica: String, docenteCorreo: String) = EvaluacionDto(
            rubrica = nombreRubrica,
            docenteCorreo = docenteCorreo,
            evaluado = local.evaluado,
            tipo = local.tipo,
            sede = local.sede,
            notaCentesimas = local.notaCentesimas,
            porcentajeLogro = local.porcentajeLogro,
            detalle = local.detalle,
            comentario = local.comentario,
            latitud = local.latitud,
            longitud = local.longitud,
            fecha = local.fecha
        )
    }
}
