package cl.duoc.escuelacarabineros.data.repository

import cl.duoc.escuelacarabineros.data.local.dao.EvaluacionDao
import cl.duoc.escuelacarabineros.data.local.entity.EvaluacionConRubrica
import cl.duoc.escuelacarabineros.data.local.entity.EvaluacionEntity
import cl.duoc.escuelacarabineros.data.local.entity.EstadoEnvio
import cl.duoc.escuelacarabineros.utils.FotoStorage
import kotlinx.coroutines.flow.Flow
import retrofit2.HttpException

class EvaluacionRepository(
    private val dao: EvaluacionDao,
    private val fotos: FotoStorage,
    private val programar: (Long) -> Unit
) {

    fun observarHistorial(): Flow<List<EvaluacionConRubrica>> = dao.observarConRubrica()

    suspend fun guardar(evaluacion: EvaluacionEntity): Long {
        val id = dao.insertar(evaluacion)
        if (evaluacion.estadoEnvio == EstadoEnvio.PENDIENTE) programar(id)
        return id
    }

    suspend fun recuperarPendientes() = dao.idsPendientes().forEach(programar)

    suspend fun enviar(id: Long, remoto: EvaluacionRemotaRepository): EstadoEnvio? {
        val local = dao.pendiente(id) ?: return null
        val dto = EvaluacionRemotaRepository.aDto(
            local, requireNotNull(local.rubricaEnvio), requireNotNull(local.correoEnvio)
        )
        val resultado = remoto.crear(dto, requireNotNull(local.claveEnvio))
        val codigo = (resultado.exceptionOrNull()?.cause as? HttpException)?.code()
        val estado = when {
            resultado.isSuccess -> EstadoEnvio.ENVIADA
            codigo != null && codigo in 400..499 && codigo !in listOf(408, 425, 429) -> EstadoEnvio.RECHAZADA
            else -> return EstadoEnvio.PENDIENTE
        }
        dao.registrarEnvio(id, estado)
        return estado
    }

    suspend fun eliminar(evaluacion: EvaluacionEntity) {
        dao.eliminar(evaluacion)
        fotos.eliminar(evaluacion.fotoPath)
    }
}
