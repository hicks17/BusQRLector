package jsapps.qr.lector.core.network.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import jsapps.qr.lector.BuildConfig
import jsapps.qr.lector.core.network.AuthInterceptor
import jsapps.qr.lector.core.network.NetworkJson
import jsapps.qr.lector.core.network.ServerUrl
import jsapps.qr.lector.core.network.ServerUrlInterceptor
import jsapps.qr.lector.core.session.SecureStore
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    private val buildBaseUrl = requireNotNull(ServerUrl.parse(BuildConfig.BASE_URL)) {
        "BASE_URL inválida en local.properties: ${BuildConfig.BASE_URL}"
    }

    @Provides
    @Singleton
    fun provideJson(): Json = NetworkJson

    @Provides
    @Singleton
    fun provideOkHttpClient(secureStore: SecureStore): OkHttpClient {
        // runBlocking: los interceptores de OkHttp son síncronos y corren en hilos de OkHttp, no en Main;
        // DataStore conserva el valor en memoria después de la primera lectura.
        val builder = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .callTimeout(60, TimeUnit.SECONDS)

        if (BuildConfig.ALLOW_SERVER_URL_OVERRIDE) {
            builder.addInterceptor(
                ServerUrlInterceptor(buildBaseUrl) {
                    runBlocking { ServerUrl.parse(secureStore.currentServerUrlOverride()) }
                }
            )
        }
        builder.addInterceptor(AuthInterceptor { runBlocking { secureStore.currentSession()?.token } })

        if (BuildConfig.DEBUG) {
            // BASIC: método, URL, código y tiempo. Nunca BODY: el login lleva el PIN y la respuesta el token.
            builder.addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BASIC
                    redactHeader(AuthInterceptor.HEADER)
                }
            )
        }
        return builder.build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient, json: Json): Retrofit =
        Retrofit.Builder()
            .baseUrl(buildBaseUrl)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
}
