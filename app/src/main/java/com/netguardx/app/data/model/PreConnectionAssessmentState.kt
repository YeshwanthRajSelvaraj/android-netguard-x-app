package com.netguardx.app.data.model

enum class PreConnectionRiskLevel {
    NO_KNOWN_THREAT,
    CAUTION,
    HIGH_RISK,
    INSUFFICIENT_INFO,
    SCAN_FAILED;

    val displayName: String
        get() = when (this) {
            NO_KNOWN_THREAT -> "No Known Threat Detected"
            CAUTION -> "Caution"
            HIGH_RISK -> "High Risk"
            INSUFFICIENT_INFO -> "Insufficient Information"
            SCAN_FAILED -> "Scan Failed"
        }
}

enum class AssessmentNetworkType {
    WIFI,
    MOBILE;

    val displayName: String
        get() = when (this) {
            WIFI -> "Wi-Fi Network"
            MOBILE -> "Mobile Network"
        }
}

enum class SecurityProtocol(val displayName: String, val isEncrypted: Boolean, val isSecureStandard: Boolean) {
    OPEN("Open / Unencrypted", false, false),
    WEP("WEP (Obsolete / Broken)", true, false),
    WPA("WPA (Deprecated TKIP)", true, false),
    WPA2_PSK("WPA2-PSK (AES/CCMP)", true, true),
    WPA3_SAE("WPA3-SAE (Protected Management Frames)", true, true),
    WPA2_WPA3_HYBRID("WPA2/WPA3 Mixed Mode", true, true),
    ENTERPRISE("WPA2/WPA3 Enterprise (802.1X EAP)", true, true),
    UNKNOWN("Unknown / Undetected Protocol", false, false)
}

data class PreConnectionEvidence(
    val name: String,
    val value: String,
    val isPreConnectionAvailable: Boolean,
    val isVerified: Boolean,
    val notes: String
)

data class PreConnectionAssessmentResult(
    val networkIdentifier: String = "Unknown",
    val networkType: AssessmentNetworkType = AssessmentNetworkType.WIFI,
    val scanTimestamp: Long = System.currentTimeMillis(),
    val status: PreConnectionRiskLevel = PreConnectionRiskLevel.INSUFFICIENT_INFO,
    val riskLevelDisplay: String = status.displayName,
    val evidenceExamined: List<PreConnectionEvidence> = emptyList(),
    val findings: List<String> = emptyList(),
    val confidence: String = "Moderate",
    val limitations: List<String> = emptyList(),
    val recommendedAction: String = "Verify network provider before entering sensitive data.",
    val preConnectionScore: Int = 50
)

data class NearbyWifiBeacon(
    val ssid: String,
    val bssid: String,
    val capabilities: String,
    val protocol: SecurityProtocol,
    val levelRssi: Int,
    val frequencyMhz: Int,
    val isNewComparedToPreviousScan: Boolean = false,
    val isSimulated: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
) {
    val is5Ghz: Boolean get() = frequencyMhz > 3000
    val isEncrypted: Boolean get() = protocol != SecurityProtocol.OPEN
    val securityTypeDisplay: String get() = protocol.displayName

    val channel: Int get() = when {
        frequencyMhz in 2412..2484 -> if (frequencyMhz == 2484) 14 else (frequencyMhz - 2407) / 5
        frequencyMhz in 5170..5825 -> (frequencyMhz - 5000) / 5
        frequencyMhz in 5925..7125 -> (frequencyMhz - 5940) / 5 + 1
        else -> 0
    }

    val signalPercentage: Int get() = when {
        levelRssi >= -50 -> 100
        levelRssi <= -100 -> 0
        else -> 2 * (levelRssi + 100)
    }
}

fun parseCapabilities(capabilities: String): SecurityProtocol {
    val capUpper = capabilities.uppercase()
    return when {
        capUpper.contains("WPA2") && (capUpper.contains("WPA3") || capUpper.contains("SAE")) -> SecurityProtocol.WPA2_WPA3_HYBRID
        capUpper.contains("SAE") || capUpper.contains("WPA3") -> SecurityProtocol.WPA3_SAE
        capUpper.contains("EAP") -> SecurityProtocol.ENTERPRISE
        capUpper.contains("WPA2") -> SecurityProtocol.WPA2_PSK
        capUpper.contains("WPA") -> SecurityProtocol.WPA
        capUpper.contains("WEP") -> SecurityProtocol.WEP
        capUpper.contains("PSK") -> SecurityProtocol.WPA2_PSK
        else -> SecurityProtocol.OPEN
    }
}
