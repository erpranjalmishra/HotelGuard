package com.hotelguard.sweeper.domain

enum class ThreatLevel(val label: String) {
    HIGH_RISK_CAMERA("High Risk · Camera/Stream"),
    CAUTION_IOT("Caution · IoT / Web"),
    NORMAL("Normal Device")
}

data class NetworkHostReport(
    val ipAddress: String,
    val hostname: String,
    val macAddress: String?,
    val vendor: String?,
    val openPorts: List<Int>,
    val bannerTitle: String?,
    val nsdServiceNames: List<String> = emptyList(),
    val threatLevel: ThreatLevel,
    val reason: String
)

object ThreatClassifier {

    val CAMERA_AND_IOT_PORTS = listOf(554, 8554, 1935, 37777, 80, 8080, 8000, 443, 5000, 23)

    private val HIGH_RISK_CAMERA_PORTS = setOf(554, 8554, 1935, 37777)

    private val CAMERA_KEYWORDS = listOf(
        "ipcam", "ip camera", "webcam", "hikvision", "dahua", "reolink",
        "amcrest", "foscam", "axis", "rtsp", "mjpeg", "onvif", "dvr",
        "nvr", "yi home", "wyze", "tapo", "esp32-cam", "netcam", "surveillance"
    )

    private val IOT_CAMERA_VENDORS = listOf(
        "hikvision", "dahua", "espressif", "tuya", "hangzhou", "shenzhen",
        "axis", "reolink", "wyze", "tp-link", "xiaomi", "ubiquiti", "amcrest"
    )

    // Curated common camera & IoT chip MAC OUI prefixes (XX:XX:XX uppercase)
    private val OUI_PREFIXES = mapOf(
        "00:12:17" to "Cisco-Linksys",
        "18:68:CB" to "Hikvision",
        "28:57:BE" to "Hikvision",
        "44:19:B6" to "Hikvision",
        "54:C4:15" to "Hikvision",
        "BC:AD:28" to "Hikvision",
        "C0:56:E3" to "Hikvision",
        "14:A7:8B" to "Dahua",
        "3C:EF:8C" to "Dahua",
        "90:02:A9" to "Dahua",
        "E0:50:8B" to "Dahua",
        "AC:CC:8E" to "Axis Communications",
        "00:40:8C" to "Axis Communications",
        "B8:A4:4F" to "Axis Communications",
        "24:0A:C4" to "Espressif (ESP32)",
        "30:AE:A4" to "Espressif (ESP32)",
        "7C:9E:BD" to "Espressif (ESP32)",
        "84:CC:A8" to "Espressif (ESP32)",
        "A4:CF:12" to "Espressif (ESP32)",
        "CC:50:E3" to "Espressif (ESP32)",
        "EC:62:60" to "Espressif (ESP32)",
        "D8:F1:5B" to "Espressif / Tuya IoT",
        "50:8A:06" to "Tuya Smart",
        "10:D5:61" to "Tuya Smart",
        "2C:AA:8E" to "Wyze Labs",
        "D0:3F:27" to "Wyze Labs",
        "EC:71:DB" to "Reolink",
        "B0:BE:76" to "TP-Link / Tapo",
        "50:C7:BF" to "TP-Link / Tapo",
        "64:90:C1" to "Xiaomi / Yi",
        "78:11:DC" to "Xiaomi IoT",
        "B8:27:EB" to "Raspberry Pi",
        "DC:A6:32" to "Raspberry Pi",
        "E4:5F:01" to "Raspberry Pi"
    )

    fun lookupVendorByMac(mac: String?): String? {
        if (mac.isNullOrBlank()) return null
        val clean = mac.trim().uppercase().replace('-', ':')
        val parts = clean.split(':')
        if (parts.size < 3) return null
        val prefix = "${parts[0]}:${parts[1]}:${parts[2]}"
        return OUI_PREFIXES[prefix]
    }

    fun enumerateSubnetHosts(localIp: String): List<String> {
        val parts = localIp.trim().split('.')
        if (parts.size != 4) return emptyList()
        val octets = parts.map { it.toIntOrNull() ?: return emptyList() }
        if (octets.any { it !in 0..255 }) return emptyList()
        val prefix = "${octets[0]}.${octets[1]}.${octets[2]}"
        val selfLast = octets[3]
        return (1..254)
            .filter { it != selfLast }
            .map { "$prefix.$it" }
    }

    fun classifyHost(
        ipAddress: String,
        hostname: String,
        macAddress: String?,
        openPorts: List<Int>,
        bannerTitle: String?,
        nsdServiceNames: List<String> = emptyList()
    ): NetworkHostReport {
        val vendor = lookupVendorByMac(macAddress)
        val combinedText = listOfNotNull(
            hostname,
            vendor,
            bannerTitle,
            nsdServiceNames.joinToString(" ")
        ).joinToString(" ").lowercase()

        val hasCameraStreamPort = openPorts.any { it in HIGH_RISK_CAMERA_PORTS }
        val hasCameraKeyword = CAMERA_KEYWORDS.any { combinedText.contains(it) }
        val hasRtspService = nsdServiceNames.any { it.contains("rtsp", ignoreCase = true) }
        val hasIotVendor = vendor != null && IOT_CAMERA_VENDORS.any {
            vendor.contains(it, ignoreCase = true)
        }
        val hasTelnet = 23 in openPorts
        val hasWebPort = openPorts.any { it in setOf(80, 8080, 8000, 443, 5000) }

        val (level, reason) = when {
            hasCameraStreamPort -> {
                val matched = openPorts.filter { it in HIGH_RISK_CAMERA_PORTS }.joinToString(", ")
                ThreatLevel.HIGH_RISK_CAMERA to "Open streaming/camera port(s): $matched"
            }
            hasRtspService || hasCameraKeyword -> {
                ThreatLevel.HIGH_RISK_CAMERA to "Camera signature detected (${bannerTitle ?: vendor ?: "RTSP/Web"})"
            }
            hasTelnet || (hasIotVendor && hasWebPort) -> {
                val detail = buildList {
                    if (vendor != null) add(vendor)
                    if (hasTelnet) add("Telnet port 23 open")
                    if (hasWebPort) add("web admin interface")
                }.joinToString(" · ")
                ThreatLevel.CAUTION_IOT to detail
            }
            hasWebPort && !ipAddress.endsWith(".1") -> {
                ThreatLevel.CAUTION_IOT to "Active web server on port(s) ${openPorts.joinToString(", ")}"
            }
            else -> {
                val label = vendor ?: if (openPorts.isNotEmpty()) {
                    "Ports: ${openPorts.joinToString(", ")}"
                } else {
                    "Reachable local device"
                }
                ThreatLevel.NORMAL to label
            }
        }

        return NetworkHostReport(
            ipAddress = ipAddress,
            hostname = hostname.ifBlank { ipAddress },
            macAddress = macAddress,
            vendor = vendor,
            openPorts = openPorts.sorted(),
            bannerTitle = bannerTitle,
            nsdServiceNames = nsdServiceNames,
            threatLevel = level,
            reason = reason
        )
    }

    fun portDescription(port: Int): String = when (port) {
        554 -> "554 RTSP"
        8554 -> "8554 RTSP"
        1935 -> "1935 RTMP"
        37777 -> "37777 Dahua"
        80 -> "80 HTTP"
        443 -> "443 HTTPS"
        8080 -> "8080 Web"
        8000 -> "8000 Cam/Web"
        5000 -> "5000 Stream"
        23 -> "23 Telnet"
        else -> "$port"
    }
}
