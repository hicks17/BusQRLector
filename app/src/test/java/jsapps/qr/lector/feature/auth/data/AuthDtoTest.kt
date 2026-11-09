package jsapps.qr.lector.feature.auth.data

import jsapps.qr.lector.core.network.NetworkJson
import jsapps.qr.lector.feature.auth.data.mapper.toDomain
import jsapps.qr.lector.feature.auth.data.mapper.toSession
import jsapps.qr.lector.feature.auth.data.remote.dto.LoginRequestDto
import jsapps.qr.lector.feature.auth.data.remote.dto.LoginResponseDto
import jsapps.qr.lector.feature.auth.data.remote.dto.OperatorProfileDto
import jsapps.qr.lector.testing.ApiFixtures
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class AuthDtoTest {

    @Test
    fun `login response maps token operator device record and config`() {
        val session = NetworkJson.decodeFromString(LoginResponseDto.serializer(), ApiFixtures.LOGIN_OK).toSession()

        assertEquals(ApiFixtures.LOGIN_TOKEN, session.token)
        assertEquals("30d", session.expiresIn)
        assertEquals(1L, session.operator.id)
        assertEquals("MTY-OP01", session.operator.employeeNumber)
        assertEquals("Juan Pérez López", session.operator.name)
        assertEquals(1L, session.operator.companyId)
        assertEquals(3L, session.deviceRecordId)
        with(session.config) {
            assertEquals(500, maxBatchSize)
            assertEquals(50, maxAccuracyMeters)
            assertEquals(10, movingIntervalSeconds)
            assertEquals(60, stoppedIntervalSeconds)
            assertEquals(15, sendIntervalSeconds)
            assertEquals(60, heartbeatIntervalSeconds)
        }
    }

    @Test
    fun `missing config falls back to the documented values`() {
        val json = """{"token":"t","operador":{"id":1,"numero_empleado":"A","nombre":"B","empresa_id":2},"dispositivo_id":9}"""
        val config = NetworkJson.decodeFromString(LoginResponseDto.serializer(), json).toSession().config
        assertEquals(500, config.maxBatchSize)
        assertEquals(60, config.heartbeatIntervalSeconds)
    }

    @Test
    fun `yo maps unit plates and last heartbeat in company time`() {
        val profile = NetworkJson.decodeFromString(OperatorProfileDto.serializer(), ApiFixtures.YO_OK).toDomain()

        assertEquals("Transportes del Norte", profile.companyName)
        assertEquals("MTY-101", profile.unitName)
        assertEquals("ABC-123", profile.plates)
        assertEquals("8110000001", profile.phone)
        assertEquals("3f2a7c1e-9b0d-4c55-8a51-0d6b2f6a9e10", profile.deviceId)
        assertEquals(Instant.parse("2026-11-04T15:20:11Z"), profile.lastHeartbeat!!.toInstant())
    }

    @Test
    fun `yo accepts the documented nullable fields`() {
        val profile = NetworkJson.decodeFromString(OperatorProfileDto.serializer(), ApiFixtures.YO_NULLS).toDomain()

        assertNull(profile.unitId)
        assertNull(profile.unitName)
        assertNull(profile.plates)
        assertNull(profile.phone)
        assertNull(profile.lastHeartbeat)
    }

    @Test
    fun `optional login fields are omitted instead of sent as null`() {
        val body = LoginRequestDto(employeeNumber = "MTY-OP01", password = "1234", deviceId = "device-1234")
        val json = NetworkJson.parseToJsonElement(NetworkJson.encodeToString(LoginRequestDto.serializer(), body)).jsonObject

        assertEquals(setOf("numero_empleado", "password", "device_id"), json.keys)
        assertFalse(json.containsKey("empresa_id"))
    }
}
