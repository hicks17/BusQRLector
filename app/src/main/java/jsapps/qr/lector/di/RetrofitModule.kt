package jsapps.qr.lector.di


import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import jsapps.qr.lector.BuildConfig
import jsapps.qr.lector.data.remote.AuthService
import jsapps.qr.lector.data.remote.GeneralApi
import jsapps.qr.lector.data.remote.PassengersApi
import jsapps.qr.lector.data.repository.GeneralRepositoryImpl
import jsapps.qr.lector.data.repository.PasswordRecoveryRepositoryImpl
import jsapps.qr.lector.data.repository.PassengersRepositoryImpl
import jsapps.qr.lector.domain.repository.GeneralRepository
import jsapps.qr.lector.domain.repository.PasswordRecoveryRepository
import jsapps.qr.lector.domain.repository.PassengersRepository
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

/**
 * Cliente de las funciones heredadas (QR, pasajeros, versión, OTP) que todavía no tienen endpoint en la API `/app`.
 * El cliente de la API del operador está en core/network/di/NetworkModule.
 */
@Module
@InstallIn(SingletonComponent::class)
object RetrofitModule {

    private const val LEGACY = "legacy"

    @Provides
    @Singleton
    @Named(LEGACY)
    fun provideOkHttpClient(): OkHttpClient {
        val builder = OkHttpClient.Builder().callTimeout(7, TimeUnit.SECONDS)
        if (BuildConfig.DEBUG) {
            builder.addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BASIC
                    redactHeader("Authorization")
                }
            )
        }
        return builder.build()
    }

    @Provides
    @Singleton
    @Named(LEGACY)
    fun provideRetrofit(
        @Named(LEGACY) okHttpClient: OkHttpClient,
        @Named("base_url") baseUrl: String
    ): Retrofit {
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    fun providePassengersApi(@Named(LEGACY) retrofit: Retrofit): PassengersApi {
        return retrofit.create(PassengersApi::class.java)
    }

    @Provides
    @Singleton
    fun provideAuthService(@Named(LEGACY) retrofit: Retrofit): AuthService {
        return retrofit.create(AuthService::class.java)
    }

    @Provides
    @Singleton
    fun providePasswordRecoveryRepository(authService: AuthService): PasswordRecoveryRepository {
        return PasswordRecoveryRepositoryImpl(authService)
    }

    @Provides
    @Singleton
    fun providePassengersRepository(passengersApi: PassengersApi): PassengersRepository {
        return PassengersRepositoryImpl(passengersApi)
    }

    @Provides
    @Singleton
    fun provideGeneralApi(@Named(LEGACY) retrofit: Retrofit): GeneralApi {
        return retrofit.create(GeneralApi::class.java)
    }

    @Provides
    @Singleton
    fun provideGeneralRepository(generalApi: GeneralApi): GeneralRepository {
        return GeneralRepositoryImpl(generalApi)
    }
}
