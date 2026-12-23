package com.netguardx.app

import com.netguardx.app.data.model.CheckStatus
import com.netguardx.app.data.model.NetworkInfoState
import com.netguardx.app.data.model.NetworkTransportType
import com.netguardx.app.data.model.OverallSecurityStatus
import com.netguardx.app.domain.engine.SecurityScoreEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SecurityScoreEngineTest {

    private lateinit var scoreEngine: SecurityScoreEngine

    @Before
    fun setUp() {
        scoreEngine = SecurityScoreEngine()
    }

    @Test
    fun calculateScore_whenDisconnected_returnsZeroAndHighRisk() {
        val disconnectedState = NetworkInfoState(
            transportType = NetworkTransportType.NONE,
            isConnected = false
        )

        val result = scoreEngine.calculateScore(disconnectedState)

        assertEquals(0, result.totalScore)
        assertEquals(OverallSecurityStatus.HIGH_RISK, result.status)
        assertTrue(result.deductions.isNotEmpty())
        assertEquals(CheckStatus.FAIL, result.checks.first().status)
    }

    @Test
    fun calculateScore_whenOpenWifi_deductsWifiSecurityPoints() {
        val openWifiState = NetworkInfoState(
            transportType = NetworkTransportType.WIFI,
            isConnected = true,
            isValidated = true,
            wifiSecurityType = "OPEN",
            dnsServers = listOf("1.1.1.1"),
            isVpnActive = true
        )

        val result = scoreEngine.calculateScore(openWifiState)

        assertEquals(0, result.wifiScore)
        assertTrue(result.deductions.any { it.contains("Open Wi-Fi") })
    }

    @Test
    fun calculateScore_whenSecureWifiWithPrivateDnsAndVpn_returnsHighScore() {
        val optimalState = NetworkInfoState(
            transportType = NetworkTransportType.WIFI,
            isConnected = true,
            isValidated = true,
            wifiSecurityType = "WPA3-Personal",
            isPrivateDnsActive = true,
            dnsServers = listOf("1.1.1.1"),
            isVpnActive = true,
            interfaceName = "wlan0"
        )

        val result = scoreEngine.calculateScore(optimalState)

        assertTrue(result.totalScore >= 95)
        assertEquals(OverallSecurityStatus.SECURE, result.status)
        assertEquals(20, result.wifiScore)
        assertEquals(20, result.internetValidationScore)
        assertEquals(20, result.dnsSecurityScore)
        assertEquals(15, result.vpnProtectionScore)
    }

    @Test
    fun calculateScore_whenCaptivePortalActive_penalizesValidation() {
        val captiveState = NetworkInfoState(
            transportType = NetworkTransportType.WIFI,
            isConnected = true,
            isValidated = false,
            isCaptivePortal = true,
            wifiSecurityType = "WPA2-PSK",
            dnsServers = listOf("192.168.1.1")
        )

        val result = scoreEngine.calculateScore(captiveState)

        assertTrue(result.internetValidationScore <= 10)
        assertTrue(result.deductions.any { it.contains("Captive Portal") })
    }
}
