package jsapps.qr.lector.core.featureflags.domain

import jsapps.qr.lector.core.session.CompanyInfo

object FeatureFlagResolver {

    fun resolve(flag: FeatureFlag, company: CompanyInfo?): Boolean = when (flag) {
        FeatureFlag.PASSENGER_QR -> company?.passengerQr
    } ?: flag.default
}
