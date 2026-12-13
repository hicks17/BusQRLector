package jsapps.qr.lector.core.session

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import java.security.GeneralSecurityException

@RunWith(AndroidJUnit4::class)
class KeystoreCipherTest {

    private val cipher = KeystoreCipher(keyAlias = "keystore_cipher_test")

    @Test
    fun roundTrip() {
        val plain = """{"token":"eyJhbGciOi..."}""".encodeToByteArray()
        assertArrayEquals(plain, cipher.decrypt(cipher.encrypt(plain)))
    }

    @Test
    fun everyEncryptionUsesAFreshIv() {
        val plain = "mismo texto".encodeToByteArray()
        assertFalse(cipher.encrypt(plain).contentEquals(cipher.encrypt(plain)))
    }

    @Test(expected = GeneralSecurityException::class)
    fun tamperedDataIsRejected() {
        val encrypted = cipher.encrypt("dato".encodeToByteArray())
        encrypted[encrypted.lastIndex] = (encrypted.last().toInt() xor 0x01).toByte()
        cipher.decrypt(encrypted)
    }
}
