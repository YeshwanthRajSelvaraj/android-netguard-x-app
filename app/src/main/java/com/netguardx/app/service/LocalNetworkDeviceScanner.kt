package com.netguardx.app.service

import com.netguardx.app.data.local.dao.DiscoveredDeviceDao
import com.netguardx.app.data.local.entity.DiscoveredDevice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket

data class DeviceScanProgress(
    val isScanning: Boolean = false,
    val scannedCount: Int = 0,
    val totalToScan: Int = 0,
    val discoveredCount: Int = 0,
    val currentSubnet: String = "",
    val error: String? = null
)

class LocalNetworkDeviceScanner(
    private val deviceDao: DiscoveredDeviceDao
) {

    private val _scanProgress = MutableStateFlow(DeviceScanProgress())
    val scanProgress: StateFlow<DeviceScanProgress> = _scanProgress.asStateFlow()

    // Common non-intrusive service ports to inspect when checking reachable local devices
    private val standardAuditPorts = listOf(80, 443, 53, 8080)

    suspend fun scanLocalSubnet(localIpv4: String?, checkPorts: Boolean = true): List<DiscoveredDevice> = withContext(Dispatchers.IO) {
        if (localIpv4.isNullOrBlank() || localIpv4 == "127.0.0.1" || !localIpv4.contains(".")) {
            _scanProgress.value = DeviceScanProgress(
                isScanning = false,
                error = "Cannot scan: No active IPv4 local network interface detected."
            )
            return@withContext emptyList()
        }

        // Extract /24 prefix (e.g. 192.168.1 or 10.0.2)
        val parts = localIpv4.split(".")
        if (parts.size != 4) {
            _scanProgress.value = DeviceScanProgress(isScanning = false, error = "Invalid local IP format: $localIpv4")
            return@withContext emptyList()
        }

        val subnetPrefix = "${parts[0]}.${parts[1]}.${parts[2]}"
        val hostIps = (1..254).map { "$subnetPrefix.$it" }

        _scanProgress.value = DeviceScanProgress(
            isScanning = true,
            scannedCount = 0,
            totalToScan = hostIps.size,
            discoveredCount = 0,
            currentSubnet = "$subnetPrefix.0/24"
        )

        val reachableDevices = mutableListOf<DiscoveredDevice>()
        val currentScanTimestamp = System.currentTimeMillis()

        // Scan in concurrent batches to avoid network congestion and stay within Android socket limits
        val batchSize = 25
        val chunks = hostIps.chunked(batchSize)

        var scannedSoFar = 0

        for (chunk in chunks) {
            coroutineScope {
                val deferreds = chunk.map { ip ->
                    async {
                        probeHost(ip, isSelf = (ip == localIpv4), checkPorts = checkPorts)
                    }
                }

                val results = deferreds.awaitAll()
                for (device in results.filterNotNull()) {
                    reachableDevices.add(device)

                    // Check if device previously existed in Room database
                    val existing = deviceDao.findByIp(device.ipAddress)
                    if (existing != null) {
                        existing.lastSeenTimestamp = currentScanTimestamp
                        existing.status = "REACHABLE"
                        existing.isNewlyObserved = false
                        existing.hostname = if (device.hostname.isNotBlank()) device.hostname else existing.hostname
                        existing.openPorts = device.openPorts
                        deviceDao.update(existing)
                    } else {
                        device.firstSeenTimestamp = currentScanTimestamp
                        device.lastSeenTimestamp = currentScanTimestamp
                        device.isNewlyObserved = true
                        deviceDao.insert(device)
                    }
                }

                scannedSoFar += chunk.size
                _scanProgress.value = _scanProgress.value.copy(
                    scannedCount = scannedSoFar,
                    discoveredCount = reachableDevices.size
                )
            }
        }

        // Mark previously recorded devices not seen in this scan as DISAPPEARED / OFFLINE
        try {
            val allStored = withContext(Dispatchers.Main) {
                deviceDao.getAllDevices().value
            } ?: emptyList()

            val seenIps = reachableDevices.map { it.ipAddress }.toSet()
            for (stored in allStored) {
                if (!seenIps.contains(stored.ipAddress) && stored.status == "REACHABLE") {
                    stored.status = "DISAPPEARED"
                    deviceDao.update(stored)
                }
            }
        } catch (ignored: Exception) {
            // LiveData main thread read fallback
        }

        _scanProgress.value = _scanProgress.value.copy(
            isScanning = false,
            scannedCount = hostIps.size,
            discoveredCount = reachableDevices.size
        )

        return@withContext reachableDevices
    }

    private fun probeHost(ip: String, isSelf: Boolean, checkPorts: Boolean): DiscoveredDevice? {
        var isAlive = false

        if (isSelf) {
            isAlive = true
        } else {
            // 1. Try ICMP ping (short 300ms timeout)
            try {
                val address = InetAddress.getByName(ip)
                if (address.isReachable(300)) {
                    isAlive = true
                }
            } catch (e: Exception) {
                // Ignore timeout
            }

            // 2. Fallback: Quick TCP connect to standard ports (80, 443, 53)
            if (!isAlive) {
                for (port in standardAuditPorts) {
                    try {
                        Socket().use { socket ->
                            socket.connect(InetSocketAddress(ip, port), 200)
                            isAlive = true
                        }
                        if (isAlive) break
                    } catch (e: Exception) {
                        // Port closed or unreachable
                    }
                }
            }
        }

        if (!isAlive) return null

        // Hostname resolution via mDNS / reverse DNS
        var resolvedHostname = if (isSelf) "This Device (Local Host)" else ""
        try {
            val address = InetAddress.getByName(ip)
            val host = address.canonicalHostName
            if (host != ip && host.isNotBlank()) {
                resolvedHostname = host
            }
        } catch (e: Exception) {
            // Resolution failed
        }

        // Limited port verification if requested
        val openPortList = mutableListOf<Int>()
        if (checkPorts) {
            for (port in standardAuditPorts) {
                try {
                    Socket().use { socket ->
                        socket.connect(InetSocketAddress(ip, port), 200)
                        openPortList.add(port)
                    }
                } catch (ignored: Exception) {}
            }
        }

        val portsString = if (openPortList.isEmpty()) "None detected" else openPortList.joinToString(", ")
        val mac = if (isSelf) "Self Interface" else "Restricted (Android 10+ MAC randomization/privacy)"
        val vendor = if (isSelf) "Host Device" else "Local LAN Node"
        val now = System.currentTimeMillis()

        return DiscoveredDevice(
            ip,
            mac,
            resolvedHostname,
            "REACHABLE",
            portsString,
            now,
            now,
            true,
            vendor
        )
    }

    fun clearInventory() {
        deviceDao.clearAll()
    }
}
