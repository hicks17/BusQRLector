package jsapps.qr.lector.di


import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import jsapps.qr.lector.data.remote.AuthService
import jsapps.qr.lector.data.remote.GeneralApi
import jsapps.qr.lector.data.remote.ServicesApi
import jsapps.qr.lector.data.repository.AuthRepositoryImpl
import jsapps.qr.lector.data.repository.GeneralRepositoryImpl
import jsapps.qr.lector.data.repository.ServicesRepositoryImpl
import jsapps.qr.lector.domain.repository.AuthRepository
import jsapps.qr.lector.domain.repository.GeneralRepository
import jsapps.qr.lector.domain.repository.ServicesRepository
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RetrofitModule {

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        return OkHttpClient.Builder()
            .addInterceptor(logging)
            .addInterceptor { chain ->
                val original = chain.request()
                val url = original.url.newBuilder()
                    //.addQueryParameter("apiKey", BuildConfig.ATLAS_API_KEY)
                    .build()
                chain.proceed(original.newBuilder().url(url).build())
            }
            .callTimeout(7, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(
        okHttpClient: OkHttpClient,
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
    fun provideServicesApi(retrofit: Retrofit): ServicesApi {
        return retrofit.create(ServicesApi::class.java)
    }

    @Provides
    @Singleton
    fun provideAuthService(retrofit: Retrofit): AuthService {
        return retrofit.create(AuthService::class.java)
    }

    @Provides
    @Singleton
    fun provideAuthRepository(authService: AuthService): AuthRepository {
        return AuthRepositoryImpl(authService)
    }

    @Provides
    @Singleton
    fun provideServicesRepository(servicesApi: ServicesApi): ServicesRepository  {
        return ServicesRepositoryImpl(servicesApi)

    }

    @Provides
    @Singleton
    fun provideGeneralApi(retrofit: Retrofit): GeneralApi {
        return retrofit.create(GeneralApi::class.java)
    }

    @Provides
    @Singleton
    fun provideGeneralRepository(generalApi: GeneralApi): GeneralRepository {
        return GeneralRepositoryImpl(generalApi)
    }
}