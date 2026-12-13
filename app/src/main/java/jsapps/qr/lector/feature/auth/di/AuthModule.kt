package jsapps.qr.lector.feature.auth.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import jsapps.qr.lector.core.session.SessionStartListener
import jsapps.qr.lector.feature.auth.data.AuthRepositoryImpl
import jsapps.qr.lector.feature.auth.data.CompanyInfoRefreshOnLogin
import jsapps.qr.lector.feature.auth.data.remote.AuthApi
import jsapps.qr.lector.feature.auth.domain.AuthRepository
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AuthModule {

    @Binds
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    @IntoSet
    abstract fun bindCompanyInfoRefreshOnLogin(impl: CompanyInfoRefreshOnLogin): SessionStartListener

    companion object {
        @Provides
        @Singleton
        fun provideAuthApi(retrofit: Retrofit): AuthApi = retrofit.create(AuthApi::class.java)
    }
}
