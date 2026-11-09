package jsapps.qr.lector.feature.trips.presentation.incident

import androidx.compose.runtime.Stable

@Stable
interface IncidentActions {
    fun onTypeSelected(id: Long?)
    fun onFormalChange(formal: Boolean)
    fun onCauseSelected(id: Long)
    fun onEffectSelected(id: Long)
    fun onCommentChange(value: String)
    fun onRetryCatalogs()
    fun onSubmit()
}
