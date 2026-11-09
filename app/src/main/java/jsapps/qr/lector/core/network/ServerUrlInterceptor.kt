package jsapps.qr.lector.core.network

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Solo en dev: redirige cada petición a la URL que el usuario puso en Ajustes, que tiene prioridad sobre la
 * de BuildConfig. Retrofit se arma una vez con la URL del flavor, así que la sustitución ocurre aquí.
 */
class ServerUrlInterceptor(
    private val buildBaseUrl: HttpUrl,
    private val overrideProvider: () -> HttpUrl?,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val override = overrideProvider() ?: return chain.proceed(request)
        val rewritten = rewrite(request.url, buildBaseUrl, override) ?: return chain.proceed(request)
        return chain.proceed(request.newBuilder().url(rewritten).build())
    }

    companion object {
        fun rewrite(url: HttpUrl, from: HttpUrl, to: HttpUrl): HttpUrl? {
            val original = url.toString()
            val base = from.toString()
            if (!original.startsWith(base)) return null
            return (to.toString() + original.removePrefix(base)).toHttpUrlOrNull()
        }
    }
}
