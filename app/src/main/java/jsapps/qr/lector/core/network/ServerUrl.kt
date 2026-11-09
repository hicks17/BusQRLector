package jsapps.qr.lector.core.network

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/** Normaliza lo que escribe el usuario o trae local.properties: http(s), sin `/app`, con `/` final. */
object ServerUrl {

    fun parse(raw: String?): HttpUrl? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        val url = trimmed.toHttpUrlOrNull() ?: return null
        val withSlash = if (url.toString().endsWith("/")) url.toString() else "$url/"
        return withSlash.toHttpUrlOrNull()
    }
}
