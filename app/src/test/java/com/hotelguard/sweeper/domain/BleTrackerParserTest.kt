package com.hotelguard.sweeper.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BleTrackerParserTest {

    @Test
    fun `identifies Apple Find My AirTag payload bytes`() {
        val kind = BleTrackerParser.identifyTrackerKind(
            deviceName = null,
            appleManufacturerBytes = byteArrayOf(0x12.toByte(), 0x19.toByte(), 0x00),
            serviceUuid16s = emptyList()
        )
        assertEquals(TrackerKind.APPLE_FIND_MY, kind)
    }

    @Test
    fun `identifies Samsung SmartTag and Tile UUIDs`() {
        assertEquals(
            TrackerKind.SAMSUNG_SMART_TAG,
            BleTrackerParser.identifyTrackerKind(null, null, listOf(0xFD5A))
        )
        assertEquals(
            TrackerKind.TILE_TRACKER,
            BleTrackerParser.identifyTrackerKind(null, null, listOf(0xFEED))
        )
    }

    @Test
    fun `evaluates EMF alert thresholds accurately`() {
        val safe = MagnetometerAnalyzer.evaluate(48f, 45f)
        val elevated = MagnetometerAnalyzer.evaluate(95f, 45f)
        val spike = MagnetometerAnalyzer.evaluate(165f, 45f)

        assertEquals(EmfAlertLevel.SAFE, safe.alertLevel)
        assertEquals(EmfAlertLevel.ELEVATED, elevated.alertLevel)
        assertEquals(EmfAlertLevel.SPIKE_ALERT, spike.alertLevel)
        assertTrue(BleTrackerParser.estimateDistanceMeters(-59) in 0.8..1.2)
        assertFalse(BleTrackerParser.isFollowingSuspiciously(TrackerKind.UNKNOWN_BEACON, 2, 0L, 1000L, -85))
    }
}
