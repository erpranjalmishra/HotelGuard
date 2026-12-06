package com.hotelguard.sweeper.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.BluetoothSearching
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WifiFind
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hotelguard.sweeper.domain.BleTrackerReading
import com.hotelguard.sweeper.domain.InspectionSpot
import com.hotelguard.sweeper.domain.ThreatLevel
import com.hotelguard.sweeper.scanner.WifiScanProgress
import com.hotelguard.sweeper.ui.components.EditorialCard
import com.hotelguard.sweeper.ui.components.EditorialFeatureBanner
import com.hotelguard.sweeper.ui.theme.LocalEditorialTokens

@Composable
fun SweepOverviewScreen(
    safetyScore: Int,
    wifiProgress: WifiScanProgress,
    bleReadings: List<BleTrackerReading>,
    spots: List<InspectionSpot>,
    onStartFullSweep: () -> Unit,
    onToggleSpot: (String) -> Unit,
    onResetChecklist: () -> Unit,
    onNavigateWifi: () -> Unit,
    onNavigateBle: () -> Unit,
    onNavigateIr: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tokens = LocalEditorialTokens.current
    val highRiskWifi = wifiProgress.hosts.count { it.threatLevel == ThreatLevel.HIGH_RISK_CAMERA }
    val suspiciousBle = bleReadings.count { it.isSuspiciousTracker }

    val scoreColor = when {
        safetyScore >= 80 -> tokens.safeGreen
        safetyScore >= 55 -> tokens.amberAccent
        else -> tokens.dangerRed
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.canvas),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 118.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Dark Obsidian Pass-style Feature Banner (Screenshot 3)
        item(key = "sweep_pass_banner") {
            EditorialFeatureBanner(
                title = "Room Safety Score: $safetyScore / 100",
                subtitle = when {
                    highRiskWifi > 0 || suspiciousBle > 0 ->
                        "$highRiskWifi high-risk camera port(s) · $suspiciousBle tracker alert(s)"
                    wifiProgress.isScanning ->
                        "Sweeping Wi-Fi subnet (${wifiProgress.scannedHosts}/${wifiProgress.totalHosts})…"
                    else ->
                        "Tap to run Wi-Fi + BLE privacy sweep"
                },
                icon = Icons.Rounded.Shield,
                onClick = onStartFullSweep
            )
        }

        // Rose-Blush Editorial Summary Card (Screenshot 6 style)
        item(key = "blush_sweep_card") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(tokens.blushBrush)
                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(24.dp))
                    .padding(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Active Room Audit",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (wifiProgress.ssid != null) {
                                "Wi-Fi: ${wifiProgress.ssid}"
                            } else {
                                "Local Hardware Sensors"
                            },
                            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp),
                            color = tokens.textPrimary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(tokens.cardSurface)
                                .border(1.dp, tokens.cardBorder, CircleShape)
                                .clickable(onClick = onStartFullSweep)
                                .padding(horizontal = 18.dp, vertical = 9.dp)
                        ) {
                            Text(
                                text = if (wifiProgress.isScanning) "SWEEPING…" else "RUN FULL SWEEP",
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(84.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawArc(
                                color = tokens.textSecondary.copy(alpha = 0.18f),
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = scoreColor,
                                startAngle = -90f,
                                sweepAngle = 360f * (safetyScore / 100f),
                                useCenter = false,
                                style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Text(
                            text = "$safetyScore%",
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Horizontal Colorful Editorial Module Cards (Screenshot 6 Exhibitions / Experiences style)
        item(key = "explore_modules") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Detection Tools",
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.textPrimary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    EditorialModuleTile(
                        title = "Wi-Fi Cam Scan",
                        description = "${wifiProgress.hosts.size} host(s) found · RTSP & port probe",
                        accentBg = tokens.amberAccent,
                        icon = Icons.Rounded.WifiFind,
                        onClick = onNavigateWifi
                    )
                    EditorialModuleTile(
                        title = "BLE & EMF",
                        description = "$suspiciousBle tracker(s) · AirTag & µT probe",
                        accentBg = tokens.plumAccent,
                        icon = Icons.AutoMirrored.Rounded.BluetoothSearching,
                        onClick = onNavigateBle
                    )
                    EditorialModuleTile(
                        title = "IR & Glint Cam",
                        description = "Spot night-vision LEDs & lens reflections",
                        accentBg = Color(0xFFB5004E),
                        icon = Icons.Rounded.CameraAlt,
                        onClick = onNavigateIr
                    )
                }
            }
        }

        // Grouped White / Obsidian Checklist Card (Screenshot 2 & 3 style)
        item(key = "physical_checklist") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Physical Room Checklist",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textSecondary,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                    IconButton(onClick = onResetChecklist, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Reset checklist",
                            tint = tokens.textSecondary
                        )
                    }
                }

                EditorialCard {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        spots.forEachIndexed { idx, spot ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleSpot(spot.id) }
                                    .padding(horizontal = 18.dp, vertical = 14.dp)
                            ) {
                                Icon(
                                    imageVector = if (spot.checked) {
                                        Icons.Rounded.CheckCircle
                                    } else {
                                        Icons.Rounded.RadioButtonUnchecked
                                    },
                                    contentDescription = null,
                                    tint = if (spot.checked) tokens.berryStart else tokens.textSecondary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = spot.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = tokens.textPrimary,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = spot.tip,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = tokens.textSecondary
                                    )
                                }
                            }
                            if (idx < spots.lastIndex) {
                                HorizontalDivider(
                                    color = tokens.divider,
                                    thickness = 0.8.dp,
                                    modifier = Modifier.padding(horizontal = 18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Creator, Portfolio & GitHub Card
        item(key = "creator_card") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(tokens.blushBrush)
                    .border(1.dp, tokens.cardBorder, RoundedCornerShape(24.dp))
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(tokens.berryBrush)
                        ) {
                            Text(
                                text = "PM",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "CRAFTED BY",
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.berryStart
                            )
                            Text(
                                text = "Pranjal Mishra",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 21.sp
                                ),
                                color = tokens.textPrimary
                            )
                            Text(
                                text = "pranjalmishra.dev · github.com/erpranjalmishra",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textSecondary
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(
                                            Intent.ACTION_VIEW,
                                            Uri.parse("https://pranjalmishra.dev")
                                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tokens.pillInkBg,
                                contentColor = tokens.pillInkFg
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Portfolio")
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                        }

                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(
                                            Intent.ACTION_VIEW,
                                            Uri.parse("https://github.com/erpranjalmishra")
                                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("GitHub", color = tokens.textPrimary)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = tokens.textPrimary, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorialModuleTile(
    title: String,
    description: String,
    accentBg: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .width(188.dp)
            .height(142.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(accentBg)
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.22f))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 20.sp),
                color = Color.White
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.88f)
            )
        }
    }
}
