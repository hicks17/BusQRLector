package jsapps.qr.lector.core.session

import androidx.datastore.core.CorruptionException
import jsapps.qr.lector.testing.FakeCipher
import jsapps.qr.lector.testing.testSession
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class EncryptedSecureStateSerializerTest {

    private val serializer = EncryptedSecureStateSerializer(FakeCipher)

    @Test
    fun `round trip keeps session device id and server url`() = runTest {
        val state = SecureState(
            deviceId = "3f2a7c1e-9b0d-4c55-8a51-0d6b2f6a9e10",
            session = testSession().toStored(),
            serverUrlOverride = "http://192.168.1.50:8020/",
        )
        val output = ByteArrayOutputStream()
        serializer.writeTo(state, output)

        assertFalse("el token no debe quedar en claro", output.toByteArray().decodeToString().contains("token-a"))
        assertEquals(state, serializer.readFrom(ByteArrayInputStream(output.toByteArray())))
    }

    @Test
    fun `empty file is the default state`() = runTest {
        assertEquals(SecureState(), serializer.readFrom(ByteArrayInputStream(ByteArray(0))))
    }

    @Test(expected = CorruptionException::class)
    fun `undecryptable bytes are reported as corruption`() = runTest {
        serializer.readFrom(ByteArrayInputStream("basura".encodeToByteArray()))
    }
}
