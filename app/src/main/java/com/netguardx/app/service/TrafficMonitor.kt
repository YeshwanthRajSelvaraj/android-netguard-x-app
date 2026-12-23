package com.netguardx.app.service

import android.net.TrafficStats
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class TrafficStatsData(
    val totalRxBytes: Long = 0L,
    val totalTxBytes: Long = 0L,
    val sessionRxBytes: Long = 0L,
    val sessionTxBytes: Long = 0L,
    val rxRateBytesPerSec: Long = 0L,
    val txRateBytesPerSec: Long = 0L,
    val isSupported: Boolean = true,
    val sampleTimestamp: Long = System.currentTimeMillis()
) {
    fun formatBytes(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return String.format("%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024) return String.format("%.2f MB", mb)
        val gb = mb / 1024.0
        return String.format("%.2f GB", gb)
    }

    fun formatRate(rateBytesPerSec: Long): String {
        return "${formatBytes(rateBytesPerSec)}/s"
    }
}

class TrafficMonitor(private val scope: CoroutineScope) {

    private val _trafficData = MutableStateFlow(TrafficStatsData())
    val trafficData: StateFlow<TrafficStatsData> = _trafficData.asStateFlow()

    private var initialRxBytes: Long = -1L
    private var initialTxBytes: Long = -1L
    private var lastRxBytes: Long = -1L
    private var lastTxBytes: Long = -1L
    private var lastSampleTime: Long = 0L

    private var pollJob: Job? = null

    fun start() {
        if (pollJob != null) return

        val currentRx = TrafficStats.getTotalRxBytes()
        val currentTx = TrafficStats.getTotalTxBytes()

        if (currentRx == TrafficStats.UNSUPPORTED.toLong()) {
            _trafficData.value = TrafficStatsData(isSupported = false)
            return
        }

        initialRxBytes = currentRx
        initialTxBytes = currentTx
        lastRxBytes = currentRx
        lastTxBytes = currentTx
        lastSampleTime = System.currentTimeMillis()

        pollJob = scope.launch(Dispatchers.IO) {
            while (isActive) {
                delay(1000)
                sampleTraffic()
            }
        }
    }

    fun stop() {
        pollJob?.cancel()
        pollJob = null
    }

    private fun sampleTraffic() {
        val currentRx = TrafficStats.getTotalRxBytes()
        val currentTx = TrafficStats.getTotalTxBytes()
        val now = System.currentTimeMillis()

        if (currentRx == TrafficStats.UNSUPPORTED.toLong()) return

        val timeDeltaSec = ((now - lastSampleTime).coerceAtLeast(100L)) / 1000.0
        val rxDelta = (currentRx - lastRxBytes).coerceAtLeast(0L)
        val txDelta = (currentTx - lastTxBytes).coerceAtLeast(0L)

        val rxRate = (rxDelta / timeDeltaSec).toLong()
        val txRate = (txDelta / timeDeltaSec).toLong()

        val sessionRx = (currentRx - initialRxBytes).coerceAtLeast(0L)
        val sessionTx = (currentTx - initialTxBytes).coerceAtLeast(0L)

        lastRxBytes = currentRx
        lastTxBytes = currentTx
        lastSampleTime = now

        _trafficData.value = TrafficStatsData(
            totalRxBytes = currentRx,
            totalTxBytes = currentTx,
            sessionRxBytes = sessionRx,
            sessionTxBytes = sessionTx,
            rxRateBytesPerSec = rxRate,
            txRateBytesPerSec = txRate,
            isSupported = true,
            sampleTimestamp = now
        )
    }
}
