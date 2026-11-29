package jsapps.qr.lector.feature.trips.presentation.detail

import androidx.compose.runtime.Stable

@Stable
interface ServiceDetailActions {
    fun refresh()
    fun onMainAction()
    fun onEarlyFinish()
    fun onConfirmEarlyFinish()
    fun onDismissEarlyFinish()
    fun onFinishPassengersChange(value: String)
    fun onFinishKmChange(value: String)
    fun onUseGpsKm()
    fun onSubmitFinish()
    fun onDismissFinish()
    fun onDismissRejection(actionId: Long)
    fun onDismissActionError()
    fun onPermissionsRequestHandled()
    fun onNextStepShown()

    // Pasajeros a bordo (función heredada)
    fun updatePassengersCount(count: Int)
    fun addPassengerWithoutQr()
    fun removePassenger()
}
