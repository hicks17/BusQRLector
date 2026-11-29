package jsapps.qr.lector.core.session

/** Lo que el servidor dice de la empresa del operador. null = no lo mandó, y entonces no restringe nada. */
data class CompanyInfo(
    val active: Boolean? = null,
    val passengerQr: Boolean? = null,
    /** Direcciones dentro de la app; todavía no hay función que la use. */
    val directions: Boolean? = null,
)
