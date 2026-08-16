package jsapps.qr.lector.data.model

data class AddPassengerQrRequestDto(
    val passengerId: Int,
    val lat: Double,
    val lng: Double
)
