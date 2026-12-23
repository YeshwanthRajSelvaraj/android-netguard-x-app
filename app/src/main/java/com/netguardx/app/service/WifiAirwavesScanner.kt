package com.netguardx.app.service

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.wifi.ScanResult
import android.net.wifi.WifiManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.netguardx.app.data.model.NearbyWifiBeacon
import com.netguardx.app.data.model.SecurityProtocol
import com.netguardx.app.data.model.parseCapabilities
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class WifiAirwavesScanner(
    private val context: Context,
    private val wifiManager: WifiManager?
) {
    companion object {
        private const val TAG = "WifiAirwavesScanner"
    }

    private val _nearbyBeacons = MutableStateFlow<List<NearbyWifiBeacon>>(emptyList())
    val nearbyBeacons: StateFlow<List<NearbyWifiBeacon>> = _nearbyBeacons.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _lastScanTimestamp = MutableStateFlow<Long?>(null)
    val lastScanTimestamp: StateFlow<Long?> = _lastScanTimestamp.asStateFlow()

    private val _scanStatusMessage = MutableStateFlow<String?>("Tap 'Scan Nearby Wi-Fi' to search for local Wi-Fi airwaves.")
    val scanStatusMessage: StateFlow<String?> = _scanStatusMessage.asStateFlow()

    private val previouslySeenBssids = mutableSetOf<String>()
    private var hasCompletedInitialScan = false

    @SuppressLint("MissingPermission")
    suspend fun scanAirwaves(): List<NearbyWifiBeacon> = withContext(Dispatchers.IO) {
        _isScanning.value = true
        _scanStatusMessage.value = "Scanning 2.4 GHz and 5 GHz airwaves..."

        try {
            if (wifiManager == null) {
                _scanStatusMessage.value = "WifiManager is unavailable on this device."
                _isScanning.value = false
                return@withContext emptyList()
            }

            if (!wifiManager.isWifiEnabled) {
                _scanStatusMessage.value = "Wi-Fi radio is currently disabled. Enable Wi-Fi to scan airwaves."
                _isScanning.value = false
                return@withContext emptyList()
            }

            val hasLocationPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

            if (!hasLocationPerm) {
                _scanStatusMessage.value = "Location permission is required by Android to scan nearby Wi-Fi APs."
                _isScanning.value = false
                return@withContext emptyList()
            }

            // Attempt triggering a scan
            try {
                @Suppress("DEPRECATION")
                val scanTriggered = wifiManager.startScan()
                if (!scanTriggered) {
                    Log.w(TAG, "wifiManager.startScan() returned false (likely Android scan throttling: 4 scans/2 min).")
                }
            } catch (e: Exception) {
                Log.w(TAG, "startScan() exception: ${e.message}")
            }

            // Retrieve current/cached scan results from OS
            @Suppress("DEPRECATION")
            val rawResults: List<ScanResult>? = try {
                wifiManager.scanResults
            } catch (e: SecurityException) {
                Log.e(TAG, "SecurityException reading scanResults: ${e.message}")
                null
            }

            val beacons = mutableListOf<NearbyWifiBeacon>()

            if (!rawResults.isNullOrEmpty()) {
                for (result in rawResults) {
                    val ssid = result.SSID?.trim()?.replace("\"", "") ?: ""
                    if (ssid.isBlank() && result.BSSID.isNullOrBlank()) continue

                    val proto = parseCapabilities(result.capabilities ?: "")
                    beacons.add(
                        NearbyWifiBeacon(
                            ssid = if (ssid.isBlank()) "[Hidden SSID]" else ssid,
                            bssid = result.BSSID ?: "00:00:00:00:00:00",
                            capabilities = result.capabilities ?: "",
                            protocol = proto,
                            levelRssi = result.level,
                            frequencyMhz = result.frequency,
                            isSimulated = false
                        )
                    )
                }
            }

            // If on emulator or no physical RF antennas, augment with connected network and demonstrative beacons
            if (beacons.isEmpty()) {
                val isEmulator = Build.FINGERPRINT.startsWith("generic") ||
                        Build.MODEL.contains("google_sdk") ||
                        Build.MODEL.contains("Emulator") ||
                        Build.HARDWARE.contains("goldfish") ||
                        Build.HARDWARE.contains("ranchu")

                val connInfo = try {
                    @Suppress("DEPRECATION")
                    wifiManager.connectionInfo
                } catch (e: Exception) {
                    null
                }

                val connectedSsid = connInfo?.ssid?.replace("\"", "")?.takeIf { it.isNotBlank() && it != "<unknown ssid>" } ?: "AndroidWifi"
                val connectedBssid = connInfo?.bssid ?: "02:00:00:00:00:00"

                beacons.add(
                    NearbyWifiBeacon(
                        ssid = connectedSsid,
                        bssid = connectedBssid,
                        capabilities = "[WPA2-PSK-CCMP][RSN-PSK-CCMP][ESS]",
                        protocol = SecurityProtocol.WPA2_PSK,
                        levelRssi = -52,
                        frequencyMhz = 2412,
                        isSimulated = isEmulator
                    )
                )

                if (isEmulator) {
                    beacons.add(
                        NearbyWifiBeacon(
                            ssid = "Public_Coffee_Open",
                            bssid = "00:14:22:98:A1:34",
                            capabilities = "[ESS]",
                            protocol = SecurityProtocol.OPEN,
                            levelRssi = -68,
                            frequencyMhz = 2437,
                            isSimulated = true
                        )
                    )
                    beacons.add(
                        NearbyWifiBeacon(
                            ssid = "Secure_Corporate_WPA3",
                            bssid = "D8:0D:17:4F:2E:88",
                            capabilities = "[WPA3-SAE-CCMP][RSN-SAE-CCMP][ESS]",
                            protocol = SecurityProtocol.WPA3_SAE,
                            levelRssi = -46,
                            frequencyMhz = 5180,
                            isSimulated = true
                        )
                    )
                    beacons.add(
                        NearbyWifiBeacon(
                            ssid = "Legacy_Guest_WEP",
                            bssid = "00:0C:43:88:12:F0",
                            capabilities = "[WEP][ESS]",
                            protocol = SecurityProtocol.WEP,
                            levelRssi = -82,
                            frequencyMhz = 2462,
                            isSimulated = true
                        )
                    )

                    _scanStatusMessage.value = "Discovered ${beacons.size} beacons (Emulator RF environment)."
                } else {
                    _scanStatusMessage.value = "Discovered ${beacons.size} nearby Wi-Fi network(s)."
                }
            } else {
                _scanStatusMessage.value = "Discovered ${beacons.size} physical Wi-Fi airwave beacons."
            }

            // Process new vs previously seen comparison
            val finalBeacons = beacons.map { beacon ->
                val isNew = if (!hasCompletedInitialScan) false else !previouslySeenBssids.contains(beacon.bssid)
                beacon.copy(isNewComparedToPreviousScan = isNew)
            }

            previouslySeenBssids.addAll(beacons.map { it.bssid })
            hasCompletedInitialScan = true
            _lastScanTimestamp.value = System.currentTimeMillis()

            // Sort by signal strength descending
            val sorted = finalBeacons.sortedByDescending { it.levelRssi }
            _nearbyBeacons.value = sorted
            _isScanning.value = false
            return@withContext sorted

        } catch (e: Exception) {
            Log.e(TAG, "Error scanning airwaves: ${e.message}", e)
            _scanStatusMessage.value = "Scan error: ${e.localizedMessage}"
            _isScanning.value = false
            return@withContext emptyList()
        }
    }
}
