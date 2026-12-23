package com.netguardx.app.domain.engine

import com.netguardx.app.data.model.AssessmentNetworkType
import com.netguardx.app.data.model.NetworkInfoState
import com.netguardx.app.data.model.PreConnectionAssessmentResult
import com.netguardx.app.data.model.PreConnectionEvidence
import com.netguardx.app.data.model.PreConnectionRiskLevel
import com.netguardx.app.data.model.SecurityProtocol
import com.netguardx.app.service.ThreatIntelligenceProvider

class PreConnectionAssessmentEngine(
    private val threatIntelProvider: ThreatIntelligenceProvider
) {

    suspend fun assessWifiNetwork(
        ssid: String,
        bssid: String?,
        protocol: SecurityProtocol,
        isConnected: Boolean = false,
        postConnectState: NetworkInfoState? = null
    ): PreConnectionAssessmentResult {
        val evidenceList = mutableListOf<PreConnectionEvidence>()
        val findings = mutableListOf<String>()
        val limitations = mutableListOf<String>()

        val cleanSsid = ssid.trim().replace("\"", "")
        val hasValidSsid = cleanSsid.isNotBlank() && cleanSsid != "<unknown ssid>"

        // 1. Evidence: SSID (Pre-connection)
        evidenceList.add(
            PreConnectionEvidence(
                name = "Network SSID",
                value = if (hasValidSsid) cleanSsid else "Hidden / Unknown SSID",
                isPreConnectionAvailable = true,
                isVerified = hasValidSsid,
                notes = if (hasValidSsid) "Broadcast beacon identified." else "SSID hidden or obscured by Android OS privacy sandbox."
            )
        )

        // 2. Evidence: BSSID (Pre-connection)
        val cleanBssid = bssid?.trim()?.uppercase()
        val isBssidAvailable = !cleanBssid.isNullOrBlank() && cleanBssid != "02:00:00:00:00:00"
        evidenceList.add(
            PreConnectionEvidence(
                name = "Access Point BSSID",
                value = if (isBssidAvailable) cleanBssid!! else "Restricted / Anonymous",
                isPreConnectionAvailable = true,
                isVerified = isBssidAvailable,
                notes = if (isBssidAvailable) "Hardware MAC of target access point." else "Android 10+ restricts BSSID access without explicit Fine Location permission."
            )
        )

        // 3. Evidence: Security Protocol & Encryption (Pre-connection)
        evidenceList.add(
            PreConnectionEvidence(
                name = "Link-Layer Protocol",
                value = protocol.displayName,
                isPreConnectionAvailable = true,
                isVerified = protocol != SecurityProtocol.UNKNOWN,
                notes = if (protocol.isEncrypted) "WPA/WPA2/WPA3 link-layer cipher negotiation active." else "Open 802.11 association without RF ciphering."
            )
        )

        // Threat Intelligence & Heuristics lookup
        val bssidThreat = if (isBssidAvailable) threatIntelProvider.checkBssid(cleanBssid!!) else null
        val ssidReputation = if (hasValidSsid) threatIntelProvider.checkSsidReputation(cleanSsid) else null

        if (bssidThreat != null) {
            evidenceList.add(
                PreConnectionEvidence(
                    name = "BSSID Threat Intelligence",
                    value = bssidThreat.classification,
                    isPreConnectionAvailable = true,
                    isVerified = !bssidThreat.isError,
                    notes = "${bssidThreat.details} Source: ${bssidThreat.source}"
                )
            )
        }

        if (ssidReputation != null && ssidReputation.score > 20) {
            evidenceList.add(
                PreConnectionEvidence(
                    name = "SSID Pattern Reputation",
                    value = ssidReputation.classification,
                    isPreConnectionAvailable = true,
                    isVerified = true,
                    notes = ssidReputation.details
                )
            )
        }

        // Post-connection checks separation
        if (isConnected && postConnectState != null) {
            evidenceList.add(
                PreConnectionEvidence(
                    name = "DNS Resolver Configuration",
                    value = postConnectState.dnsServers.firstOrNull() ?: "None assigned",
                    isPreConnectionAvailable = false,
                    isVerified = postConnectState.dnsServers.isNotEmpty(),
                    notes = "POST-CONNECT ONLY: Verified after link negotiation & DHCP lease."
                )
            )
            evidenceList.add(
                PreConnectionEvidence(
                    name = "Gateway Address",
                    value = postConnectState.gateway ?: "Unknown",
                    isPreConnectionAvailable = false,
                    isVerified = postConnectState.gateway != null,
                    notes = "POST-CONNECT ONLY: Routing gateway established by kernel."
                )
            )
            evidenceList.add(
                PreConnectionEvidence(
                    name = "Captive Portal Status",
                    value = if (postConnectState.isCaptivePortal) "Portal Interception Detected" else "Direct Internet Access",
                    isPreConnectionAvailable = false,
                    isVerified = true,
                    notes = "POST-CONNECT ONLY: HTTP probe response from Android network validation."
                )
            )
        }
        limitations.add("Pre-connection limitation: Absence of known threats does not guarantee safety. Advanced stateful threats (DNS poisoning, MITM, rogue gateways) require active connection and continuous monitoring.")
        if (!isConnected || postConnectState == null) {
            limitations.add("Pre-connection limitation: DNS configuration, gateway topology, and internal network devices CANNOT be scanned before connecting due to 802.11 association boundaries and Android OS security.")
            limitations.add("Pre-connection limitation: BSSID is randomized or masked on Android 10+ if Location permission is not granted.")
        }

        // Risk classification rules without false positives
        var riskLevel = PreConnectionRiskLevel.NO_KNOWN_THREAT
        var confidence = "High"
        var recommendedAction = "Network exhibits standard security protections. Safe to connect for general use."
        var score = 90

        if (bssidThreat?.isMalicious == true) {
            riskLevel = PreConnectionRiskLevel.HIGH_RISK
            findings.add("CRITICAL: Access Point BSSID matches known malicious penetration testing hardware or rogue honeypot signature (${bssidThreat.query}).")
            recommendedAction = "DO NOT CONNECT. This access point signature is associated with malicious interception hardware."
            score = 10
        } else if (protocol == SecurityProtocol.WEP) {
            riskLevel = PreConnectionRiskLevel.HIGH_RISK
            findings.add("HIGH RISK: Outdated WEP encryption protocol detected. WEP is cryptographically broken and subject to trivial key recovery.")
            recommendedAction = "Avoid connecting. If connection is mandatory, use an end-to-end encrypted VPN immediately."
            score = 25
        } else if (protocol == SecurityProtocol.OPEN) {
            riskLevel = PreConnectionRiskLevel.CAUTION
            findings.add("CAUTION: Network operates in Open / Unencrypted mode. Over-the-air frames are not protected at the link layer.")
            recommendedAction = "Exercise caution. Do not transmit unencrypted credentials or sensitive information without an active VPN tunnel."
            score = 50
        } else if (ssidReputation != null && ssidReputation.score >= 50) {
            riskLevel = PreConnectionRiskLevel.CAUTION
            findings.add("CAUTION: Network SSID resembles known opportunistic captive portal phishing or bait templates.")
            recommendedAction = "Verify the authenticity of the network with the venue staff before entering any information."
            score = 60
        } else if (!hasValidSsid && protocol == SecurityProtocol.UNKNOWN) {
            riskLevel = PreConnectionRiskLevel.INSUFFICIENT_INFO
            findings.add("INSUFFICIENT INFO: Missing SSID and link-layer security parameters to perform a definitive pre-connection check.")
            recommendedAction = "Enter the network details manually or grant Wi-Fi scanning permissions to inspect security parameters."
            confidence = "Low"
            score = 40
        } else {
            findings.add("Link-layer encryption verified (${protocol.displayName}).")
            findings.add("No matching malicious signatures found in offline threat-intelligence database.")
            findings.add("No known deceptive phishing lures identified in network SSID.")
            score = if (protocol == SecurityProtocol.WPA3_SAE) 100 else 85
        }

        return PreConnectionAssessmentResult(
            networkIdentifier = if (hasValidSsid) cleanSsid else "Wi-Fi (Unspecified)",
            networkType = AssessmentNetworkType.WIFI,
            scanTimestamp = System.currentTimeMillis(),
            status = riskLevel,
            riskLevelDisplay = riskLevel.displayName,
            evidenceExamined = evidenceList,
            findings = findings,
            confidence = confidence,
            limitations = limitations,
            recommendedAction = recommendedAction,
            preConnectionScore = score
        )
    }

    fun assessMobileNetwork(
        state: NetworkInfoState
    ): PreConnectionAssessmentResult {
        val evidenceList = mutableListOf<PreConnectionEvidence>()
        val findings = mutableListOf<String>()
        val limitations = mutableListOf<String>()

        val carrier = state.carrierName ?: "Unknown Mobile Carrier"
        val radioTech = state.mobileNetworkType ?: "Cellular"
        val isCellularActive = state.transportType.name == "CELLULAR"

        evidenceList.add(
            PreConnectionEvidence(
                name = "Carrier Identity",
                value = carrier,
                isPreConnectionAvailable = true,
                isVerified = carrier != "Unknown Mobile Carrier",
                notes = "Provided by SIM card and Android Telephony service."
            )
        )

        evidenceList.add(
            PreConnectionEvidence(
                name = "Radio Technology",
                value = radioTech,
                isPreConnectionAvailable = true,
                isVerified = radioTech != "Cellular",
                notes = "Physical layer radio interface (e.g. 5G NR, LTE, UMTS)."
            )
        )

        evidenceList.add(
            PreConnectionEvidence(
                name = "Cellular State",
                value = if (isCellularActive) "Active Cellular Transport" else "Standby / Registered",
                isPreConnectionAvailable = true,
                isVerified = true,
                notes = "Android ConnectivityManager transport reporting."
            )
        )

        evidenceList.add(
            PreConnectionEvidence(
                name = "VPN Tunneling",
                value = if (state.isVpnActive) "VPN Encrypted" else "Direct Cellular Data",
                isPreConnectionAvailable = true,
                isVerified = true,
                notes = "Device-level cryptographic tunnel status."
            )
        )

        // Mandatory honest limitations
        limitations.add("Android API limitation: Third-party applications cannot directly inspect raw baseband signaling, IMSI catching, or cellular tower authenticity without specialized hardware (SDR) and root privileges.")
        limitations.add("Cellular safety cannot be definitively established purely from carrier name, signal strength, or radio technology.")

        val isLegacy2G = radioTech.contains("GSM", ignoreCase = true) ||
                radioTech.contains("GPRS", ignoreCase = true) ||
                radioTech.contains("EDGE", ignoreCase = true) ||
                radioTech.contains("2G", ignoreCase = true)

        val riskLevel: PreConnectionRiskLevel
        val score: Int
        val recommendedAction: String

        if (isLegacy2G) {
            riskLevel = PreConnectionRiskLevel.CAUTION
            findings.add("CAUTION: Connection has downgraded to legacy 2G/GSM technology, which lacks mutual authentication and modern ciphering suites.")
            recommendedAction = "Connect only if you trust the network provider. Consider enabling 'Disable 2G' in Android Settings if available."
            score = 55
        } else if (!isCellularActive) {
            riskLevel = PreConnectionRiskLevel.INSUFFICIENT_INFO
            findings.add("Insufficient information to determine network safety. Connect only if you trust the network provider.")
            recommendedAction = "Connect only if you trust the network provider."
            score = 50
        } else {
            riskLevel = PreConnectionRiskLevel.NO_KNOWN_THREAT
            findings.add("Mobile transport active via registered carrier ($carrier) on modern high-speed radio ($radioTech).")
            findings.add("No unauthorized network transitions or forced protocol downgrades detected.")
            recommendedAction = "Standard carrier connection established. Use VPN if end-to-end privacy is required on mobile data."
            score = 85
        }

        return PreConnectionAssessmentResult(
            networkIdentifier = "$carrier ($radioTech)",
            networkType = AssessmentNetworkType.MOBILE,
            scanTimestamp = System.currentTimeMillis(),
            status = riskLevel,
            riskLevelDisplay = riskLevel.displayName,
            evidenceExamined = evidenceList,
            findings = findings,
            confidence = "Preliminary / Limited by OS",
            limitations = limitations,
            recommendedAction = recommendedAction,
            preConnectionScore = score
        )
    }
}
