package jsapps.qr.lector.domain.usecases

import androidx.compose.animation.core.copy
import com.google.firebase.Timestamp
import jsapps.qr.lector.domain.repository.FirebaseRepository
import jsapps.qr.lector.domain.model.Registers
import jsapps.qr.lector.domain.model.SyncStatus
import jsapps.qr.lector.core.Resource
import javax.inject.Inject

class ScanQRCodeUseCase @Inject constructor(private val repository: FirebaseRepository
) {
    suspend operator fun invoke(qrId: String, location: Pair<Double, Double>): Resource<Registers> {
        // 1. Intentar buscar al pasajero
        val result = repository.getPassengerByQR(qrId)

        return when (result) {
            is Resource.Success -> {
                // Pasajero encontrado, procedemos a registrar el escaneo
                val scanData = result.data.copy(
                    date = Timestamp.now(),
                    latitude = location.first,
                    longitude = location.second,
                    syncStatus = SyncStatus.SYNCED
                )
                repository.insertScanRecord(scanData)
                Resource.Success(scanData)
            }
            is Resource.Error -> {
                // Aquí manejamos la lógica offline
                if (result.message.contains("Network", ignoreCase = true) ||
                    result.message.contains("unavailable", ignoreCase = true)) {

                    // No hay internet, pero el ID es un formato válido?
                    // Creamos un registro "fantasma" para sincronizar después
                    val offlineRecord = Registers(
                        id = qrId,
                        passengerName = "Pendiente de sincronizar",
                        date = Timestamp.now(),
                        latitude = location.first,
                        longitude = location.second,
                        syncStatus = SyncStatus.SYNCED,
                        unit = "161",
                        route = "50",
                        operator = "juam"
                    )
                    repository.insertScanRecord(offlineRecord)
                    Resource.Success(offlineRecord)
                } else {
                    // El error es porque el usuario NO existe realmente
                    Resource.Error("El código QR no pertenece a un usuario válido")
                }
            }
            else -> result
        }
    }
}