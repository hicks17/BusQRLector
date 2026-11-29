package jsapps.qr.lector.core.featureflags

import jsapps.qr.lector.core.featureflags.domain.FeatureFlag
import jsapps.qr.lector.core.featureflags.domain.FeatureFlagResolver
import jsapps.qr.lector.core.session.CompanyInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeatureFlagResolverTest {

    private fun resolve(company: CompanyInfo?) = FeatureFlagResolver.resolve(FeatureFlag.PASSENGER_QR, company)

    @Test
    fun `while the server does not send the value the default applies`() {
        assertEquals(FeatureFlag.PASSENGER_QR.default, resolve(null))
        assertEquals(FeatureFlag.PASSENGER_QR.default, resolve(CompanyInfo(active = true, directions = false)))
    }

    @Test
    fun `the company turns it on and off`() {
        assertTrue(resolve(CompanyInfo(passengerQr = true)))
        assertFalse(resolve(CompanyInfo(passengerQr = false)))
    }
}
