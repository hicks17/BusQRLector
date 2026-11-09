package jsapps.qr.lector.feature.profile.presentation

import androidx.compose.runtime.Stable

@Stable
interface ProfileActions {
    fun refresh()
    fun onShowBatteryGuide()
    fun onDismissBatteryGuide()
    fun onLogoutClick()
    fun onConfirmLogout()
    fun onDismissLogout()
}
