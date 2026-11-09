package jsapps.qr.lector.core.commands

/**
 * Comando remoto de monitoreo (APP-OPERADOR-API.md §4). Llega en las respuestas de latido y posiciones, en
 * `GET /app/comandos` y por socket; hoy solo existe `ping` ("Probar conexión").
 */
data class RemoteCommand(
    val id: Long,
    val type: String,
) {
    val isPing: Boolean get() = type == TYPE_PING

    companion object {
        const val TYPE_PING = "ping"
    }
}

/**
 * Destino de los comandos que llegan por cualquier canal. No bloquea: quien lo llama (p. ej. el envío de puntos) sigue
 * con lo suyo mientras se contesta.
 */
fun interface RemoteCommandSink {
    fun submit(commands: List<RemoteCommand>)
}
