package com.netguardx.app

import com.netguardx.app.data.model.EventCategory
import com.netguardx.app.data.model.NetworkInfoState
import com.netguardx.app.data.model.NetworkTransportType
import com.netguardx.app.data.model.SecuritySeverity
import com.netguardx.app.domain.engine.ThreatDetectionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ThreatDetectionEngineTest {

    private lateinit var threatEngine: ThreatDetectionEngine

    @Before
    fun setUp() {
        threatEngine = ThreatDetectionEngine()
    }

    @Test
    fun analyzeTransition_whenOpenWifi_detectsOpenWifiThreat() {
        val state = NetworkInfoState(
            transportType = NetworkTransportType.WIFI,
            isConnected = true,
            wifiSecurityType = "OPEN"
        )

        val threats = threatEngine.analyzeTransition(state)

        assertTrue(threats.any { it.title.contains("Unencrypted Open Wi-Fi") })
        assertEquals(SecuritySeverity.HIGH, threats.first { it.title.contains("Unencrypted Open Wi-Fi") }.severity)
    }

    @Test
    fun analyzeTransition_whenDnsChangesUnexpectedly_detectsDnsShift() {
        val state1 = NetworkInfoState(
            transportType = NetworkTransportType.WIFI,
            isConnected = true,
            interfaceName = "wlan0",
            dnsServers = listOf("1.1.1.1")
        )
        threatEngine.analyzeTransition(state1)

        val state2 = NetworkInfoState(
            transportType = NetworkTransportType.WIFI,
            isConnected = true,
            interfaceName = "wlan0",
            dnsServers = listOf("198.51.100.1")
        )
        val threats = threatEngine.analyzeTransition(state2)

        assertTrue(threats.any { it.category == EventCategory.DNS_CHANGED })
        assertTrue(threats.any { it.title.contains("DNS Resolver Shift") })
    }

    @Test
    fun analyzeTransition_whenVpnDropsUnexpectedly_detectsVpnDrop() {
        val vpnActiveState = NetworkInfoState(
            transportType = NetworkTransportType.WIFI,
            isConnected = true,
            isVpnActive = true,
            interfaceName = "wlan0"
        )
        threatEngine.analyzeTransition(vpnActiveState)

        val vpnDroppedState = NetworkInfoState(
            transportType = NetworkTransportType.WIFI,
            isConnected = true,
            isVpnActive = false,
            interfaceName = "wlan0"
        )
        val threats = threatEngine.analyzeTransition(vpnDroppedState)

        assertTrue(threats.any { it.title.contains("VPN Protection Dropped") })
    }

    @Test
    fun analyzeTransition_whenFlappingOccurs_detectsFlappingThreat() {
        val s1 = NetworkInfoState(transportType = NetworkTransportType.WIFI, isConnected = true)
        val s2 = NetworkInfoState(transportType = NetworkTransportType.NONE, isConnected = false)
        val s3 = NetworkInfoState(transportType = NetworkTransportType.CELLULAR, isConnected = true)

        threatEngine.analyzeTransition(s1)
        threatEngine.analyzeTransition(s2)
        val threats = threatEngine.analyzeTransition(s3)

        assertTrue(threats.any { it.title.contains("Rapid Network Flapping") })
    }
}
