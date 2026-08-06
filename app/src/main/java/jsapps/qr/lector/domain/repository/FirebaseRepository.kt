package jsapps.qr.lector.domain.repository

import jsapps.qr.lector.core.Resource
import jsapps.qr.lector.domain.model.Registers

interface FirebaseRepository {

    // Consulta al pasajero (si hay internet trae datos, si no, intentará de caché)
    suspend fun getPassengerByQR(qrId: String): Resource<Registers>

    // Inserta el registro del escaneo
    suspend fun insertScanRecord(record: Registers): Resource<Unit>

    suspend fun getAllRegistersByChofer(choferId: String): List<Registers>


}