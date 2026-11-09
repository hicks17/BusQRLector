package jsapps.qr.lector.core.network

import jsapps.qr.lector.core.common.ApiErrorCode
import jsapps.qr.lector.core.common.DataError
import jsapps.qr.lector.core.common.isRetryable
import jsapps.qr.lector.core.common.isSessionInvalid
import jsapps.qr.lector.testing.ApiFixtures
import kotlinx.serialization.SerializationException
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class ErrorMapperTest {

    @Test
    fun `login errors keep the server message and map the codigo`() {
        val cases = listOf(
            Triple(401, ApiFixtures.CREDENCIALES_INVALIDAS, ApiErrorCode.INVALID_CREDENTIALS),
            Triple(403, ApiFixtures.ACCESO_DESACTIVADO, ApiErrorCode.ACCESS_DISABLED),
            Triple(403, ApiFixtures.EMPRESA_SUSPENDIDA, ApiErrorCode.COMPANY_SUSPENDED),
            Triple(409, ApiFixtures.EMPRESA_REQUERIDA, ApiErrorCode.COMPANY_REQUIRED),
            Triple(400, ApiFixtures.DATOS_INVALIDOS, ApiErrorCode.INVALID_DATA),
        )
        cases.forEach { (status, body, expected) ->
            val error = parseServerError(status, body)
            assertEquals(expected, error.code)
            assertEquals(status, error.httpStatus)
            assertEquals(expected.wireValue, error.rawCode)
            assertTrue("message vacío para $expected", !error.message.isNullOrBlank())
        }
    }

    @Test
    fun `validation message is the literal campo-motivo text`() {
        val error = parseServerError(400, ApiFixtures.DATOS_INVALIDOS)
        assertEquals("device_id: String must contain at least 4 character(s)", error.message)
    }

    @Test
    fun `undocumented codigo maps to UNKNOWN but keeps raw code and message`() {
        val error = parseServerError(402, ApiFixtures.SUSCRIPCION_SUSPENDIDA)
        assertEquals(ApiErrorCode.UNKNOWN, error.code)
        assertEquals("SUSCRIPCION_SUSPENDIDA", error.rawCode)
        assertEquals("La cuenta de tu empresa está suspendida. Contacta a tu supervisor.", error.message)
    }

    @Test
    fun `non json body from a proxy is a retryable server error without message`() {
        val error = parseServerError(502, "<html>Bad gateway</html>")
        assertEquals(ApiErrorCode.UNKNOWN, error.code)
        assertNull(error.message)
        assertTrue(error.isRetryable)
    }

    @Test
    fun `only SIN_TOKEN TOKEN_INVALIDO and SESION_CERRADA invalidate the session`() {
        assertTrue(parseServerError(401, ApiFixtures.SESION_CERRADA).isSessionInvalid)
        assertTrue(parseServerError(401, """{"message":"x","codigo":"TOKEN_INVALIDO"}""").isSessionInvalid)
        assertTrue(parseServerError(401, """{"message":"x","codigo":"SIN_TOKEN"}""").isSessionInvalid)
        assertFalse(parseServerError(401, ApiFixtures.CREDENCIALES_INVALIDAS).isSessionInvalid)
        assertFalse(parseServerError(403, ApiFixtures.ACCESO_DESACTIVADO).isSessionInvalid)
    }

    @Test
    fun `4xx is not retryable and 5xx is`() {
        assertFalse(parseServerError(409, ApiFixtures.EMPRESA_REQUERIDA).isRetryable)
        assertTrue(parseServerError(500, """{"message":"x","codigo":"ERROR_INTERNO"}""").isRetryable)
    }

    @Test
    fun `http exception is parsed from its error body`() {
        val response = Response.error<Unit>(401, ApiFixtures.SESION_CERRADA.toResponseBody())
        val error = HttpException(response).toDataError() as DataError.Server
        assertEquals(ApiErrorCode.SESSION_CLOSED, error.code)
        assertEquals("La sesión fue cerrada o el acceso a la app está desactivado", error.message)
    }

    @Test
    fun `io failures map to network errors that can be retried`() {
        assertEquals(DataError.Timeout, SocketTimeoutException().toDataError())
        assertEquals(DataError.NoConnection, UnknownHostException().toDataError())
        assertEquals(DataError.NoConnection, IOException("reset").toDataError())
        assertTrue(DataError.Timeout.isRetryable)
        assertTrue(DataError.NoConnection.isRetryable)
    }

    @Test
    fun `malformed success payload is an invalid response, never a crash`() {
        assertEquals(DataError.InvalidResponse, SerializationException("bad").toDataError())
        assertEquals(DataError.Unexpected, IllegalStateException("boom").toDataError())
    }

    @Test
    fun `every documented code round trips through fromWire`() {
        ApiErrorCode.entries.filter { it.wireValue != null }.forEach {
            assertEquals(it, ApiErrorCode.fromWire(it.wireValue))
        }
        assertEquals(ApiErrorCode.UNKNOWN, ApiErrorCode.fromWire(null))
    }
}
