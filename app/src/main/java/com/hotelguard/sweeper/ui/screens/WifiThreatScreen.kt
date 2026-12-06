package com.hotelguard.sweeper.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hotelguard.sweeper.domain.NetworkHostReport
import com.hotelguard.sweeper.domain.ThreatClassifier
import com.hotelguard.sweeper.domain.ThreatLevel
import com.hotelguard.sweeper.scanner.WifiScanProgress
import com.hotelguard.sweeper.ui.components.EditorialCard
import com.hotelguard.sweeper.ui.theme.LocalEditorialTokens

@Composable
fun WifiThreatScreen(
    progress: WifiScanProgress,
    onStartScan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalEditorialTokens.current
    val context = LocalContext.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.canvas),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 118.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "wifi_header") {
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "LAN Camera & Port Sweeper",
                                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 21.sp),
                                color = tokens.textPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = buildString {
                                    if (progress.ssid != null) append("${progress.ssid} · ")
                                    append(progress.localIp ?: "Not connected to Wi-Fi")
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textSecondary
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(tokens.pillInkBg)
                                .clickable(enabled = !progress.isScanning, onClick = onStartScan)
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Radar,
                                    contentDescription = null,
                                    tint = tokens.pillInkFg,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (progress.isScanning) "Scanning…" else "Scan Wi-Fi",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = tokens.pillInkFg
                                )
                            }
                        }
                    }

                    if (progress.isScanning && progress.totalHosts > 0) {
                        LinearProgressIndicator(
                            progress = { progress.scannedHosts.toFloat() / progress.totalHosts.toFloat() },
                            color = tokens.berryStart,
                            trackColor = tokens.subtleSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CircleShape)
                        )
                        Text(
                            text = "Probing ${progress.scannedHosts} / ${progress.totalHosts} subnet hosts for RTSP, RTMP, Dahua & camera portals…",
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.berryStart
                        )
                    }

                    if (progress.errorMessage != null) {
                        Text(
                            text = progress.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.dangerRed
                        )
                    }
                }
            }
        }

        if (progress.hosts.isEmpty() && !progress.isScanning) {
            item(key = "wifi_empty") {
                EditorialCard {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Router,
                            contentDescription = null,
                            tint = tokens.berryStart,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Inspect This Wi-Fi Network",
                            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 20.sp),
                            color = tokens.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Probes 253 local subnet addresses for RTSP (554), RTMP (1935), Dahua (37777), Telnet, and camera web UIs.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary
                        )
                    }
                }
            }
        } else {
            items(progress.hosts, key = { it.ipAddress }) { host ->
                HostReportCard(
                    host = host,
                    onInspectWeb = {
                        val port = host.openPorts.firstOrNull { it in setOf(80, 8080, 8000, 443) } ?: 80
                        val schemeStr = if (port == 443) "https" else "http"
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("$schemeStr://${host.ipAddress}:$port"))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HostReportCard(
    host: NetworkHostReport,
    onInspectWeb: () -> Unit
) {
    val tokens = LocalEditorialTokens.current
    val (accent, icon) = when (host.threatLevel) {
        ThreatLevel.HIGH_RISK_CAMERA -> tokens.dangerRed to Icons.Rounded.Videocam
        ThreatLevel.CAUTION_IOT -> tokens.amberAccent to Icons.Rounded.WarningAmber
        ThreatLevel.NORMAL -> tokens.safeGreen to Icons.Rounded.Router
    }

    EditorialCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.14f))
                ) {
                    Icon(imageVector = icon, contentDescription = null, tint = accent)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = host.hostname,
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = buildString {
                            append(host.ipAddress)
                            if (host.vendor != null) append(" · ${host.vendor}")
                            if (host.macAddress != null) append(" (${host.macAddress})")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textSecondary
                    )
                }
            }

            Text(
                text = "${host.threatLevel.label}: ${host.reason}",
                style = MaterialTheme.typography.bodyMedium,
                color = accent,
                fontWeight = FontWeight.SemiBold
            )

            if (host.openPorts.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    host.openPorts.forEach { port ->
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(tokens.subtleSurface)
                                .border(1.dp, tokens.cardBorder, CircleShape)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = ThreatClassifier.portDescription(port),
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.textPrimary
                            )
                        }
                    }
                }
            }

            if (host.openPorts.any { it in setOf(80, 8080, 8000, 443) }) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(tokens.subtleSurface)
                        .clickable(onClick = onInspectWeb)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Inspect Web Interface",
                            style = MaterialTheme.typography.labelLarge,
                            color = tokens.textPrimary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = tokens.textPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}
