package com.hotelguard.sweeper.scanner

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.hotelguard.sweeper.domain.EmfAlertLevel
import com.hotelguard.sweeper.domain.EmfSnapshot
import com.hotelguard.sweeper.domain.MagnetometerAnalyzer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MagnetometerMonitor(private val context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(SensorManager::class.java)
    private val magnetometer: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    private var baselineUt = 45f
    private var lastVibrateAtMillis = 0L

    private val _hasSensor = MutableStateFlow(magnetometer != null)
    val hasSensor: StateFlow<Boolean> = _hasSensor.asStateFlow()

    private val _snapshot = MutableStateFlow(MagnetometerAnalyzer.evaluate(45f, 45f))
    val snapshot: StateFlow<EmfSnapshot> = _snapshot.asStateFlow()

    private val _history = MutableStateFlow<List<Float>>(emptyList())
    val history: StateFlow<List<Float>> = _history.asStateFlow()

    fun start() {
        val sensor = magnetometer ?: return
        sensorManager?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)
    }

    fun stop() {
        sensorManager?.unregisterListener(this)
    }

    fun calibrateBaseline() {
        baselineUt = _snapshot.value.currentMicroTesla.coerceIn(18f, 95f)
        _snapshot.value = MagnetometerAnalyzer.evaluate(_snapshot.value.currentMicroTesla, baselineUt)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        val values = event?.values ?: return
        if (values.size < 3) return
        val mag = MagnetometerAnalyzer.magnitude(values[0], values[1], values[2])
        val evaluated = MagnetometerAnalyzer.evaluate(mag, baselineUt)
        _snapshot.value = evaluated

        val updatedHistory = (_history.value + mag).takeLast(56)
        _history.value = updatedHistory

        if (evaluated.alertLevel == EmfAlertLevel.SPIKE_ALERT) {
            val now = System.currentTimeMillis()
            if (now - lastVibrateAtMillis > 900L) {
                lastVibrateAtMillis = now
                pulseHaptic()
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    @Suppress("DEPRECATION")
    private fun pulseHaptic() {
        runCatching {
            val effect = VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator?.vibrate(effect)
            } else {
                context.getSystemService(Vibrator::class.java)?.vibrate(effect)
            }
        }
    }
}
