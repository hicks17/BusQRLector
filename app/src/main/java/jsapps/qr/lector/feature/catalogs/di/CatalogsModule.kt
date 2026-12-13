package jsapps.qr.lector.feature.catalogs.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import jsapps.qr.lector.core.session.SessionEndListener
import jsapps.qr.lector.core.session.SessionStartListener
import jsapps.qr.lector.feature.catalogs.data.CatalogCacheCleaner
import jsapps.qr.lector.feature.catalogs.data.CatalogRefreshOnLogin
import jsapps.qr.lector.feature.catalogs.data.CatalogRepositoryImpl
import jsapps.qr.lector.feature.catalogs.data.remote.CatalogsApi
import jsapps.qr.lector.feature.catalogs.domain.CatalogRepository
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class CatalogsModule {

    @Binds
    abstract fun bindCatalogRepository(impl: CatalogRepositoryImpl): CatalogRepository

    @Binds
    @IntoSet
    abstract fun bindCatalogRefreshOnLogin(impl: CatalogRefreshOnLogin): SessionStartListener

    @Binds
    @IntoSet
    abstract fun bindCatalogCacheCleaner(impl: CatalogCacheCleaner): SessionEndListener

    companion object {
        @Provides
        @Singleton
        fun provideCatalogsApi(retrofit: Retrofit): CatalogsApi = retrofit.create(CatalogsApi::class.java)
    }
}
