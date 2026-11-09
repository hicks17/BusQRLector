package jsapps.qr.lector.core.device

import org.junit.Assert.assertEquals
import org.junit.Test

class NetworkLabelTest {

    @Test
    fun `cellular generation from the TelephonyManager network type`() {
        assertEquals("5g", NetworkLabel.cellular(20))
        assertEquals("4g", NetworkLabel.cellular(13))
        assertEquals("3g", NetworkLabel.cellular(15))
        assertEquals("3g", NetworkLabel.cellular(3))
        assertEquals("2g", NetworkLabel.cellular(2))
        assertEquals("celular", NetworkLabel.cellular(0))
    }

    @Test
    fun `every label fits the 20 characters the server accepts`() {
        val labels = (0..30).map(NetworkLabel::cellular) + listOf(
            NetworkLabel.NONE, NetworkLabel.WIFI, NetworkLabel.ETHERNET, NetworkLabel.VPN, NetworkLabel.OTHER,
        )
        labels.forEach { assert(it.length <= 20) { it } }
    }
}
