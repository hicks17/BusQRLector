package jsapps.qr.lector.domain.model

data class Stop(
    val id: Int,
    val name: String,
    val eta: String, // formato "00:00"
    val lat: Double,
    val lng: Double
)
