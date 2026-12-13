package jsapps.qr.lector.core.device

/**
 * Valor de `red` del latido y de la respuesta a comandos (`wifi`, `4g`, `5g`, `3g`, `sin_red`…; máx. 20 caracteres).
 * La web lo muestra tal cual en la columna SEÑAL.
 */
object NetworkLabel {
    const val NONE = "sin_red"
    const val WIFI = "wifi"
    const val ETHERNET = "ethernet"
    const val VPN = "vpn"
    const val OTHER = "otra"

    /** Datos móviles sin generación conocida. */
    const val CELLULAR = "celular"

    /** [subtype] es un `TelephonyManager.NETWORK_TYPE_*`. 5G NSA se reporta como LTE, así que aparece como 4g. */
    fun cellular(subtype: Int): String = when (subtype) {
        NETWORK_TYPE_NR -> "5g"
        NETWORK_TYPE_LTE, NETWORK_TYPE_IWLAN -> "4g"
        NETWORK_TYPE_UMTS, NETWORK_TYPE_EVDO_0, NETWORK_TYPE_EVDO_A, NETWORK_TYPE_HSDPA, NETWORK_TYPE_HSUPA,
        NETWORK_TYPE_HSPA, NETWORK_TYPE_EVDO_B, NETWORK_TYPE_EHRPD, NETWORK_TYPE_HSPAP, NETWORK_TYPE_TD_SCDMA -> "3g"
        NETWORK_TYPE_GPRS, NETWORK_TYPE_EDGE, NETWORK_TYPE_CDMA, NETWORK_TYPE_1XRTT, NETWORK_TYPE_IDEN,
        NETWORK_TYPE_GSM -> "2g"
        else -> CELLULAR
    }

    // Valores de TelephonyManager; copiados porque NR es de API 29 y minSdk es 26.
    private const val NETWORK_TYPE_GPRS = 1
    private const val NETWORK_TYPE_EDGE = 2
    private const val NETWORK_TYPE_UMTS = 3
    private const val NETWORK_TYPE_CDMA = 4
    private const val NETWORK_TYPE_EVDO_0 = 5
    private const val NETWORK_TYPE_EVDO_A = 6
    private const val NETWORK_TYPE_1XRTT = 7
    private const val NETWORK_TYPE_HSDPA = 8
    private const val NETWORK_TYPE_HSUPA = 9
    private const val NETWORK_TYPE_HSPA = 10
    private const val NETWORK_TYPE_IDEN = 11
    private const val NETWORK_TYPE_EVDO_B = 12
    private const val NETWORK_TYPE_LTE = 13
    private const val NETWORK_TYPE_EHRPD = 14
    private const val NETWORK_TYPE_HSPAP = 15
    private const val NETWORK_TYPE_GSM = 16
    private const val NETWORK_TYPE_TD_SCDMA = 17
    private const val NETWORK_TYPE_IWLAN = 18
    private const val NETWORK_TYPE_NR = 20
}
