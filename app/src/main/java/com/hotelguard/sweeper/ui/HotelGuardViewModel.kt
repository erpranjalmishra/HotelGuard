package com.hotelguard.sweeper.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hotelguard.sweeper.domain.BleTrackerReading
import com.hotelguard.sweeper.domain.EmfSnapshot
import com.hotelguard.sweeper.domain.InspectionSpot
import com.hotelguard.sweeper.domain.RoomChecklistDefaults
import com.hotelguard.sweeper.domain.ThreatLevel
import com.hotelguard.sweeper.scanner.BleTrackerScanner
import com.hotelguard.sweeper.scanner.MagnetometerMonitor
import com.hotelguard.sweeper.scanner.WifiNetworkScanner
import com.hotelguard.sweeper.scanner.WifiScanProgress
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HotelGuardViewModel(application: Application) : AndroidViewModel(application) {

    private val bleScanner = BleTrackerScanner(application)
    private val magMonitor = MagnetometerMonitor(application)

    private val _wifiProgress = MutableStateFlow(
        WifiScanProgress(
            localIp = null,
            ssid = null,
            scannedHosts = 0,
            totalHosts = 0,
            hosts = emptyList(),
            isScanning = false
        )
    )
    val wifiProgress: StateFlow<WifiScanProgress> = _wifiProgress.asStateFlow()

    val bleReadings: StateFlow<List<BleTrackerReading>> = bleScanner.readings
    val isBleScanning: StateFlow<Boolean> = bleScanner.isScanning
    val bleError: StateFlow<String?> = bleScanner.statusError

    val hasMagnetometer: StateFlow<Boolean> = magMonitor.hasSensor
    val emfSnapshot: StateFlow<EmfSnapshot> = magMonitor.snapshot
    val emfHistory: StateFlow<List<Float>> = magMonitor.history

    private val _spots = MutableStateFlow(RoomChecklistDefaults.initialSpots())
    val spots: StateFlow<List<InspectionSpot>> = _spots.asStateFlow()

    private var hasScannedWifiOnce = false
    private var wifiJob: Job? = null

    val safetyScore: StateFlow<Int> = combine(
        wifiProgress,
        bleReadings,
        spots
    ) { wifi, ble, checklist ->
        RoomChecklistDefaults.computeSafetyScore(
            highRiskHosts = wifi.hosts.count { it.threatLevel == ThreatLevel.HIGH_RISK_CAMERA },
            cautionHosts = wifi.hosts.count { it.threatLevel == ThreatLevel.CAUTION_IOT },
            suspiciousTrackers = ble.count { it.isSuspiciousTracker },
            checkedSpotsCount = checklist.count { it.checked },
            totalSpotsCount = checklist.size,
            wifiScanned = hasScannedWifiOnce
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 72)

    fun startFullSweep() {
        startWifiScan()
        startBleScan()
    }

    fun startWifiScan() {
        wifiJob?.cancel()
        hasScannedWifiOnce = true
        wifiJob = viewModelScope.launch {
            WifiNetworkScanner.scanLocalSubnet(getApplication()).collect { progress ->
                _wifiProgress.value = progress
            }
        }
    }

    fun startBleScan() = bleScanner.startScan()
    fun stopBleScan() = bleScanner.stopScan()
    fun clearBleReadings() = bleScanner.clearReadings()
    fun hasBlePermission(): Boolean = bleScanner.hasBleScanPermission()

    fun startMagnetometer() = magMonitor.start()
    fun stopMagnetometer() = magMonitor.stop()
    fun calibrateMagnetometer() = magMonitor.calibrateBaseline()

    fun toggleSpotChecked(spotId: String) {
        _spots.value = _spots.value.map { spot ->
            if (spot.id == spotId) spot.copy(checked = !spot.checked) else spot
        }
    }

    fun resetChecklist() {
        _spots.value = RoomChecklistDefaults.initialSpots()
    }

    override fun onCleared() {
        bleScanner.stopScan()
        magMonitor.stop()
        super.onCleared()
    }
}
