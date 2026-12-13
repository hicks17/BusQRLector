package jsapps.qr.lector.core.featureflags.domain

/**
 * Funciones que el servidor puede quitar o poner por empresa sin publicar otra versión. [default] vale mientras el servidor
 * no mande el valor.
 */
enum class FeatureFlag(val default: Boolean) {
    /** Pasajeros a bordo: escáner QR, registro sin QR, descenso y contador. */
    PASSENGER_QR(default = true),
}
