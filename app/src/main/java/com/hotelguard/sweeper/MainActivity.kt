package com.hotelguard.sweeper

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WifiFind
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hotelguard.sweeper.ui.HotelGuardViewModel
import com.hotelguard.sweeper.ui.components.EditorialFloatingNavBar
import com.hotelguard.sweeper.ui.components.EditorialNavItem
import com.hotelguard.sweeper.ui.components.EditorialTopHeader
import com.hotelguard.sweeper.ui.screens.BleEmfScreen
import com.hotelguard.sweeper.ui.screens.IrCameraScreen
import com.hotelguard.sweeper.ui.screens.SweepOverviewScreen
import com.hotelguard.sweeper.ui.screens.WifiThreatScreen
import com.hotelguard.sweeper.ui.theme.HotelGuardTheme
import com.hotelguard.sweeper.ui.theme.LocalEditorialTokens

private enum class GuardTab(val id: String, val label: String) {
    SWEEP("sweep", "Sweep"),
    WIFI("wifi", "Wi-Fi"),
    BLE_EMF("ble", "BLE & EMF"),
    IR("ir", "IR Lens")
}

class MainActivity : ComponentActivity() {

    private val viewModel: HotelGuardViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val systemDark = isSystemInDarkTheme()
            var isDark by remember { mutableStateOf(systemDark) }
            HotelGuardTheme(darkTheme = isDark) {
                HotelGuardShell(
                    viewModel = viewModel,
                    isDark = isDark,
                    onToggleTheme = { isDark = !isDark }
                )
            }
        }
    }
}

@Composable
private fun HotelGuardShell(
    viewModel: HotelGuardViewModel,
    isDark: Boolean,
    onToggleTheme: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalEditorialTokens.current
    var selectedTab by remember { mutableStateOf(GuardTab.SWEEP) }

    val safetyScore by viewModel.safetyScore.collectAsStateWithLifecycle()
    val wifiProgress by viewModel.wifiProgress.collectAsStateWithLifecycle()
    val bleReadings by viewModel.bleReadings.collectAsStateWithLifecycle()
    val isBleScanning by viewModel.isBleScanning.collectAsStateWithLifecycle()
    val bleError by viewModel.bleError.collectAsStateWithLifecycle()
    val hasMagnetometer by viewModel.hasMagnetometer.collectAsStateWithLifecycle()
    val emfSnapshot by viewModel.emfSnapshot.collectAsStateWithLifecycle()
    val emfHistory by viewModel.emfHistory.collectAsStateWithLifecycle()
    val spots by viewModel.spots.collectAsStateWithLifecycle()

    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasBlePerm by remember { mutableStateOf(viewModel.hasBlePermission()) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPerm = granted
    }

    val blePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasBlePerm = viewModel.hasBlePermission()
        if (hasBlePerm) viewModel.startBleScan()
    }

    fun requestBlePerms() {
        val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        blePermissionLauncher.launch(perms)
    }

    val navItems = remember {
        listOf(
            EditorialNavItem(GuardTab.SWEEP.id, GuardTab.SWEEP.label, Icons.Rounded.Shield),
            EditorialNavItem(GuardTab.WIFI.id, GuardTab.WIFI.label, Icons.Rounded.WifiFind),
            EditorialNavItem(GuardTab.BLE_EMF.id, GuardTab.BLE_EMF.label, Icons.Rounded.BluetoothSearching),
            EditorialNavItem(GuardTab.IR.id, GuardTab.IR.label, Icons.Rounded.CameraAlt)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.canvas)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            EditorialTopHeader(
                title = when (selectedTab) {
                    GuardTab.SWEEP -> "HotelGuard"
                    GuardTab.WIFI -> "Wi-Fi Sweep"
                    GuardTab.BLE_EMF -> "BLE & EMF"
                    GuardTab.IR -> "IR & Glint"
                },
                badgeLabel = "HotelGuard",
                badgeIcon = Icons.Rounded.Shield,
                isDark = isDark,
                onToggleTheme = onToggleTheme,
                actionIcon = Icons.Rounded.Radar,
                onActionClick = {
                    if (!viewModel.hasBlePermission()) {
                        requestBlePerms()
                        viewModel.startWifiScan()
                    } else {
                        viewModel.startFullSweep()
                    }
                }
            )

            Box(modifier = Modifier.weight(1f)) {
                when (selectedTab) {
                    GuardTab.SWEEP -> SweepOverviewScreen(
                        safetyScore = safetyScore,
                        wifiProgress = wifiProgress,
                        bleReadings = bleReadings,
                        spots = spots,
                        onStartFullSweep = {
                            if (!viewModel.hasBlePermission()) {
                                requestBlePerms()
                                viewModel.startWifiScan()
                            } else {
                                viewModel.startFullSweep()
                            }
                        },
                        onToggleSpot = viewModel::toggleSpotChecked,
                        onResetChecklist = viewModel::resetChecklist,
                        onNavigateWifi = { selectedTab = GuardTab.WIFI },
                        onNavigateBle = { selectedTab = GuardTab.BLE_EMF },
                        onNavigateIr = { selectedTab = GuardTab.IR }
                    )

                    GuardTab.WIFI -> WifiThreatScreen(
                        progress = wifiProgress,
                        onStartScan = viewModel::startWifiScan
                    )

                    GuardTab.BLE_EMF -> BleEmfScreen(
                        bleReadings = bleReadings,
                        isBleScanning = isBleScanning,
                        bleError = bleError,
                        hasBlePermission = hasBlePerm,
                        hasMagnetometer = hasMagnetometer,
                        emfSnapshot = emfSnapshot,
                        emfHistory = emfHistory,
                        onRequestBlePermission = ::requestBlePerms,
                        onStartBle = viewModel::startBleScan,
                        onStopBle = viewModel::stopBleScan,
                        onClearBle = viewModel::clearBleReadings,
                        onStartMag = viewModel::startMagnetometer,
                        onStopMag = viewModel::stopMagnetometer,
                        onCalibrateMag = viewModel::calibrateMagnetometer
                    )

                    GuardTab.IR -> IrCameraScreen(
                        hasCameraPermission = hasCameraPerm,
                        onRequestCameraPermission = {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    )
                }
            }
        }

        EditorialFloatingNavBar(
            items = navItems,
            selectedId = selectedTab.id,
            onSelect = { id -> selectedTab = GuardTab.entries.first { it.id == id } },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 14.dp)
        )
    }
}
