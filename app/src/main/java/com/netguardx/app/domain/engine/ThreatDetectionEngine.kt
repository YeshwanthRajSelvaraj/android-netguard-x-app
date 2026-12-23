package com.netguardx.app.domain.engine

import com.netguardx.app.data.model.EventCategory
import com.netguardx.app.data.model.NetworkInfoState
import com.netguardx.app.data.model.NetworkTransportType
import com.netguardx.app.data.model.SecuritySeverity
import com.netguardx.app.data.model.ThreatItem
import java.util.concurrent.ConcurrentLinkedDeque

class ThreatDetectionEngine {

    private var previousState: NetworkInfoState? = null
    private val transitionTimestamps = ConcurrentLinkedDeque<Long>()
    private val maxFlappingWindowMs = 20_000L // 20 seconds
    private val maxFlappingCount = 3

    fun analyzeTransition(newState: NetworkInfoState): List<ThreatItem> {
        val detectedThreats = mutableListOf<ThreatItem>()
        val oldState = previousState

        // Record transition timestamp
        val now = System.currentTimeMillis()
        transitionTimestamps.addLast(now)
        // Clean out timestamps older than the flapping window
        while (!transitionTimestamps.isEmpty() && (transitionTimestamps.peekFirst()?.let { now - it > maxFlappingWindowMs } == true)) {
            transitionTimestamps.pollFirst()
        }

        // Rule 1: Rapid Network Flapping / Switching
        if (transitionTimestamps.size >= maxFlappingCount) {
            detectedThreats.add(
                ThreatItem(
                    threatId = "THREAT_NET_FLAP_${now}",
                    category = EventCategory.NETWORK_CHANGED,
                    severity = SecuritySeverity.HIGH,
                    title = "Rapid Network Flapping Detected",
                    description = "Detected ${transitionTimestamps.size} network transitions within ${maxFlappingWindowMs / 1000} seconds. This can indicate signal jamming, rogue AP de-authentication attacks, or unstable network routing.",
                    evidence = "Transitions in window: ${transitionTimestamps.size}. Current interface: ${newState.interfaceName ?: "N/A"}",
                    recommendation = "Disconnect and verify if nearby Wi-Fi APs are stable. Avoid transmitting credentials during unstable link states."
                )
            )
        }

        // Rule 2: Open / Unencrypted Wi-Fi
        if (newState.isConnected && newState.transportType == NetworkTransportType.WIFI) {
            val isExplicitlyOpen = newState.wifiSecurityType?.contains("OPEN", ignoreCase = true) == true ||
                    newState.wifiSecurityType?.contains("NONE", ignoreCase = true) == true
            if (isExplicitlyOpen) {
                detectedThreats.add(
                    ThreatItem(
                        threatId = "THREAT_OPEN_WIFI_${now}",
                        category = EventCategory.THREAT_DETECTED,
                        severity = SecuritySeverity.HIGH,
                        title = "Unencrypted Open Wi-Fi Network",
                        description = "Connected to an unsecured Wi-Fi network without link-layer encryption (WPA2/WPA3). All wireless packets can be passively captured by nearby adversaries.",
                        evidence = "SSID: ${newState.wifiSsid ?: "Connected Wi-Fi"}, Security Type: ${newState.wifiSecurityType ?: "OPEN"}",
                        recommendation = "Activate a VPN immediately or disconnect from this open Wi-Fi network."
                    )
                )
            }
        }

        // Rule 3: Captive Portal Interception
        if (newState.isConnected && newState.isCaptivePortal) {
            detectedThreats.add(
                ThreatItem(
                    threatId = "THREAT_CAPTIVE_PORTAL_${now}",
                    category = EventCategory.SUSPICIOUS_CONFIG,
                    severity = SecuritySeverity.MEDIUM,
                    title = "Captive Portal Interception Detected",
                    description = "HTTP traffic is currently being intercepted and redirected by a local gateway gateway/hotspot portal.",
                    evidence = "NET_CAPABILITY_CAPTIVE_PORTAL is flagged by Android ConnectivityManager. Validated: ${newState.isValidated}",
                    recommendation = "Ensure the login portal belongs to the legitimate venue before submitting credentials. Use HTTPS only."
                )
            )
        }

        // Rule 4: Unvalidated Network (No Real Internet Reachability)
        if (newState.isConnected && !newState.isValidated && !newState.isCaptivePortal) {
            detectedThreats.add(
                ThreatItem(
                    threatId = "THREAT_UNVALIDATED_NET_${now}",
                    category = EventCategory.SECURITY_CHECK,
                    severity = SecuritySeverity.LOW,
                    title = "Network Lacks Validated Internet Reachability",
                    description = "The device is associated with a network interface, but Android has not validated outbound internet connectivity.",
                    evidence = "NET_CAPABILITY_VALIDATED is false. Gateway: ${newState.gateway ?: "Unknown"}",
                    recommendation = "Check router configuration or authentication status. The network may be an isolated honeypot or intranet."
                )
            )
        }

        // Rule 5: DNS Anomalous Change during active session
        if (oldState != null && oldState.isConnected && newState.isConnected &&
            oldState.transportType == newState.transportType &&
            oldState.interfaceName == newState.interfaceName
        ) {
            val oldDns = oldState.dnsServers.sorted()
            val newDns = newState.dnsServers.sorted()
            if (oldDns.isNotEmpty() && newDns.isNotEmpty() && oldDns != newDns) {
                detectedThreats.add(
                    ThreatItem(
                        threatId = "THREAT_DNS_CHANGE_${now}",
                        category = EventCategory.DNS_CHANGED,
                        severity = SecuritySeverity.HIGH,
                        title = "Unexpected DNS Resolver Shift",
                        description = "DNS servers changed on the active network interface without a network reconnect. This may indicate local DNS hijacking or rogue DHCP push.",
                        evidence = "Previous DNS: ${oldDns.joinToString(", ")}, Current DNS: ${newDns.joinToString(", ")}",
                        recommendation = "Inspect router DNS settings. Enable Android Private DNS (DNS over TLS) to enforce cryptographic resolver verification."
                    )
                )
            }
        }

        // Rule 6: Unsolicited HTTP Proxy Configuration
        if (newState.isConnected && !newState.httpProxy.isNullOrBlank()) {
            detectedThreats.add(
                ThreatItem(
                    threatId = "THREAT_HTTP_PROXY_${now}",
                    category = EventCategory.SUSPICIOUS_CONFIG,
                    severity = SecuritySeverity.HIGH,
                    title = "HTTP Proxy Enforced on Network Link",
                    description = "An HTTP proxy server has been designated on this network link. Outbound HTTP requests will route through this proxy host.",
                    evidence = "Proxy Host: ${newState.httpProxy}",
                    recommendation = "Verify if this proxy is mandated by your enterprise. Avoid accessing unencrypted services."
                )
            )
        }

        // Rule 7: Unexpected VPN Drop
        if (oldState != null && oldState.isVpnActive && !newState.isVpnActive && newState.isConnected) {
            detectedThreats.add(
                ThreatItem(
                    threatId = "THREAT_VPN_DROP_${now}",
                    category = EventCategory.THREAT_DETECTED,
                    severity = SecuritySeverity.HIGH,
                    title = "VPN Protection Dropped",
                    description = "The encrypted VPN tunnel disconnected while the physical network link remained active. Device traffic is now exposed to the local gateway.",
                    evidence = "Previous VPN: Active, Current VPN: Inactive. Active Transport: ${newState.transportType.displayName}",
                    recommendation = "Enable 'Always-on VPN' and 'Block connections without VPN' in Android system network settings."
                )
            )
        }

        // Update previous state
        previousState = newState
        return detectedThreats
    }

    fun reset() {
        previousState = null
        transitionTimestamps.clear()
    }
}
