package jsapps.qr.lector.feature.location.presentation.permissions

import androidx.annotation.StringRes
import jsapps.qr.lector.R
import java.util.Locale

/** Guía por fabricante para que el sistema no mate el servicio (§6.2, https://dontkillmyapp.com). */
enum class ManufacturerGuide(@param:StringRes val textRes: Int, val slug: String?) {
    XIAOMI(R.string.battery_guide_xiaomi, "xiaomi"),
    HUAWEI(R.string.battery_guide_huawei, "huawei"),
    SAMSUNG(R.string.battery_guide_samsung, "samsung"),
    OPPO(R.string.battery_guide_oppo, "oppo"),
    REALME(R.string.battery_guide_oppo, "realme"),
    ONEPLUS(R.string.battery_guide_oppo, "oneplus"),
    VIVO(R.string.battery_guide_oppo, "vivo"),
    MOTOROLA(R.string.battery_guide_motorola, "motorola"),
    OTHER(R.string.battery_guide_other, null);

    val url: String get() = slug?.let { "https://dontkillmyapp.com/$it" } ?: "https://dontkillmyapp.com"

    companion object {
        fun from(manufacturer: String): ManufacturerGuide = when (manufacturer.lowercase(Locale.ROOT).trim()) {
            "xiaomi", "redmi", "poco" -> XIAOMI
            "huawei", "honor" -> HUAWEI
            "samsung" -> SAMSUNG
            "oppo" -> OPPO
            "realme" -> REALME
            "oneplus" -> ONEPLUS
            "vivo" -> VIVO
            "motorola", "lenovo" -> MOTOROLA
            else -> OTHER
        }
    }
}
