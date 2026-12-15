package cl.duoc.escuelacarabineros.data

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import cl.duoc.escuelacarabineros.RubricasApp
import cl.duoc.escuelacarabineros.data.local.entity.EstadoEnvio
import java.util.concurrent.TimeUnit

class EnviarEvaluacionWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val id = inputData.getLong(ID, -1)
        val app = (applicationContext as RubricasApp).container
        return when (app.evaluacionRepository.enviar(id, app.evaluacionRemotaRepository)) {
            EstadoEnvio.PENDIENTE -> Result.retry()
            EstadoEnvio.RECHAZADA -> Result.failure()
            else -> Result.success() // También si ya se envió o se eliminó en el teléfono.
        }
    }

    companion object {
        private const val ID = "evaluacionId"

        fun programar(context: Context, id: Long) {
            val trabajo = OneTimeWorkRequestBuilder<EnviarEvaluacionWorker>()
                .setInputData(workDataOf(ID to id))
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                // Dar tiempo al primer envío desde la pantalla de evaluación.
                .setInitialDelay(15, TimeUnit.SECONDS)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork("evaluacion-$id", ExistingWorkPolicy.KEEP, trabajo)
        }
    }
}
