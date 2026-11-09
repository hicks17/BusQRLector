package jsapps.qr.lector.feature.location.domain

import jsapps.qr.lector.core.session.TrackingConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class AdaptiveFrequencyPolicyTest {

    private val config = TrackingConfig(
        maxBatchSize = 500, maxAccuracyMeters = 50, movingIntervalSeconds = 10,
        stoppedIntervalSeconds = 60, sendIntervalSeconds = 15, heartbeatIntervalSeconds = 60,
    )
    private val t0 = 1_000_000L

    private fun point(seconds: Long, speedKmh: Double?, lat: Double = 25.7466, lng: Double = -100.3611) = LocationPoint(
        lat = lat, lng = lng, speedKmh = speedKmh, bearing = null, accuracyMeters = 5.0, battery = null,
        recordedAt = Instant.ofEpochMilli(t0 + seconds * 1000),
    )

    @Test
    fun `starts moving with high accuracy every movement interval and 10 m`() {
        val policy = AdaptiveFrequencyPolicy(config, t0)
        assertEquals(LocationRequestSpec(TrackingMode.MOVING, highAccuracy = true, intervalMillis = 10_000, minDistanceMeters = 10f), policy.request)
    }

    @Test
    fun `slow for more than 2 minutes switches to balanced every stopped interval`() {
        val policy = AdaptiveFrequencyPolicy(config, t0)
        policy.onPoint(point(0, speedKmh = 1.0))
        assertFalse(policy.onPoint(point(110, speedKmh = 2.0)))
        assertEquals(TrackingMode.MOVING, policy.mode)

        assertTrue(policy.onPoint(point(125, speedKmh = 0.5)))

        assertEquals(LocationRequestSpec(TrackingMode.STOPPED, highAccuracy = false, intervalMillis = 60_000, minDistanceMeters = 0f), policy.request)
    }

    @Test
    fun `the clock also stops it when the provider sends nothing because of the 10 m filter`() {
        val policy = AdaptiveFrequencyPolicy(config, t0)
        assertFalse(policy.onTick(t0 + 119_000))
        assertTrue(policy.onTick(t0 + 121_000))
        assertEquals(TrackingMode.STOPPED, policy.mode)
    }

    @Test
    fun `a point above 3 km per hour goes back to moving`() {
        val policy = AdaptiveFrequencyPolicy(config, t0)
        policy.onTick(t0 + 200_000)
        assertEquals(TrackingMode.STOPPED, policy.mode)

        assertTrue(policy.onPoint(point(210, speedKmh = 3.0)))

        assertEquals(TrackingMode.MOVING, policy.mode)
    }

    @Test
    fun `moving more than 50 m goes back to moving even without speed`() {
        val policy = AdaptiveFrequencyPolicy(config, t0)
        policy.onPoint(point(0, speedKmh = null))
        policy.onTick(t0 + 200_000)
        assertFalse("30 m no cuenta", policy.onPoint(point(210, speedKmh = null, lat = 25.74687)))
        assertEquals(TrackingMode.STOPPED, policy.mode)

        assertTrue(policy.onPoint(point(220, speedKmh = null, lat = 25.7472)))

        assertEquals(TrackingMode.MOVING, policy.mode)
    }

    @Test
    fun `intervals come from the server config`() {
        val custom = config.copy(movingIntervalSeconds = 5, stoppedIntervalSeconds = 120)
        val policy = AdaptiveFrequencyPolicy(custom, t0)
        assertEquals(5_000, policy.requestFor(TrackingMode.MOVING).intervalMillis)
        assertEquals(120_000, policy.requestFor(TrackingMode.STOPPED).intervalMillis)
    }
}
