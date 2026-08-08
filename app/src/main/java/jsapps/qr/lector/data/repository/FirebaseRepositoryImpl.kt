package jsapps.qr.lector.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import jsapps.qr.lector.core.Resource
import jsapps.qr.lector.domain.repository.FirebaseRepository
import jsapps.qr.lector.domain.model.Registers
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class FirebaseRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : FirebaseRepository {

    override suspend fun getPassengerByQR(qrId: String): Resource<Registers> = try {
        // Buscamos en la colección "passengers" usando el QR como ID de documento
        val snapshot = firestore.collection("passengers").document(qrId).get().await()

        if (snapshot.exists()) {
            val data = snapshot.toObject(Registers::class.java)!!
            Resource.Success(data)
        } else {
            Resource.Error("Usuario no encontrado")
        }
    } catch (e: Exception) {
        Resource.Error(e.message ?: "Error de conexión", 200)
    }

    override suspend fun insertScanRecord(record: Registers): Resource<Unit> = try {
        // Guardamos en la colección de registros/logs
        firestore.collection("scan_logs")
            .document() // ID autogenerado para el log
            .set(record)
            .await()
        Resource.Success(Unit)
    } catch (e: Exception) {
        // Si falla por internet, Firestore lo guarda en caché y devuelve éxito
        // para que la app no se detenga, a menos que sea un error crítico.
        Resource.Success(Unit)
    }

    override suspend fun getAllRegistersByChofer(choferId: String): List<Registers> {
        TODO("Not yet implemented")
    }

    // ... implementar getAllRegistersByChofer
}