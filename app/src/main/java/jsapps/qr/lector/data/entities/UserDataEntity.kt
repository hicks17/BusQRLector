package jsapps.qr.lector.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Tabla de registro único (siempre id = 1): guarda tanto la sesión del usuario
 * (nulleable, se limpia al cerrar sesión) como preferencias persistentes (p.ej. darkMode)
 * que sobreviven al logout.
 */
@Entity(tableName = "userData")
data class UserDataEntity(
    @PrimaryKey
    val id: Int = 1,
    val userId: Int? = null,
    val driverId: Int? = null,
    val unitId: Int? = null,
    val name: String? = null,
    val jwt: String? = null,
    val darkMode: Boolean = false,
    val clientId: Int? = null,
    val clientName: String? = null,
    val avatarUrl: String? = null,
    val companyUrl: String? = null
)