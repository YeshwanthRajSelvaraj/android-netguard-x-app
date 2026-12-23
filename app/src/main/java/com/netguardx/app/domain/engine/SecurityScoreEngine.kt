package com.netguardx.app.domain.engine

import com.netguardx.app.data.model.CheckStatus
import com.netguardx.app.data.model.NetworkInfoState
import com.netguardx.app.data.model.NetworkTransportType
import com.netguardx.app.data.model.OverallSecurityStatus
import com.netguardx.app.data.model.SecurityCheckItem
import com.netguardx.app.data.model.SecurityScoreResult

class SecurityScoreEngine {

    fun calculateScore(state: NetworkInfoState, isFlappingDetected: Boolean = false): SecurityScoreResult {
        if (!state.isConnected || state.transportType == NetworkTransportType.NONE) {
            return SecurityScoreResult(
                totalScore = 0,
                status = OverallSecurityStatus.HIGH_RISK,
                wifiScore = 0,
                internetValidationScore = 0,
                dnsSecurityScore = 0,
                vpnProtectionScore = 0,
                stabilityScore = 0,
                configScore = 0,
                checks = listOf(
                    SecurityCheckItem(
                        id = "NO_NETWORK",
                        category = "Connectivity",
                        title = "Network Disconnected",
                        scoreEarned = 0,
                        maxScore = 100,
                        status = CheckStatus.FAIL,
                        explanation = "No active network transport is currently connected to the device.",
                        technicalDetail = "ConnectivityManager reports no active default network."
                    )
                ),
                deductions = listOf("Device is disconnected from all network interfaces (-100 pts)")
            )
        }

        val checks = mutableListOf<SecurityCheckItem>()
        val deductions = mutableListOf<String>()

        // 1. Wi-Fi / Physical Transport Security (Max 20 pts)
        val maxWifiScore = 20
        var wifiScore = 20
        when (state.transportType) {
            NetworkTransportType.WIFI -> {
                val isExplicitOpen = state.wifiSecurityType?.contains("OPEN", ignoreCase = true) == true ||
                        state.wifiSecurityType?.contains("NONE", ignoreCase = true) == true
                if (isExplicitOpen) {
                    wifiScore = 0
                    deductions.add("Open Wi-Fi network with no WPA encryption detected (-20 pts)")
                    checks.add(
                        SecurityCheckItem(
                            id = "WIFI_OPEN",
                            category = "Wi-Fi Security",
                            title = "Unencrypted Open Wi-Fi",
                            scoreEarned = 0,
                            maxScore = maxWifiScore,
                            status = CheckStatus.FAIL,
                            explanation = "This wireless network does not require a password and transmits data unencrypted over the air.",
                            technicalDetail = "Security standard: ${state.wifiSecurityType ?: "OPEN"}"
                        )
                    )
                } else {
                    // WPA2 / WPA3 or standard protected network
                    val secName = state.wifiSecurityType ?: "WPA2/WPA3 Protected"
                    checks.add(
                        SecurityCheckItem(
                            id = "WIFI_ENCRYPTED",
                            category = "Wi-Fi Security",
                            title = "Link-Layer Encryption Active",
                            scoreEarned = 20,
                            maxScore = maxWifiScore,
                            status = CheckStatus.PASS,
                            explanation = "Wi-Fi frames are encrypted at the 802.11 link layer against passive RF sniffing.",
                            technicalDetail = "Protected network: $secName, Link Speed: ${state.wifiLinkSpeedMbps ?: 0} Mbps"
                        )
                    )
                }
            }
            NetworkTransportType.CELLULAR -> {
                // Cellular protocols have carrier-level baseband encryption (LTE/5G)
                checks.add(
                    SecurityCheckItem(
                        id = "CELLULAR_ENCRYPTED",
                        category = "Transport Security",
                        title = "Cellular Baseband Encryption",
                        scoreEarned = 20,
                        maxScore = maxWifiScore,
                        status = CheckStatus.PASS,
                        explanation = "Mobile data operates with 3GPP carrier-grade radio interface encryption.",
                        technicalDetail = "Carrier: ${state.carrierName ?: "Cellular"}, Type: ${state.mobileNetworkType ?: "Mobile Data"}"
                    )
                )
            }
            else -> {
                checks.add(
                    SecurityCheckItem(
                        id = "TRANSPORT_WIRED",
                        category = "Transport Security",
                        title = "${state.transportType.displayName} Physical Layer",
                        scoreEarned = 20,
                        maxScore = maxWifiScore,
                        status = CheckStatus.PASS,
                        explanation = "Physical transport connected without exposed broadcast radio interface.",
                        technicalDetail = "Interface: ${state.interfaceName ?: "Unknown"}"
                    )
                )
            }
        }

        // 2. Internet Validation & Gateway Routing (Max 20 pts)
        val maxValidationScore = 20
        var validationScore = 20
        if (state.isCaptivePortal) {
            validationScore = 5
            deductions.add("Captive Portal is intercepting HTTP/DNS traffic (-15 pts)")
            checks.add(
                SecurityCheckItem(
                    id = "CAPTIVE_PORTAL",
                    category = "Internet Validation",
                    title = "Captive Portal Interception",
                    scoreEarned = 5,
                    maxScore = maxValidationScore,
                    status = CheckStatus.FAIL,
                    explanation = "A local captive portal gateway is actively intercepting and redirecting requests.",
                    technicalDetail = "ConnectivityManager flagged NET_CAPABILITY_CAPTIVE_PORTAL."
                )
            )
        } else if (!state.isValidated) {
            validationScore = 10
            deductions.add("Network failed Android outbound internet reachability validation (-10 pts)")
            checks.add(
                SecurityCheckItem(
                    id = "NET_NOT_VALIDATED",
                    category = "Internet Validation",
                    title = "Unvalidated Internet Access",
                    scoreEarned = 10,
                    maxScore = maxValidationScore,
                    status = CheckStatus.WARNING,
                    explanation = "Device is associated with the router but OS validation has not confirmed verified internet reachability.",
                    technicalDetail = "NET_CAPABILITY_VALIDATED is false. Gateway: ${state.gateway ?: "N/A"}"
                )
            )
        } else {
            checks.add(
                SecurityCheckItem(
                    id = "NET_VALIDATED",
                    category = "Internet Validation",
                    title = "Verified Internet Reachability",
                    scoreEarned = 20,
                    maxScore = maxValidationScore,
                    status = CheckStatus.PASS,
                    explanation = "Android system probes successfully verified outbound end-to-end internet connectivity.",
                    technicalDetail = "Gateway: ${state.gateway ?: "N/A"}, OS validation test succeeded."
                )
            )
        }

        // 3. DNS Security & Resolver Integrity (Max 20 pts)
        val maxDnsScore = 20
        var dnsScore = 20
        if (state.dnsServers.isEmpty()) {
            dnsScore = 8
            deductions.add("No DNS servers assigned by network DHCP (-12 pts)")
            checks.add(
                SecurityCheckItem(
                    id = "DNS_NONE",
                    category = "DNS Security",
                    title = "Missing DNS Configuration",
                    scoreEarned = 8,
                    maxScore = maxDnsScore,
                    status = CheckStatus.WARNING,
                    explanation = "No DNS servers were announced via DHCP or IPv6 Router Advertisements.",
                    technicalDetail = "LinkProperties dnsServers list is empty."
                )
            )
        } else if (state.isPrivateDnsActive) {
            checks.add(
                SecurityCheckItem(
                    id = "DNS_PRIVATE_ENCRYPTED",
                    category = "DNS Security",
                    title = "Encrypted Private DNS (DoT) Active",
                    scoreEarned = 20,
                    maxScore = maxDnsScore,
                    status = CheckStatus.PASS,
                    explanation = "DNS lookups are encrypted using DNS-over-TLS (DoT) with authenticated TLS certificates.",
                    technicalDetail = "Private DNS Server: ${state.privateDnsServerName ?: "Enforced by Android OS"}"
                )
            )
        } else {
            // Plaintext DNS on port 53
            val isKnownPublicSecure = state.dnsServers.any {
                it.startsWith("1.1.1.") || it.startsWith("1.0.0.") ||
                        it.startsWith("8.8.8.") || it.startsWith("8.8.4.") ||
                        it.startsWith("9.9.9.") || it.startsWith("149.112.112.") ||
                        it.contains("2606:4700") || it.contains("2001:4860")
            }
            if (isKnownPublicSecure) {
                dnsScore = 18
                checks.add(
                    SecurityCheckItem(
                        id = "DNS_KNOWN_PUBLIC",
                        category = "DNS Security",
                        title = "Well-Known Public DNS Resolvers",
                        scoreEarned = 18,
                        maxScore = maxDnsScore,
                        status = CheckStatus.PASS,
                        explanation = "Resolvers belong to established high-reputation DNS providers (e.g. Cloudflare, Google, Quad9).",
                        technicalDetail = "DNS Resolvers: ${state.dnsServers.joinToString(", ")}"
                    )
                )
            } else {
                dnsScore = 14
                deductions.add("Using unencrypted local ISP/router DNS without Private DNS (-6 pts)")
                checks.add(
                    SecurityCheckItem(
                        id = "DNS_LOCAL_PLAINTEXT",
                        category = "DNS Security",
                        title = "Unencrypted Local DNS Resolvers",
                        scoreEarned = 14,
                        maxScore = maxDnsScore,
                        status = CheckStatus.WARNING,
                        explanation = "Queries are sent in plaintext UDP/53 and subject to local ISP or LAN eavesdropping/manipulation.",
                        technicalDetail = "Resolvers: ${state.dnsServers.joinToString(", ")}"
                    )
                )
            }
        }

        // 4. VPN Protection & Tunneling (Max 15 pts)
        val maxVpnScore = 15
        var vpnScore = 15
        if (state.isVpnActive) {
            checks.add(
                SecurityCheckItem(
                    id = "VPN_PROTECTION_ON",
                    category = "VPN Protection",
                    title = "Encrypted VPN Tunnel Active",
                    scoreEarned = 15,
                    maxScore = maxVpnScore,
                    status = CheckStatus.PASS,
                    explanation = "An encrypted VPN virtual interface encapsulates and shields all device IP traffic.",
                    technicalDetail = "TRANSPORT_VPN flag detected in NetworkCapabilities."
                )
            )
        } else {
            // If connected to cellular, VPN is recommended but not high risk; if on open Wi-Fi it is high risk.
            if (state.transportType == NetworkTransportType.WIFI && (state.wifiSecurityType?.contains("OPEN") == true)) {
                vpnScore = 0
                deductions.add("No VPN protection while on unencrypted public Wi-Fi (-15 pts)")
                checks.add(
                    SecurityCheckItem(
                        id = "VPN_NEEDED_CRITICAL",
                        category = "VPN Protection",
                        title = "No VPN on Open Wi-Fi",
                        scoreEarned = 0,
                        maxScore = maxVpnScore,
                        status = CheckStatus.FAIL,
                        explanation = "You are on an open Wi-Fi without VPN encryption. All unencrypted protocol metadata is exposed.",
                        technicalDetail = "VPN absent on open 802.11 association."
                    )
                )
            } else {
                vpnScore = 10
                deductions.add("No active VPN tunnel (-5 pts)")
                checks.add(
                    SecurityCheckItem(
                        id = "VPN_RECOMMENDED",
                        category = "VPN Protection",
                        title = "No Active VPN Tunnel",
                        scoreEarned = 10,
                        maxScore = maxVpnScore,
                        status = CheckStatus.WARNING,
                        explanation = "Device traffic travels directly via the ISP without an encrypted overlay tunnel.",
                        technicalDetail = "TRANSPORT_VPN is not set."
                    )
                )
            }
        }

        // 5. Network Stability & Interface State (Max 15 pts)
        val maxStabilityScore = 15
        var stabilityScore = 15
        if (isFlappingDetected) {
            stabilityScore = 5
            deductions.add("Unusual network flapping and rapid switching detected (-10 pts)")
            checks.add(
                SecurityCheckItem(
                    id = "NET_FLAPPING",
                    category = "Network Stability",
                    title = "Rapid Network Flapping",
                    scoreEarned = 5,
                    maxScore = maxStabilityScore,
                    status = CheckStatus.FAIL,
                    explanation = "The connection is repeatedly disconnecting and reconnecting across interfaces.",
                    technicalDetail = "Multiple state transition callbacks within observation window."
                )
            )
        } else {
            checks.add(
                SecurityCheckItem(
                    id = "NET_STABLE",
                    category = "Network Stability",
                    title = "Stable Network Interface",
                    scoreEarned = 15,
                    maxScore = maxStabilityScore,
                    status = CheckStatus.PASS,
                    explanation = "Network link has maintained stable routing without anomalous transitions.",
                    technicalDetail = "Active interface: ${state.interfaceName ?: "wlan0/rmnet"}"
                )
            )
        }

        // 6. Network Configuration & Proxy Hygiene (Max 10 pts)
        val maxConfigScore = 10
        var configScore = 10
        if (!state.httpProxy.isNullOrBlank()) {
            configScore = 2
            deductions.add("Suspicious or unverified HTTP proxy enforced on network link (-8 pts)")
            checks.add(
                SecurityCheckItem(
                    id = "PROXY_DETECTED",
                    category = "Configuration Hygiene",
                    title = "HTTP Proxy Enforced",
                    scoreEarned = 2,
                    maxScore = maxConfigScore,
                    status = CheckStatus.WARNING,
                    explanation = "An HTTP proxy is intercepting outbound traffic for inspection or caching.",
                    technicalDetail = "Proxy: ${state.httpProxy}"
                )
            )
        } else {
            checks.add(
                SecurityCheckItem(
                    id = "PROXY_CLEAN",
                    category = "Configuration Hygiene",
                    title = "No Proxy Interception",
                    scoreEarned = 10,
                    maxScore = maxConfigScore,
                    status = CheckStatus.PASS,
                    explanation = "No HTTP proxy or middlebox has been declared on LinkProperties.",
                    technicalDetail = "LinkProperties.httpProxy is null."
                )
            )
        }

        val total = (wifiScore + validationScore + dnsScore + vpnScore + stabilityScore + configScore)
            .coerceIn(0, 100)

        val status = when {
            total >= 90 -> OverallSecurityStatus.SECURE
            total >= 70 -> OverallSecurityStatus.MODERATE_RISK
            else -> OverallSecurityStatus.HIGH_RISK
        }

        return SecurityScoreResult(
            totalScore = total,
            status = status,
            wifiScore = wifiScore,
            maxWifiScore = maxWifiScore,
            internetValidationScore = validationScore,
            maxInternetValidationScore = maxValidationScore,
            dnsSecurityScore = dnsScore,
            maxDnsSecurityScore = maxDnsScore,
            vpnProtectionScore = vpnScore,
            maxVpnProtectionScore = maxVpnScore,
            stabilityScore = stabilityScore,
            maxStabilityScore = maxStabilityScore,
            configScore = configScore,
            maxConfigScore = maxConfigScore,
            checks = checks,
            deductions = deductions,
            evaluatedAt = System.currentTimeMillis()
        )
    }
}
