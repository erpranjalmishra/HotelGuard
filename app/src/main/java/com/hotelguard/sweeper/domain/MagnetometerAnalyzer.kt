package com.hotelguard.sweeper.domain

import kotlin.math.abs
import kotlin.math.sqrt

enum class EmfAlertLevel(val label: String) {
    SAFE("Ambient Normal"),
    ELEVATED("Elevated Field"),
    SPIKE_ALERT("Strong Magnet / Coil!")
}

data class EmfSnapshot(
    val currentMicroTesla: Float,
    val baselineMicroTesla: Float,
    val deltaMicroTesla: Float,
    val alertLevel: EmfAlertLevel
)

object MagnetometerAnalyzer {

    fun magnitude(x: Float, y: Float, z: Float): Float {
        return sqrt((x * x + y * y + z * z).toDouble()).toFloat()
    }

    fun evaluate(currentUt: Float, baselineUt: Float): EmfSnapshot {
        val safeBaseline = baselineUt.coerceAtLeast(15f)
        val delta = abs(currentUt - safeBaseline)
        val level = when {
            delta >= 95f || currentUt >= 165f -> EmfAlertLevel.SPIKE_ALERT
            delta >= 42f || currentUt >= 110f -> EmfAlertLevel.ELEVATED
            else -> EmfAlertLevel.SAFE
        }
        return EmfSnapshot(
            currentMicroTesla = currentUt,
            baselineMicroTesla = safeBaseline,
            deltaMicroTesla = delta,
            alertLevel = level
        )
    }
}
