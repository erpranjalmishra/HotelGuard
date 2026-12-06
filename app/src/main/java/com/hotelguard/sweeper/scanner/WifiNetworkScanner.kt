package com.hotelguard.sweeper.scanner

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import com.hotelguard.sweeper.domain.NetworkHostReport
import com.hotelguard.sweeper.domain.ThreatClassifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

data class WifiScanProgress(
    val localIp: String?,
    val ssid: String?,
    val scannedHosts: Int,
    val totalHosts: Int,
    val hosts: List<NetworkHostReport>,
    val isScanning: Boolean,
    val errorMessage: String? = null
)

object WifiNetworkScanner {

    fun scanLocalSubnet(context: Context): Flow<WifiScanProgress> = flow {
        val localIp = resolveLocalWifiIpv4(context)
        val ssid = resolveWifiSsid(context)

        if (localIp == null) {
            emit(
                WifiScanProgress(
                    localIp = null,
                    ssid = ssid,
                    scannedHosts = 0,
                    totalHosts = 0,
                    hosts = emptyList(),
                    isScanning = false,
                    errorMessage = "Connect to the Airbnb/Hotel Wi-Fi network first to sweep local devices."
                )
            )
            return@flow
        }

        val targets = ThreatClassifier.enumerateSubnetHosts(localIp)
        val arpMap = readArpTableSafe()
        val nsdNamesByIp = ConcurrentHashMap<String, MutableSet<String>>()

        // Start brief background NSD discovery for RTSP/HTTP cameras
        val nsdCollector = discoverNsdServices(context) { ip, serviceName ->
            nsdNamesByIp.getOrPut(ip) { ConcurrentHashMap.newKeySet() }.add(serviceName)
        }

        emit(
            WifiScanProgress(
                localIp = localIp,
                ssid = ssid,
                scannedHosts = 0,
                totalHosts = targets.size,
                hosts = emptyList(),
                isScanning = true
            )
        )

        val discovered = ConcurrentHashMap<String, NetworkHostReport>()
        val completed = AtomicInteger(0)
        val semaphore = Semaphore(48)

        try {
            coroutineScope {
                val chunks = targets.chunked(24)
                for (chunk in chunks) {
                    chunk.map { ip ->
                        async(Dispatchers.IO) {
                            semaphore.withPermit {
                                val report = probeSingleHost(
                                    ip = ip,
                                    mac = arpMap[ip],
                                    nsdServices = nsdNamesByIp[ip]?.toList().orEmpty()
                                )
                                if (report != null) {
                                    discovered[ip] = report
                                }
                                completed.incrementAndGet()
                            }
                        }
                    }.awaitAll()

                    emit(
                        WifiScanProgress(
                            localIp = localIp,
                            ssid = ssid,
                            scannedHosts = completed.get(),
                            totalHosts = targets.size,
                            hosts = sortedReports(discovered.values),
                            isScanning = true
                        )
                    )
                }
            }
        } finally {
            nsdCollector()
        }

        emit(
            WifiScanProgress(
                localIp = localIp,
                ssid = ssid,
                scannedHosts = targets.size,
                totalHosts = targets.size,
                hosts = sortedReports(discovered.values),
                isScanning = false
            )
        )
    }.flowOn(Dispatchers.IO)

    private fun sortedReports(values: Collection<NetworkHostReport>): List<NetworkHostReport> {
        return values.sortedWith(
            compareBy<NetworkHostReport> { it.threatLevel.ordinal }
                .thenByDescending { it.openPorts.size }
                .thenBy { it.ipAddress }
        )
    }

    private fun probeSingleHost(
        ip: String,
        mac: String?,
        nsdServices: List<String>
    ): NetworkHostReport? {
        val openPorts = mutableListOf<Int>()
        for (port in ThreatClassifier.CAMERA_AND_IOT_PORTS) {
            if (isTcpPortOpen(ip, port, timeoutMs = 210)) {
                openPorts.add(port)
            }
        }

        val reachable = openPorts.isNotEmpty() || runCatching {
            InetAddress.getByName(ip).isReachable(180)
        }.getOrDefault(false)

        if (!reachable && mac == null && nsdServices.isEmpty()) {
            return null
        }

        val bannerTitle = when {
            80 in openPorts -> fetchHttpTitleOrServer(ip, 80)
            8080 in openPorts -> fetchHttpTitleOrServer(ip, 8080)
            8000 in openPorts -> fetchHttpTitleOrServer(ip, 8000)
            else -> null
        }

        val hostName = runCatching {
            val addr = InetAddress.getByName(ip)
            val resolved = addr.canonicalHostName
            if (resolved == ip) "" else resolved
        }.getOrDefault("")

        return ThreatClassifier.classifyHost(
            ipAddress = ip,
            hostname = hostName,
            macAddress = mac,
            openPorts = openPorts,
            bannerTitle = bannerTitle,
            nsdServiceNames = nsdServices
        )
    }

