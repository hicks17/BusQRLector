package jsapps.qr.lector.feature.catalogs.domain

data class Catalogs(
    val incidentTypes: List<CatalogItem> = emptyList(),
    val incidentCauses: List<CatalogItem> = emptyList(),
    val incidentEffects: List<CatalogItem> = emptyList(),
) {
    val isEmpty: Boolean get() = incidentTypes.isEmpty() && incidentCauses.isEmpty() && incidentEffects.isEmpty()
}

/** Se compara por [key] (la `clave` del servidor), nunca por [id]. */
data class CatalogItem(
    val id: Long,
    val key: String,
    val name: String,
)
