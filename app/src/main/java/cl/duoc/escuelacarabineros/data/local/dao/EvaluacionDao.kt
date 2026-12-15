package cl.duoc.escuelacarabineros.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import cl.duoc.escuelacarabineros.data.local.entity.EstadoEnvio
import androidx.room.Query
import cl.duoc.escuelacarabineros.data.local.entity.EvaluacionConRubrica
import cl.duoc.escuelacarabineros.data.local.entity.EvaluacionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface EvaluacionDao {

    @Insert
    suspend fun insertar(evaluacion: EvaluacionEntity): Long

    @Query("SELECT id FROM evaluaciones WHERE estadoEnvio = 'PENDIENTE'")
    suspend fun idsPendientes(): List<Long>

    @Query("SELECT * FROM evaluaciones WHERE id = :id AND estadoEnvio = 'PENDIENTE'")
    suspend fun pendiente(id: Long): EvaluacionEntity?

    @Query("UPDATE evaluaciones SET estadoEnvio = :estado WHERE id = :id AND estadoEnvio = 'PENDIENTE'")
    suspend fun registrarEnvio(id: Long, estado: EstadoEnvio)

    @Delete
    suspend fun eliminar(evaluacion: EvaluacionEntity)

    @Query(
        """
        SELECT e.*, r.nombre AS nombreRubrica
        FROM evaluaciones e
        INNER JOIN rubricas r ON r.id = e.rubricaId
        ORDER BY e.fecha DESC
        """
    )
    fun observarConRubrica(): Flow<List<EvaluacionConRubrica>>
}
