package com.hotelguard.sweeper.scanner

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.hotelguard.sweeper.domain.BleTrackerParser
import com.hotelguard.sweeper.domain.BleTrackerReading
import com.hotelguard.sweeper.domain.TrackerKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

class BleTrackerScanner(private val context: Context) {

    private val _readings = MutableStateFlow<List<BleTrackerReading>>(emptyList())
    val readings: StateFlow<List<BleTrackerReading>> = _readings.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _statusError = MutableStateFlow<String?>(null)
    val statusError: StateFlow<String?> = _statusError.asStateFlow()

    private val discoveredMap = ConcurrentHashMap<String, BleTrackerReading>()
    private var activeCallback: ScanCallback? = null

    fun hasBleScanPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_SCAN
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun isBluetoothEnabled(): Boolean {
        val manager = context.getSystemService(BluetoothManager::class.java)
        return manager?.adapter?.isEnabled == true
    }

    @SuppressLint("MissingPermission")
    fun startScan() {
        if (!hasBleScanPermission()) {
            _statusError.value = "Bluetooth / Nearby permission is required to scan for AirTags & BLE trackers."
            return
        }
        val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter
        if (adapter == null || !adapter.isEnabled) {
            _statusError.value = "Turn on Bluetooth to sweep for hidden AirTags, SmartTags, and Tile trackers."
            return
        }
        val scanner = adapter.bluetoothLeScanner ?: run {
            _statusError.value = "BLE Scanner unavailable on this hardware."
            return
        }

        stopScan()
        _statusError.value = null

        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult?) {
                if (result != null) handleResult(result)
            }

            override fun onBatchScanResults(results: MutableList<ScanResult>?) {
                results?.forEach { handleResult(it) }
            }

            override fun onScanFailed(errorCode: Int) {
                _statusError.value = "BLE scan failed (code $errorCode)"
                _isScanning.value = false
            }
        }

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        runCatching {
            scanner.startScan(null, settings, callback)
            activeCallback = callback
            _isScanning.value = true
        }.onFailure { err ->
            _statusError.value = err.localizedMessage ?: "Failed to start BLE scan"
            _isScanning.value = false
        }
    }

    @SuppressLint("MissingPermission")
    fun stopScan() {
        val cb = activeCallback ?: return
        activeCallback = null
        _isScanning.value = false
        if (hasBleScanPermission()) {
            val scanner = context.getSystemService(BluetoothManager::class.java)?.adapter?.bluetoothLeScanner
            runCatching { scanner?.stopScan(cb) }
        }
    }

    fun clearReadings() {
        discoveredMap.clear()
        _readings.value = emptyList()
    }

    @SuppressLint("MissingPermission")
    private fun handleResult(result: ScanResult) {
        val device = result.device ?: return
        val address = device.address ?: return
        val record = result.scanRecord

        val canConnect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val rawName = record?.deviceName ?: if (canConnect) runCatching { device.name }.getOrNull() else null
        val appleBytes = record?.getManufacturerSpecificData(BleTrackerParser.APPLE_MANUFACTURER_ID)
        val samsungBytes = record?.getManufacturerSpecificData(BleTrackerParser.SAMSUNG_MANUFACTURER_ID)
        val uuid16s = record?.serviceUuids?.mapNotNull { parcelUuid ->
            val msb = parcelUuid.uuid.mostSignificantBits
            ((msb ushr 32) and 0xFFFFL).toInt()
        }.orEmpty()

        val kind = BleTrackerParser.identifyTrackerKind(
            deviceName = rawName,
            appleManufacturerBytes = appleBytes,
            serviceUuid16s = uuid16s,
            samsungManufacturerBytes = samsungBytes
        )

        val now = System.currentTimeMillis()
        val prev = discoveredMap[address]
        val firstSeen = prev?.firstSeenMillis ?: now
        val sightings = (prev?.sightings ?: 0) + 1
        val rssi = result.rssi
        val distance = BleTrackerParser.estimateDistanceMeters(rssi)
        val suspicious = BleTrackerParser.isFollowingSuspiciously(
            kind = kind,
            sightings = sightings,
            firstSeenMillis = firstSeen,
            lastSeenMillis = now,
            rssi = rssi
        )

        val item = BleTrackerReading(
            address = address,
            name = rawName?.takeIf { it.isNotBlank() } ?: kind.label,
            kind = kind,
            rssi = rssi,
            estimatedMeters = distance,
            sightings = sightings,
            firstSeenMillis = firstSeen,
            lastSeenMillis = now,
            isSuspiciousTracker = suspicious
        )
        discoveredMap[address] = item

        _readings.value = discoveredMap.values.sortedWith(
            compareByDescending<BleTrackerReading> { it.isSuspiciousTracker }
                .thenBy { it.kind == TrackerKind.UNKNOWN_BEACON }
                .thenByDescending { it.rssi }
        )
    }
}
