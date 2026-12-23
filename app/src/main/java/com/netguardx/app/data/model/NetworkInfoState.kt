package com.netguardx.app.data.model

enum class NetworkTransportType {
    WIFI,
    CELLULAR,
    ETHERNET,
    VPN,
    NONE,
    UNKNOWN;

    val displayName: String
        get() = when (this) {
            WIFI -> "Wi-Fi"
            CELLULAR -> "Mobile Data"
            ETHERNET -> "Ethernet"
            VPN -> "VPN Tunnel"
            NONE -> "No Connection"
            UNKNOWN -> "Unknown"
        }
}

enum class SecuritySeverity {
    INFO,
    LOW,
    MEDIUM,
    HIGH,
    CRITICAL
}

enum class EventCategory {
    NETWORK_CHANGED,
    DNS_CHANGED,
    CAPABILITY_CHANGED,
    SUSPICIOUS_CONFIG,
    SECURITY_CHECK,
    THREAT_DETECTED,
    TRAFFIC_ALERT
}

data class NetworkInfoState(
    val transportType: NetworkTransportType = NetworkTransportType.NONE,
    val isConnected: Boolean = false,
    val isValidated: Boolean = false,
    val isMetered: Boolean = true,
    val isCaptivePortal: Boolean = false,
    val isVpnActive: Boolean = false,
    val interfaceName: String? = null,
    val localIpv4: String? = null,
    val localIpv6: String? = null,
    val gateway: String? = null,
    val dnsServers: List<String> = emptyList(),
    val isPrivateDnsActive: Boolean = false,
    val privateDnsServerName: String? = null,
    val httpProxy: String? = null,
    val wifiSsid: String? = null,
    val wifiBssid: String? = null,
    val wifiRssi: Int? = null,
    val wifiSignalLevel: Int? = null,
    val wifiFrequency: Int? = null,
    val wifiLinkSpeedMbps: Int? = null,
    val wifiSecurityType: String? = null,
    val carrierName: String? = null,
    val mobileNetworkType: String? = null,
    val rxTotalBytes: Long = 0L,
    val txTotalBytes: Long = 0L,
    val rxSpeedBytesPerSec: Long = 0L,
    val txSpeedBytesPerSec: Long = 0L,
    val lastUpdated: Long = System.currentTimeMillis()
)
