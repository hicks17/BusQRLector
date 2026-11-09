package jsapps.qr.lector.core.network

import okhttp3.Interceptor
import okhttp3.Response
import retrofit2.Invocation

class AuthInterceptor(private val tokenProvider: () -> String?) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val isPublic = request.tag(Invocation::class.java)?.method()?.isAnnotationPresent(PublicEndpoint::class.java) == true
        if (isPublic || request.header(HEADER) != null) return chain.proceed(request)
        val token = tokenProvider() ?: return chain.proceed(request)
        return chain.proceed(request.newBuilder().header(HEADER, BEARER_PREFIX + token).build())
    }

    companion object {
        const val HEADER = "Authorization"
        const val BEARER_PREFIX = "Bearer "
    }
}
