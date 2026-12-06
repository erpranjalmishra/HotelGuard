package com.hotelguard.sweeper.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hotelguard.sweeper.domain.BleTrackerReading
import com.hotelguard.sweeper.domain.EmfAlertLevel
import com.hotelguard.sweeper.domain.EmfSnapshot
import com.hotelguard.sweeper.domain.TrackerKind
import com.hotelguard.sweeper.ui.components.EditorialCard
import com.hotelguard.sweeper.ui.theme.LocalEditorialTokens
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun BleEmfScreen(
    bleReadings: List<BleTrackerReading>,
    isBleScanning: Boolean,
    bleError: String?,
    hasBlePermission: Boolean,
    hasMagnetometer: Boolean,
    emfSnapshot: EmfSnapshot,
    emfHistory: List<Float>,
    onRequestBlePermission: () -> Unit,
    onStartBle: () -> Unit,
    onStopBle: () -> Unit,
    onClearBle: () -> Unit,
    onStartMag: () -> Unit,
    onStopMag: () -> Unit,
    onCalibrateMag: () -> Unit,
    modifier: Modifier = Modifier
) {
    DisposableEffect(Unit) {
        onStartMag()
        onDispose { onStopMag() }
    }

    val tokens = LocalEditorialTokens.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.canvas),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 118.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Live Magnetometer µT Probe Card
        item(key = "emf_probe") {
            val alertColor = when (emfSnapshot.alertLevel) {
                EmfAlertLevel.SAFE -> tokens.safeGreen
                EmfAlertLevel.ELEVATED -> tokens.amberAccent
                EmfAlertLevel.SPIKE_ALERT -> tokens.dangerRed
            }
            EditorialCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Sensors, contentDescription = null, tint = alertColor)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Magnetometer µT Probe",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 20.sp),
                                    color = tokens.textPrimary
                                )
                                Text(
                                    text = if (hasMagnetometer) {
                                        "${emfSnapshot.alertLevel.label} · Base ${String.format(Locale.US, "%.1f", emfSnapshot.baselineMicroTesla)} µT"
                                    } else {
                                        "No magnetometer sensor on device"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textSecondary
                                )
                            }
                        }

                        if (hasMagnetometer) {
                            Text(
                                text = "${String.format(Locale.US, "%.1f", emfSnapshot.currentMicroTesla)} µT",
                                style = MaterialTheme.typography.titleLarge,
                                color = alertColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (hasMagnetometer) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(68.dp)
                        ) {
                            if (emfHistory.size >= 2) {
                                val maxVal = (emfHistory.maxOrNull() ?: 120f).coerceAtLeast(120f)
                                val stepX = size.width / (emfHistory.size - 1).coerceAtLeast(1)
                                val path = Path()
                                emfHistory.forEachIndexed { idx, value ->
                                    val x = idx * stepX
                                    val y = size.height - ((value / maxVal).coerceIn(0f, 1f) * size.height)
                                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                }
                                drawPath(
                                    path = path,
                                    color = alertColor,
                                    style = Stroke(width = 3.dp.toPx())
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Sweep clocks, mirrors & vents slowly",
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.textSecondary
                            )
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(tokens.subtleSurface)
                                    .clickable(onClick = onCalibrateMag)
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = tokens.textPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Calibrate", style = MaterialTheme.typography.labelLarge, color = tokens.textPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. BLE Tracker Radar (AirTag / SmartTag / Tile)
        item(key = "ble_radar_card") {
            EditorialCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "BLE Tracker Radar",
                        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 20.sp),
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "Detects Apple AirTags, Samsung SmartTags, Tile & unknown beacons",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textSecondary
                    )

                    BleRadarCanvas(
                        readings = bleReadings,
                        isScanning = isBleScanning,
                        primaryColor = tokens.berryStart,
                        dangerColor = tokens.dangerRed
                    )

                    if (bleError != null) {
                        Text(
                            text = bleError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.dangerRed
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val ctaLabel = when {
                            !hasBlePermission -> "Allow Bluetooth Scan"
                            isBleScanning -> "Stop Radar"
                            else -> "Start BLE Radar"
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(tokens.pillInkBg)
                                .clickable {
                                    when {
                                        !hasBlePermission -> onRequestBlePermission()
                                        isBleScanning -> onStopBle()
                                        else -> onStartBle()
                                    }
                                }
                                .padding(vertical = 12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.BluetoothSearching,
                                    contentDescription = null,
                                    tint = tokens.pillInkFg,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = ctaLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = tokens.pillInkFg
                                )
                            }
                        }

                        if (bleReadings.isNotEmpty()) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(tokens.subtleSurface)
                                    .border(1.dp, tokens.cardBorder, CircleShape)
                                    .clickable(onClick = onClearBle)
                                    .padding(horizontal = 18.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = "Clear",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = tokens.textPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        items(bleReadings, key = { it.address }) { reading ->
            EditorialCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    if (reading.isSuspiciousTracker) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = tokens.dangerRed
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = reading.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.textPrimary
                        )
                        Text(
                            text = "${reading.kind.label} · ${reading.address} · ${reading.sightings}×",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "~${String.format(Locale.US, "%.1f", reading.estimatedMeters)}m",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (reading.isSuspiciousTracker) tokens.dangerRed else tokens.berryStart,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${reading.rssi} dBm",
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BleRadarCanvas(
    readings: List<BleTrackerReading>,
    isScanning: Boolean,
    primaryColor: Color,
    dangerColor: Color
) {
    val transition = rememberInfiniteTransition(label = "ble_radar")
    val sweepAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(166.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = minOf(size.width, size.height) * 0.44f
            listOf(0.33f, 0.66f, 1.0f).forEach { factor ->
                drawCircle(
                    color = primaryColor.copy(alpha = 0.25f),
                    radius = maxR * factor,
                    center = center,
                    style = Stroke(width = 1.4.dp.toPx())
                )
            }
            if (isScanning) {
                val rad = Math.toRadians(sweepAngle.toDouble())
                val end = Offset(
                    x = center.x + (maxR * cos(rad)).toFloat(),
                    y = center.y + (maxR * sin(rad)).toFloat()
                )
                drawLine(
                    color = primaryColor.copy(alpha = 0.8f),
                    start = center,
                    end = end,
                    strokeWidth = 2.5.dp.toPx()
                )
            }
            readings.take(24).forEachIndexed { idx, item ->
                val normDist = (item.estimatedMeters / 25.0).toFloat().coerceIn(0.15f, 0.95f)
                val angle = Math.toRadians(((item.address.hashCode() and 0xFF) * 1.41 + idx * 17) % 360.0)
                val pt = Offset(
                    x = center.x + (maxR * normDist * cos(angle)).toFloat(),
                    y = center.y + (maxR * normDist * sin(angle)).toFloat()
                )
                val dotColor = if (item.isSuspiciousTracker || item.kind != TrackerKind.UNKNOWN_BEACON) {
                    dangerColor
                } else {
                    primaryColor
                }
                drawCircle(color = dotColor, radius = 5.dp.toPx(), center = pt)
            }
        }
    }
}
