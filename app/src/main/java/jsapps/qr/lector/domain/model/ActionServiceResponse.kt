package jsapps.qr.lector.domain.model

import java.time.Instant
import java.time.LocalDateTime

data class ActionServiceResponse(
    val serviceId: Int,
    val status: String,
    val dateTime: Instant
)
