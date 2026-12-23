package com.netguardx.app.service

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.netguardx.app.data.model.EventCategory
import com.netguardx.app.data.model.NetworkInfoState
import com.netguardx.app.data.model.NetworkTransportType
import com.netguardx.app.data.model.SecuritySeverity
import com.netguardx.app.data.model.ThreatItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress

class NetworkMonitor(
    private val context: Context,
    private val scope: CoroutineScope
) {

    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val wifiManager =
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    private val telephonyManager =
        context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager

    private val _networkState = MutableStateFlow(NetworkInfoState())
    val networkState: StateFlow<NetworkInfoState> = _networkState.asStateFlow()

    private val _realtimeEvents = MutableSharedFlow<ThreatItem>(extraBufferCapacity = 64)
    val realtimeEvents: SharedFlow<ThreatItem> = _realtimeEvents.asSharedFlow()

    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var isMonitoringActive = false

    fun startMonitoring() {
        if (isMonitoringActive) return
        isMonitoringActive = true

        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()

        networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                scope.launch(Dispatchers.IO) {
                    emitEvent(
                        category = EventCategory.NETWORK_CHANGED,
                        severity = SecuritySeverity.INFO,
                        title = "Network Connected",
                        description = "New network interface became active and reachable.",
                        evidence = "Network ID: $network",
                        recommendation = "Monitoring network security characteristics."
                    )
                    refreshNetworkState(network)
                }
            }

            override fun onLost(network: Network) {
                scope.launch(Dispatchers.IO) {
                    emitEvent(
                        category = EventCategory.NETWORK_CHANGED,
                        severity = SecuritySeverity.MEDIUM,
                        title = "Network Disconnected",
                        description = "Active network transport was lost.",
                        evidence = "Lost Network ID: $network",
                        recommendation = "Verify if network was disconnected intentionally or due to signal loss."
                    )
                    refreshNetworkState(null)
                }
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities
            ) {
                scope.launch(Dispatchers.IO) {
                    val isValidated = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                    val isCaptive = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL)
                    val wasValidated = _networkState.value.isValidated

                    if (isValidated && !wasValidated) {
                        emitEvent(
                            category = EventCategory.CAPABILITY_CHANGED,
                            severity = SecuritySeverity.INFO,
                            title = "Internet Validated",
                            description = "Outbound internet connectivity verified by Android system probes.",
                            evidence = "NET_CAPABILITY_VALIDATED = true",
                            recommendation = "Network link has full outbound reachability."
                        )
                    } else if (isCaptive) {
                        emitEvent(
                            category = EventCategory.SUSPICIOUS_CONFIG,
                            severity = SecuritySeverity.MEDIUM,
                            title = "Captive Portal Active",
                            description = "Network is intercepting web requests via captive portal login.",
                            evidence = "NET_CAPABILITY_CAPTIVE_PORTAL = true",
                            recommendation = "Complete official portal authentication or disconnect."
                        )
                    }
                    refreshNetworkState(network)
                }
            }

            override fun onLinkPropertiesChanged(
                network: Network,
                linkProperties: LinkProperties
            ) {
                scope.launch(Dispatchers.IO) {
                    val oldDns = _networkState.value.dnsServers
                    val newDns = linkProperties.dnsServers.map { it.hostAddress ?: it.toString() }
                    if (oldDns.isNotEmpty() && newDns.isNotEmpty() && oldDns != newDns) {
                        emitEvent(
                            category = EventCategory.DNS_CHANGED,
                            severity = SecuritySeverity.HIGH,
                            title = "DNS Configuration Changed",
                            description = "DNS resolver addresses changed dynamically on active link.",
                            evidence = "Old: ${oldDns.joinToString()}, New: ${newDns.joinToString()}",
                            recommendation = "Verify router or DHCP settings. Consider enabling Private DNS."
                        )
                    }
                    refreshNetworkState(network)
                }
            }
        }

        try {
            connectivityManager.registerDefaultNetworkCallback(networkCallback!!)
        } catch (e: Exception) {
            // Fallback for older configurations
            connectivityManager.registerNetworkCallback(request, networkCallback!!)
        }

        // Initial snapshot
        refreshNetworkState(connectivityManager.activeNetwork)
    }

    fun stopMonitoring() {
        if (!isMonitoringActive) return
        isMonitoringActive = false
        networkCallback?.let {
            try {
                connectivityManager.unregisterNetworkCallback(it)
            } catch (_: Exception) {}
        }
        networkCallback = null
    }

    fun refreshNetworkState(targetNetwork: Network? = connectivityManager.activeNetwork) {
        val network = targetNetwork ?: connectivityManager.activeNetwork
        if (network == null) {
            _networkState.value = NetworkInfoState(
                transportType = NetworkTransportType.NONE,
                isConnected = false,
                lastUpdated = System.currentTimeMillis()
            )
            return
        }

        val capabilities = connectivityManager.getNetworkCapabilities(network)
        val linkProperties = connectivityManager.getLinkProperties(network)

        val transport = when {
            capabilities == null -> NetworkTransportType.UNKNOWN
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkTransportType.WIFI
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkTransportType.CELLULAR
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkTransportType.ETHERNET
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> NetworkTransportType.VPN
            else -> NetworkTransportType.UNKNOWN
        }

        val isVpn = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true ||
                capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN) == false

        val isValidated = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
        val isMetered = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) == false
        val isCaptive = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL) == true

        var localIpv4: String? = null
        var localIpv6: String? = null
        linkProperties?.linkAddresses?.forEach { addr ->
            val address = addr.address
            if (address is Inet4Address && !address.isLoopbackAddress) {
                localIpv4 = address.hostAddress
            } else if (address is Inet6Address && !address.isLoopbackAddress && !address.isLinkLocalAddress) {
                localIpv6 = address.hostAddress
            }
        }

        var gateway: String? = null
        linkProperties?.routes?.forEach { route ->
            val gw = route.gateway
            if (gw != null && !gw.isAnyLocalAddress && gateway == null) {
                gateway = gw.hostAddress
            }
        }

        val dnsList = linkProperties?.dnsServers?.mapNotNull { it.hostAddress } ?: emptyList()
        val proxyStr = linkProperties?.httpProxy?.let { "${it.host}:${it.port}" }

        var isPrivateDns = false
        var privateDnsName: String? = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            isPrivateDns = linkProperties?.isPrivateDnsActive == true
            privateDnsName = linkProperties?.privateDnsServerName
        }

        // Wi-Fi Specific Legitimate Inspection
        var wifiSsid: String? = null
        var wifiBssid: String? = null
        var wifiRssi: Int? = null
        var wifiLevel: Int? = null
        var wifiFreq: Int? = null
        var wifiSpeed: Int? = null
        var wifiSec: String? = null

        if (transport == NetworkTransportType.WIFI && wifiManager != null) {
            val hasLocationPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

            try {
                @Suppress("DEPRECATION")
                val wifiInfo: WifiInfo? = wifiManager.connectionInfo
                if (wifiInfo != null) {
                    wifiRssi = wifiInfo.rssi
                    wifiLevel = WifiManager.calculateSignalLevel(wifiInfo.rssi, 5)
                    wifiFreq = wifiInfo.frequency
                    wifiSpeed = wifiInfo.linkSpeed

                    if (hasLocationPerm) {
                        val rawSsid = wifiInfo.ssid
                        wifiSsid = if (rawSsid != null && rawSsid != "<unknown ssid>") {
                            rawSsid.removeSurrounding("\"")
                        } else {
                            "Unavailable due to Android privacy restrictions"
                        }
                        val rawBssid = wifiInfo.bssid
                        wifiBssid = if (rawBssid != null && rawBssid != "02:00:00:00:00:00") {
                            rawBssid
                        } else {
                            "Unavailable due to Android privacy restrictions"
                        }
                    } else {
                        wifiSsid = "Unavailable due to Android privacy restrictions"
                        wifiBssid = "Unavailable due to Android privacy restrictions"
                    }

                    // Security standard estimation from modern WifiInfo / capabilities where supported
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val currentSecurity = wifiInfo.currentSecurityType
                        wifiSec = when (currentSecurity) {
                            WifiInfo.SECURITY_TYPE_OPEN -> "OPEN (Unencrypted)"
                            WifiInfo.SECURITY_TYPE_WEP -> "WEP (Vulnerable / Insecure)"
                            WifiInfo.SECURITY_TYPE_PSK -> "WPA2-PSK (Encrypted)"
                            WifiInfo.SECURITY_TYPE_SAE -> "WPA3-Personal (Highly Secure)"
                            WifiInfo.SECURITY_TYPE_EAP -> "WPA2/WPA3-Enterprise (Encrypted)"
                            WifiInfo.SECURITY_TYPE_OWE -> "Enhanced Open (OWE Encrypted)"
                            else -> "Protected Wi-Fi Network"
                        }
                    } else {
                        wifiSec = "Protected Wi-Fi Network"
                    }
                }
            } catch (_: Exception) {
                wifiSsid = "Unavailable due to Android privacy restrictions"
            }
        }

        // Cellular carrier info
        var carrierName: String? = null
        var mobileType: String? = null
        if (transport == NetworkTransportType.CELLULAR && telephonyManager != null) {
            carrierName = telephonyManager.networkOperatorName.ifBlank {
                telephonyManager.simOperatorName.ifBlank { "Mobile Carrier" }
            }
            mobileType = if (isMetered) "Cellular (Metered)" else "Cellular (Unmetered)"
        }

        _networkState.value = NetworkInfoState(
            transportType = transport,
            isConnected = true,
            isValidated = isValidated,
            isMetered = isMetered,
            isCaptivePortal = isCaptive,
            isVpnActive = isVpn,
            interfaceName = linkProperties?.interfaceName,
            localIpv4 = localIpv4,
            localIpv6 = localIpv6,
            gateway = gateway,
            dnsServers = dnsList,
            isPrivateDnsActive = isPrivateDns,
            privateDnsServerName = privateDnsName,
            httpProxy = proxyStr,
            wifiSsid = wifiSsid,
            wifiBssid = wifiBssid,
            wifiRssi = wifiRssi,
            wifiSignalLevel = wifiLevel,
            wifiFrequency = wifiFreq,
            wifiLinkSpeedMbps = wifiSpeed,
            wifiSecurityType = wifiSec,
            carrierName = carrierName,
            mobileNetworkType = mobileType,
            rxTotalBytes = _networkState.value.rxTotalBytes,
            txTotalBytes = _networkState.value.txTotalBytes,
            rxSpeedBytesPerSec = _networkState.value.rxSpeedBytesPerSec,
            txSpeedBytesPerSec = _networkState.value.txSpeedBytesPerSec,
            lastUpdated = System.currentTimeMillis()
        )
    }

    private suspend fun emitEvent(
        category: EventCategory,
        severity: SecuritySeverity,
        title: String,
        description: String,
        evidence: String,
        recommendation: String
    ) {
        _realtimeEvents.emit(
            ThreatItem(
                threatId = "EVT_${System.currentTimeMillis()}",
                category = category,
                severity = severity,
                title = title,
                description = description,
                evidence = evidence,
                recommendation = recommendation,
                timestamp = System.currentTimeMillis()
            )
        )
    }
}
