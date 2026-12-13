package jsapps.qr.lector.testing

import jsapps.qr.lector.core.session.DataCipher
import java.security.GeneralSecurityException

/** Sustituto del Keystore (no existe en la JVM): marca + XOR, y falla como AES-GCM ante datos ajenos. */
object FakeCipher : DataCipher {
    private val MARKER = "FAKE".encodeToByteArray()

    override fun encrypt(plain: ByteArray): ByteArray = MARKER + plain.map { (it.toInt() xor 0x5A).toByte() }

    override fun decrypt(encrypted: ByteArray): ByteArray {
        if (encrypted.size < MARKER.size || !encrypted.copyOfRange(0, MARKER.size).contentEquals(MARKER)) {
            throw GeneralSecurityException("tag mismatch")
        }
        return encrypted.copyOfRange(MARKER.size, encrypted.size).map { (it.toInt() xor 0x5A).toByte() }.toByteArray()
    }
}
