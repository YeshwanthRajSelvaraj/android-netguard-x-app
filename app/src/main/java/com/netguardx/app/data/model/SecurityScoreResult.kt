package com.netguardx.app.data.model

enum class OverallSecurityStatus {
    SECURE,
    MODERATE_RISK,
    HIGH_RISK;

    val displayName: String
        get() = when (this) {
            SECURE -> "Secure"
            MODERATE_RISK -> "Moderate Risk"
            HIGH_RISK -> "High Risk"
        }
}

enum class CheckStatus {
    PASS,
    WARNING,
    FAIL
}

data class SecurityCheckItem(
    val id: String,
    val category: String,
    val title: String,
    val scoreEarned: Int,
    val maxScore: Int,
    val status: CheckStatus,
    val explanation: String,
    val technicalDetail: String
)

data class SecurityScoreResult(
    val totalScore: Int = 100,
    val status: OverallSecurityStatus = OverallSecurityStatus.SECURE,
    val wifiScore: Int = 20,
    val maxWifiScore: Int = 20,
    val internetValidationScore: Int = 20,
    val maxInternetValidationScore: Int = 20,
    val dnsSecurityScore: Int = 20,
    val maxDnsSecurityScore: Int = 20,
    val vpnProtectionScore: Int = 15,
    val maxVpnProtectionScore: Int = 15,
    val stabilityScore: Int = 15,
    val maxStabilityScore: Int = 15,
    val configScore: Int = 10,
    val maxConfigScore: Int = 10,
    val checks: List<SecurityCheckItem> = emptyList(),
    val deductions: List<String> = emptyList(),
    val evaluatedAt: Long = System.currentTimeMillis()
)
