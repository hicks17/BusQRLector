package jsapps.qr.lector.core.session

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.io.OutputStream
import java.security.GeneralSecurityException

class EncryptedSecureStateSerializer(
    private val cipher: DataCipher,
    private val json: Json = Json { ignoreUnknownKeys = true },
) : Serializer<SecureState> {

    override val defaultValue: SecureState = SecureState()

    override suspend fun readFrom(input: InputStream): SecureState {
        val bytes = input.readBytes()
        if (bytes.isEmpty()) return defaultValue
        // Llave del Keystore perdida (restauración, cambio de bloqueo) o archivo dañado: CorruptionException
        // hace que el ReplaceFileCorruptionHandler reinicie el almacén en vez de romper la app.
        return try {
            json.decodeFromString(SecureState.serializer(), cipher.decrypt(bytes).decodeToString())
        } catch (e: GeneralSecurityException) {
            throw CorruptionException("No se pudo descifrar el almacén seguro", e)
        } catch (e: SerializationException) {
            throw CorruptionException("Almacén seguro con formato inválido", e)
        } catch (e: IllegalArgumentException) {
            throw CorruptionException("Almacén seguro con formato inválido", e)
        }
    }

    override suspend fun writeTo(t: SecureState, output: OutputStream) {
        output.write(cipher.encrypt(json.encodeToString(SecureState.serializer(), t).encodeToByteArray()))
    }
}
