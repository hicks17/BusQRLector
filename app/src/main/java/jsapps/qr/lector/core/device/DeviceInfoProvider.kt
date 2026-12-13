package jsapps.qr.lector.core.device

import android.os.Build
import jsapps.qr.lector.BuildConfig
import javax.inject.Inject

fun interface DeviceInfoProvider {
    fun get(): DeviceInfo
}

class AndroidDeviceInfoProvider @Inject constructor() : DeviceInfoProvider {
    override fun get(): DeviceInfo = DeviceInfo(
        model = "${Build.MANUFACTURER} ${Build.MODEL}".trim().take(MAX_MODEL_LENGTH),
        osName = "android",
        osVersion = Build.VERSION.RELEASE.orEmpty().take(MAX_VERSION_LENGTH),
        appVersion = BuildConfig.VERSION_NAME.take(MAX_VERSION_LENGTH),
        manufacturer = Build.MANUFACTURER.orEmpty(),
    )

    private companion object {
        // Límites del esquema de login del servidor (modelo ≤ 100, so_version / version_app ≤ 30).
        const val MAX_MODEL_LENGTH = 100
        const val MAX_VERSION_LENGTH = 30
    }
}
