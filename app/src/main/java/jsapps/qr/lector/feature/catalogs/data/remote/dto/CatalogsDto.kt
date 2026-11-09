package jsapps.qr.lector.feature.catalogs.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** `GET /app/catalogos` (APP-OPERADOR-API.md §3.4). */
@Serializable
data class CatalogsDto(
    @SerialName("incidencia_tipos") val incidentTypes: List<CatalogItemDto> = emptyList(),
    @SerialName("incidente_causas") val incidentCauses: List<CatalogItemDto> = emptyList(),
    @SerialName("incidente_efectos") val incidentEffects: List<CatalogItemDto> = emptyList(),
)

@Serializable
data class CatalogItemDto(
    @SerialName("id") val id: Long,
    @SerialName("clave") val key: String,
    @SerialName("nombre") val name: String,
)
