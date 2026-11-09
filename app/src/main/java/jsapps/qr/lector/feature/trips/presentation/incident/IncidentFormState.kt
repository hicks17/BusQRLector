package jsapps.qr.lector.feature.trips.presentation.incident

import jsapps.qr.lector.core.common.GeoPoint
import jsapps.qr.lector.core.ui.UiText
import jsapps.qr.lector.feature.catalogs.domain.CatalogItem
import jsapps.qr.lector.feature.catalogs.domain.Catalogs
import jsapps.qr.lector.feature.trips.domain.TripCommand

/**
 * Incidencias (§4.6): tipo del catálogo y, con "Incidente formal", causa y efecto (ambos obligatorios en ese modo). Debe
 * elegirse al menos tipo o causa.
 */
data class IncidentFormState(
    val catalogs: Catalogs = Catalogs(),
    val catalogsLoading: Boolean = false,
    val catalogsError: UiText? = null,
    val typeId: Long? = null,
    val formal: Boolean = false,
    val causeId: Long? = null,
    val effectId: Long? = null,
    val comment: String = "",
    val isSubmitting: Boolean = false,
    val error: UiText? = null,
) {
    val selectedType: CatalogItem? get() = catalogs.incidentTypes.firstOrNull { it.id == typeId }
    val selectedCause: CatalogItem? get() = catalogs.incidentCauses.firstOrNull { it.id == causeId }
    val selectedEffect: CatalogItem? get() = catalogs.incidentEffects.firstOrNull { it.id == effectId }

    val commentMaxLength: Int get() = TripCommand.COMMENT_MAX_LENGTH

    /** Sin el interruptor, el tipo es obligatorio; con él, el tipo es opcional y causa y efecto son obligatorios. */
    val typeRequired: Boolean get() = !formal

    val isComplete: Boolean
        get() = when {
            formal -> selectedCause != null && selectedEffect != null
            else -> selectedType != null
        }

    val canSubmit: Boolean get() = isComplete && !isSubmitting

    /** Solo se manda lo que está a la vista: con el interruptor apagado, causa y efecto no viajan aunque se hayan elegido. */
    fun toCommand(location: GeoPoint?): TripCommand.ReportIncident? {
        if (!isComplete) return null
        return TripCommand.ReportIncident(
            typeId = selectedType?.id,
            formal = if (formal) TripCommand.FormalIncident(requireNotNull(causeId), requireNotNull(effectId)) else null,
            comment = comment.trim().takeIf { it.isNotEmpty() },
            location = location,
        )
    }

    companion object {
        fun clampComment(value: String): String = value.take(TripCommand.COMMENT_MAX_LENGTH)
    }
}
