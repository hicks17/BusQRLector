package jsapps.qr.lector.feature.catalogs.data.remote

import jsapps.qr.lector.feature.catalogs.data.remote.dto.CatalogsDto
import retrofit2.http.GET

interface CatalogsApi {

    @GET("app/catalogos")
    suspend fun catalogs(): CatalogsDto
}
