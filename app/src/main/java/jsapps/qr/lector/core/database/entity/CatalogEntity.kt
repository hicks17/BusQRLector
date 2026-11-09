package jsapps.qr.lector.core.database.entity

import androidx.room.Entity

@Entity(tableName = "catalogs", primaryKeys = ["catalog", "id"])
data class CatalogEntity(
    val catalog: String,
    val id: Long,
    val key: String,
    val name: String,
    val position: Int,
) {
    companion object {
        const val INCIDENT_TYPES = "incidencia_tipos"
        const val INCIDENT_CAUSES = "incidente_causas"
        const val INCIDENT_EFFECTS = "incidente_efectos"
    }
}