    private fun isTcpPortOpen(ip: String, port: Int, timeoutMs: Int): Boolean {
        return runCatching {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(ip, port), timeoutMs)
                true
            }
        }.getOrDefault(false)
    }

    private fun fetchHttpTitleOrServer(ip: String, port: Int): String? {
        return runCatching {
            Socket().use { socket ->
                socket.soTimeout = 450
                socket.connect(InetSocketAddress(ip, port), 350)
                val out = socket.getOutputStream()
                out.write("GET / HTTP/1.0\r\nHost: $ip\r\nConnection: close\r\n\r\n".toByteArray())
                out.flush()

                val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
                val sb = StringBuilder()
                var lines = 0
                while (lines < 32) {
                    val line = reader.readLine() ?: break
                    sb.append(line).append('\n')
                    lines++
                }
                val text = sb.toString()
                val titleMatch = Regex("<title>([^<]{1,80})</title>", RegexOption.IGNORE_CASE).find(text)
                val serverMatch = Regex("(?im)^Server:\\s*([^\r\n]{1,60})").find(text)
                titleMatch?.groupValues?.getOrNull(1)?.trim()
                    ?: serverMatch?.groupValues?.getOrNull(1)?.trim()
            }
        }.getOrNull()
    }

    private fun readArpTableSafe(): Map<String, String> {
        val result = mutableMapOf<String, String>()
        runCatching {
            val arpFile = File("/proc/net/arp")
            if (!arpFile.canRead()) return result
            arpFile.readLines().drop(1).forEach { line ->
                val cols = line.trim().split(Regex("\\s+"))
                if (cols.size >= 4) {
                    val ip = cols[0]
                    val mac = cols[3]
                    if (mac != "00:00:00:00:00:00" && mac.contains(":")) {
                        result[ip] = mac
                    }
                }
            }
        }
        return result
    }

    private fun resolveLocalWifiIpv4(context: Context): String? {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val active = cm?.activeNetwork
        val caps = cm?.getNetworkCapabilities(active)
        if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true) {
            val lp = cm.getLinkProperties(active)
            val v4 = lp?.linkAddresses
                ?.mapNotNull { it.address as? Inet4Address }
                ?.firstOrNull { !it.isLoopbackAddress && it.isSiteLocalAddress }
            if (v4 != null) return v4.hostAddress
        }

        return runCatching {
            NetworkInterface.getNetworkInterfaces().toList()
                .filter { it.isUp && !it.isLoopback && (it.name.startsWith("wlan") || it.name.startsWith("eth")) }
                .flatMap { it.inetAddresses.toList() }
                .filterIsInstance<Inet4Address>()
                .firstOrNull { !it.isLoopbackAddress && it.isSiteLocalAddress }
                ?.hostAddress
        }.getOrNull()
    }

    @Suppress("DEPRECATION")
    private fun resolveWifiSsid(context: Context): String? {
        return runCatching {
            val wm = context.applicationContext.getSystemService(WifiManager::class.java)
            val raw = wm?.connectionInfo?.ssid
            if (raw.isNullOrBlank() || raw == "<unknown ssid>") null else raw.trim('"')
        }.getOrNull()
    }

    private fun discoverNsdServices(
        context: Context,
        onResolved: (ip: String, serviceInfo: String) -> Unit
    ): () -> Unit {
        val nsd = context.getSystemService(NsdManager::class.java) ?: return {}
        val listeners = mutableListOf<NsdManager.DiscoveryListener>()
        val serviceTypes = listOf("_rtsp._tcp.", "_http._tcp.")

        serviceTypes.forEach { type ->
            val listener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(regType: String?) = Unit
                override fun onServiceFound(serviceInfo: NsdServiceInfo?) {
                    if (serviceInfo == null) return
                    runCatching {
                        @Suppress("DEPRECATION")
                        nsd.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                            override fun onResolveFailed(info: NsdServiceInfo?, errorCode: Int) = Unit
                            override fun onServiceResolved(resolved: NsdServiceInfo?) {
                                val host = resolved?.host?.hostAddress ?: return
                                onResolved(host, "${resolved.serviceName} (${resolved.serviceType})")
                            }
                        })
                    }
                }
                override fun onServiceLost(serviceInfo: NsdServiceInfo?) = Unit
                override fun onDiscoveryStopped(serviceType: String?) = Unit
                override fun onStartDiscoveryFailed(serviceType: String?, errorCode: Int) = Unit
                override fun onStopDiscoveryFailed(serviceType: String?, errorCode: Int) = Unit
            }
            if (runCatching { nsd.discoverServices(type, NsdManager.PROTOCOL_DNS_SD, listener) }.isSuccess) {
                listeners.add(listener)
            }
        }

        return {
            listeners.forEach { listener ->
                runCatching { nsd.stopServiceDiscovery(listener) }
            }
        }
    }
}
