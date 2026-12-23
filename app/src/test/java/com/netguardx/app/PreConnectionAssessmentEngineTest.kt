package com.netguardx.app

import com.netguardx.app.data.model.AssessmentNetworkType
import com.netguardx.app.data.model.NearbyWifiBeacon
import com.netguardx.app.data.model.NetworkInfoState
import com.netguardx.app.data.model.NetworkTransportType
import com.netguardx.app.data.model.PreConnectionRiskLevel
import com.netguardx.app.data.model.SecurityProtocol
import com.netguardx.app.domain.engine.PreConnectionAssessmentEngine
import com.netguardx.app.service.LocalRuleThreatIntelligenceProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PreConnectionAssessmentEngineTest {

    private lateinit var threatIntel: LocalRuleThreatIntelligenceProvider
    private lateinit var engine: PreConnectionAssessmentEngine

    @Before
    fun setUp() {
        threatIntel = LocalRuleThreatIntelligenceProvider()
        engine = PreConnectionAssessmentEngine(threatIntel)
    }

    @Test
    fun testOpenWifiClassifiedAsCautionWithLinkLayerExplanation() = runBlocking {
        val result = engine.assessWifiNetwork(
            ssid = "Public_Coffee_Shop",
            bssid = "00:11:22:33:44:55",
            protocol = SecurityProtocol.OPEN
        )

        assertEquals(PreConnectionRiskLevel.CAUTION, result.status)
        assertEquals(AssessmentNetworkType.WIFI, result.networkType)
        assertTrue(result.findings.any { it.contains("Open / Unencrypted") })
        assertTrue(result.recommendedAction.contains("VPN"))

        // Verify pre-connection evidence is explicitly marked
        val protocolEvidence = result.evidenceExamined.find { it.name == "Link-Layer Protocol" }
        assertTrue(protocolEvidence?.isPreConnectionAvailable == true)
    }

    @Test
    fun testWepProtocolClassifiedAsHighRisk() = runBlocking {
        val result = engine.assessWifiNetwork(
            ssid = "Legacy_Router_Net",
            bssid = "AA:BB:CC:DD:EE:FF",
            protocol = SecurityProtocol.WEP
        )

        assertEquals(PreConnectionRiskLevel.HIGH_RISK, result.status)
        assertTrue(result.findings.any { it.contains("Outdated WEP encryption") })
        assertTrue(result.preConnectionScore <= 30)
    }

    @Test
    fun testWpa3SecureProtocolYieldsNoKnownThreat() = runBlocking {
        val result = engine.assessWifiNetwork(
            ssid = "Secure_Enterprise_Office",
            bssid = "12:34:56:78:9A:BC",
            protocol = SecurityProtocol.WPA3_SAE
        )

        assertEquals(PreConnectionRiskLevel.NO_KNOWN_THREAT, result.status)
        assertTrue(result.findings.any { it.contains("Link-layer encryption verified") })
        assertEquals(100, result.preConnectionScore)
    }

    @Test
    fun testMaliciousBssidTriggersHighRiskThreatIntelMatch() = runBlocking {
        // "00:13:37:A4:B2:C0" is in our curated known rogue BSSID rulebase
        val result = engine.assessWifiNetwork(
            ssid = "Corporate_Staff",
            bssid = "00:13:37:A4:B2:C0",
            protocol = SecurityProtocol.WPA2_PSK
        )

        assertEquals(PreConnectionRiskLevel.HIGH_RISK, result.status)
        assertTrue(result.findings.any { it.contains("CRITICAL: Access Point BSSID matches known malicious") })
        assertTrue(result.recommendedAction.contains("DO NOT CONNECT"))
        assertTrue(result.preConnectionScore <= 15)
    }

    @Test
    fun testDeceptiveSsidPatternClassifiedAsCaution() = runBlocking {
        val result = engine.assessWifiNetwork(
            ssid = "FREE_AIRPORT_WIFI_NO_PASSWORD",
            bssid = "10:20:30:40:50:60",
            protocol = SecurityProtocol.WPA2_PSK
        )

        assertEquals(PreConnectionRiskLevel.CAUTION, result.status)
        assertTrue(result.findings.any { it.contains("opportunistic captive portal phishing") })
    }

    @Test
    fun testUnknownParametersReturnInsufficientInfo() = runBlocking {
        val result = engine.assessWifiNetwork(
            ssid = "",
            bssid = null,
            protocol = SecurityProtocol.UNKNOWN
        )

        assertEquals(PreConnectionRiskLevel.INSUFFICIENT_INFO, result.status)
        assertEquals("Low", result.confidence)
        assertTrue(result.findings.any { it.contains("INSUFFICIENT INFO") })
    }

    @Test
    fun testStrictSeparationOfPreAndPostConnectionEvidence() = runBlocking {
        // Disconnected check should NOT claim to know DNS or gateway
        val preResult = engine.assessWifiNetwork(
            ssid = "Cafe_WiFi",
            bssid = "11:22:33:44:55:66",
            protocol = SecurityProtocol.WPA2_PSK,
            isConnected = false
        )

        assertFalse(preResult.evidenceExamined.any { it.name.contains("DNS Resolver") })
        assertFalse(preResult.evidenceExamined.any { it.name.contains("Gateway Address") })
        assertTrue(preResult.limitations.any { it.contains("DNS configuration, gateway topology, and internal network devices CANNOT be scanned before connecting") })

        // Connected check SHOULD contain post-connect evidence with clear flags
        val postState = NetworkInfoState(
            transportType = NetworkTransportType.WIFI,
            isConnected = true,
            dnsServers = listOf("1.1.1.1"),
            gateway = "192.168.1.1"
        )
        val postResult = engine.assessWifiNetwork(
            ssid = "Cafe_WiFi",
            bssid = "11:22:33:44:55:66",
            protocol = SecurityProtocol.WPA2_PSK,
            isConnected = true,
            postConnectState = postState
        )

        val dnsEvidence = postResult.evidenceExamined.find { it.name.contains("DNS Resolver") }
        assertTrue(dnsEvidence != null)
        assertFalse(dnsEvidence!!.isPreConnectionAvailable) // Must be flagged false for pre-connection availability
    }

    @Test
    fun testNearbyWifiBeaconChannelCalculations() {
        // 2.4 GHz channel tests
        val beaconCh1 = NearbyWifiBeacon("Test", "00:11:22:33:44:01", "", SecurityProtocol.WPA2_PSK, -50, 2412)
        assertEquals(1, beaconCh1.channel)
        assertFalse(beaconCh1.is5Ghz)

        val beaconCh6 = NearbyWifiBeacon("Test", "00:11:22:33:44:06", "", SecurityProtocol.WPA2_PSK, -50, 2437)
        assertEquals(6, beaconCh6.channel)

        val beaconCh11 = NearbyWifiBeacon("Test", "00:11:22:33:44:11", "", SecurityProtocol.WPA2_PSK, -50, 2462)
        assertEquals(11, beaconCh11.channel)

        val beaconCh14 = NearbyWifiBeacon("Test", "00:11:22:33:44:14", "", SecurityProtocol.WPA2_PSK, -50, 2484)
        assertEquals(14, beaconCh14.channel)

        // 5 GHz channel tests
        val beacon5GCh36 = NearbyWifiBeacon("Test", "00:11:22:33:44:36", "", SecurityProtocol.WPA3_SAE, -50, 5180)
        assertEquals(36, beacon5GCh36.channel)
        assertTrue(beacon5GCh36.is5Ghz)

        val beacon5GCh149 = NearbyWifiBeacon("Test", "00:11:22:33:44:49", "", SecurityProtocol.WPA3_SAE, -50, 5745)
        assertEquals(149, beacon5GCh149.channel)
        assertTrue(beacon5GCh149.is5Ghz)
    }

    @Test
    fun testNearbyWifiBeaconSignalPercentage() {
        val strongBeacon = NearbyWifiBeacon("Strong", "00:11:22:33:44:01", "", SecurityProtocol.WPA2_PSK, -40, 2412)
        assertEquals(100, strongBeacon.signalPercentage)

        val moderateBeacon = NearbyWifiBeacon("Moderate", "00:11:22:33:44:02", "", SecurityProtocol.WPA2_PSK, -70, 2412)
        assertEquals(60, moderateBeacon.signalPercentage)

        val weakBeacon = NearbyWifiBeacon("Weak", "00:11:22:33:44:03", "", SecurityProtocol.WPA2_PSK, -100, 2412)
        assertEquals(0, weakBeacon.signalPercentage)
    }

    @Test
    fun testParseCapabilitiesAccuratelyDetectsProtocols() {
        assertEquals(SecurityProtocol.WPA3_SAE, com.netguardx.app.data.model.parseCapabilities("[WPA3-SAE-CCMP][RSN-SAE-CCMP][ESS]"))
        assertEquals(SecurityProtocol.WPA2_WPA3_HYBRID, com.netguardx.app.data.model.parseCapabilities("[WPA2-PSK][WPA3-SAE][ESS]"))
        assertEquals(SecurityProtocol.ENTERPRISE, com.netguardx.app.data.model.parseCapabilities("[WPA2-EAP-CCMP][ESS]"))
        assertEquals(SecurityProtocol.WPA2_PSK, com.netguardx.app.data.model.parseCapabilities("[WPA2-PSK-CCMP][ESS]"))
        assertEquals(SecurityProtocol.WEP, com.netguardx.app.data.model.parseCapabilities("[WEP][ESS]"))
        assertEquals(SecurityProtocol.OPEN, com.netguardx.app.data.model.parseCapabilities("[ESS]"))
    }

    @Test
    fun testMobileAssessmentIncludesMandatoryLimitationMessage() {
        val state = NetworkInfoState(
            transportType = NetworkTransportType.CELLULAR,
            isConnected = true,
            carrierName = "T-Mobile",
            mobileNetworkType = "5G NR"
        )

        val result = engine.assessMobileNetwork(state)

        assertEquals(AssessmentNetworkType.MOBILE, result.networkType)
        assertTrue(result.limitations.any { it.contains("Third-party applications cannot directly inspect raw baseband signaling") })
        assertTrue(result.limitations.any { it.contains("Cellular safety cannot be definitively established") })
    }
}

