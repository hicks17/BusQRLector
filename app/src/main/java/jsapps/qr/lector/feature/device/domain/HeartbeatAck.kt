package jsapps.qr.lector.feature.device.domain

import jsapps.qr.lector.core.commands.RemoteCommand
import java.time.Instant

data class HeartbeatAck(
    /** `hora_servidor` (UTC); null si no vino o no se pudo leer. */
    val serverTime: Instant?,
    val commands: List<RemoteCommand>,
)
