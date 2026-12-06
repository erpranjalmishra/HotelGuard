package com.hotelguard.sweeper.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThreatClassifierTest {

    @Test
    fun `enumerates 253 subnet hosts excluding self`() {
        val hosts = ThreatClassifier.enumerateSubnetHosts("192.168.1.42")
        assertEquals(253, hosts.size)
        assertTrue("192.168.1.1" in hosts)
        assertTrue("192.168.1.254" in hosts)
        assertTrue("192.168.1.42" !in hosts)
    }

    @Test
    fun `flags open RTSP port as high risk camera`() {
        val report = ThreatClassifier.classifyHost(
            ipAddress = "192.168.1.77",
            hostname = "esp-cam",
            macAddress = "24:0A:C4:11:22:33",
            openPorts = listOf(80, 554),
            bannerTitle = "Live Stream"
        )
        assertEquals(ThreatLevel.HIGH_RISK_CAMERA, report.threatLevel)
        assertEquals("Espressif (ESP32)", report.vendor)
    }

    @Test
    fun `flags Hikvision web interface as camera keyword match`() {
        val report = ThreatClassifier.classifyHost(
            ipAddress = "192.168.1.90",
            hostname = "192.168.1.90",
            macAddress = "18:68:CB:AA:BB:CC",
            openPorts = listOf(80),
            bannerTitle = "Hikvision Web Login"
        )
        assertEquals(ThreatLevel.HIGH_RISK_CAMERA, report.threatLevel)
    }

    @Test
    fun `router gateway port 80 stays normal`() {
        val report = ThreatClassifier.classifyHost(
            ipAddress = "192.168.1.1",
            hostname = "gateway",
            macAddress = null,
            openPorts = listOf(80, 443),
            bannerTitle = "Router Admin"
        )
        assertEquals(ThreatLevel.NORMAL, report.threatLevel)
    }
}
