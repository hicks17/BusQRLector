package jsapps.qr.lector.core.network

import kotlinx.serialization.json.Json

/**
 * `explicitNulls = false`: los campos null se OMITEN al enviar. El servidor acepta campos ausentes pero
 * responde 400 si recibe `null` en latido, eventos (fecha/lat/lng), incidencias y `finalizar.km`.
 */
val NetworkJson: Json = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    encodeDefaults = true
}
