package com.hotelguard.sweeper.domain

data class InspectionSpot(
    val id: String,
    val title: String,
    val tip: String,
    val checked: Boolean = false
)

object RoomChecklistDefaults {
    fun initialSpots(): List<InspectionSpot> = listOf(
        InspectionSpot(
            id = "mirrors",
            title = "Bathroom & Bedroom Mirrors",
            tip = "Perform the fingernail gap test and shine the IR/Glint lens sweeper at corners."
        ),
        InspectionSpot(
            id = "smoke_detector",
            title = "Smoke & Motion Detectors",
            tip = "Check ceiling housings above the bed for unusual pinhole lenses or extra LEDs."
        ),
        InspectionSpot(
            id = "clocks_chargers",
            title = "Alarm Clocks, USB Chargers & Adapters",
            tip = "Sweep with the Magnetometer probe; hidden spy cams often share USB power."
        ),
        InspectionSpot(
            id = "tv_router",
            title = "TV Bezels, Set-Top Boxes & Routers",
            tip = "Inspect glossy black plastic faces using the Glint Contrast torch mode."
        ),
        InspectionSpot(
            id = "vents_decor",
            title = "Air Vents, Lamps & Picture Frames",
            tip = "Check direct line-of-sight spots facing the bed or shower area."
        )
    )

    fun computeSafetyScore(
        highRiskHosts: Int,
        cautionHosts: Int,
        suspiciousTrackers: Int,
        checkedSpotsCount: Int,
        totalSpotsCount: Int,
        wifiScanned: Boolean
    ): Int {
        var score = 100
        score -= (highRiskHosts * 32).coerceAtMost(64)
        score -= (cautionHosts * 7).coerceAtMost(21)
        score -= (suspiciousTrackers * 22).coerceAtMost(44)
        if (!wifiScanned) score -= 10
        val uncheckedRatio = if (totalSpotsCount > 0) {
            (totalSpotsCount - checkedSpotsCount).toFloat() / totalSpotsCount
        } else 0f
        score -= (uncheckedRatio * 18f).toInt()
        return score.coerceIn(5, 100)
    }
}
