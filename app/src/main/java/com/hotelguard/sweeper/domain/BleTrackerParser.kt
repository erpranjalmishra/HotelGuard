package com.hotelguard.sweeper.domain

import kotlin.math.pow

enum class TrackerKind(val label: String) {
    APPLE_FIND_MY("Apple AirTag / Find My"),
    SAMSUNG_SMART_TAG("Samsung SmartTag"),
    TILE_TRACKER("Tile Tracker"),
    GOOGLE_FIND_MY("Google Find My Tag"),
    CHIPOLO("Chipolo Tag"),
    UNKNOWN_BEACON("Unknown BLE Device")
}

data class BleTrackerReading(
    val address: String,
    val name: String,
    val kind: TrackerKind,
    val rssi: Int,
    val estimatedMeters: Double,
    val sightings: Int,
    val firstSeenMillis: Long,
    val lastSeenMillis: Long,
    val isSuspiciousTracker: Boolean
)

object BleTrackerParser {

    const val APPLE_MANUFACTURER_ID = 0x004C
    const val SAMSUNG_MANUFACTURER_ID = 0x0075

    fun estimateDistanceMeters(rssi: Int, txPower: Int = -59, pathLossExponent: Double = 2.4): Double {
        if (rssi >= 0) return 0.5
        val ratio = (txPower - rssi) / (10.0 * pathLossExponent)
        return 10.0.pow(ratio).coerceIn(0.2, 60.0)
    }

    fun identifyTrackerKind(
        deviceName: String?,
        appleManufacturerBytes: ByteArray?,
        serviceUuid16s: List<Int>,
        samsungManufacturerBytes: ByteArray? = null
    ): TrackerKind {
        // Apple Find My / AirTag offline-finding advertisement (type 0x12 or 0x07)
        if (appleManufacturerBytes != null && appleManufacturerBytes.isNotEmpty()) {
            val typeByte = appleManufacturerBytes[0].toInt() and 0xFF
            if (typeByte == 0x12 || typeByte == 0x07) {
                return TrackerKind.APPLE_FIND_MY
            }
        }

        // Service UUIDs for major tracking tags
        if (0xFD5A in serviceUuid16s || 0xFD59 in serviceUuid16s) {
            return TrackerKind.SAMSUNG_SMART_TAG
        }
        if (0xFEED in serviceUuid16s || 0xFEEC in serviceUuid16s) {
            return TrackerKind.TILE_TRACKER
        }
        if (0xFE2C in serviceUuid16s || 0xFCF1 in serviceUuid16s) {
            return TrackerKind.GOOGLE_FIND_MY
        }
        if (0xFE33 in serviceUuid16s || 0xFE65 in serviceUuid16s) {
            return TrackerKind.CHIPOLO
        }

        if (samsungManufacturerBytes != null && samsungManufacturerBytes.size >= 4) {
            val header = samsungManufacturerBytes[0].toInt() and 0xFF
            if (header == 0x42) return TrackerKind.SAMSUNG_SMART_TAG
        }

        val lower = deviceName.orEmpty().lowercase()
        return when {
            "airtag" in lower || "find my" in lower -> TrackerKind.APPLE_FIND_MY
            "smarttag" in lower -> TrackerKind.SAMSUNG_SMART_TAG
            "tile" in lower -> TrackerKind.TILE_TRACKER
            "chipolo" in lower -> TrackerKind.CHIPOLO
            else -> TrackerKind.UNKNOWN_BEACON
        }
    }

    fun isFollowingSuspiciously(
        kind: TrackerKind,
        sightings: Int,
        firstSeenMillis: Long,
        lastSeenMillis: Long,
        rssi: Int
    ): Boolean {
        if (kind != TrackerKind.UNKNOWN_BEACON) {
            return sightings >= 2 || rssi >= -75
        }
        val durationMs = (lastSeenMillis - firstSeenMillis).coerceAtLeast(0L)
        return sightings >= 8 && durationMs >= 20_000L && rssi >= -68
    }
}
