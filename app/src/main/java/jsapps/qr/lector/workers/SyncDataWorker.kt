package jsapps.qr.lector.workers

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class SyncDataWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    //private val pendingRecordsRepository: PendingRecordsRepository, // tu repo de Room
    //private val firestoreRepository: FirestoreRepository            // tu repo de Firestore
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            // 1. Verificar conexión a internet
            if (!isNetworkAvailable()) return Result.retry()

            // 2. Obtener registros pendientes de Room
            //val pending = pendingRecordsRepository.getPendingRecords()
            //if (pending.isEmpty()) return Result.success()

            // 3. Subir a Firestore
            //firestoreRepository.uploadRecords(pending)

            // 4. Si subió bien → borrar de Room
            //pendingRecordsRepository.deletePendingRecords(pending)

            Result.success()

        } catch (e: Exception) {
            // Si falla → WorkManager lo reintenta automáticamente
            Result.retry()
        }
    }

    private fun isNetworkAvailable(): Boolean {
        val connectivityManager = applicationContext
            .getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}