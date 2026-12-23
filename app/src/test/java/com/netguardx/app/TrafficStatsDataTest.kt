package com.netguardx.app

import com.netguardx.app.service.TrafficStatsData
import org.junit.Assert.assertEquals
import org.junit.Test

class TrafficStatsDataTest {

    @Test
    fun formatBytes_convertsUnitsAccurately() {
        val data = TrafficStatsData()

        assertEquals("500 B", data.formatBytes(500L))
        assertEquals("1.0 KB", data.formatBytes(1024L))
        assertEquals("1.00 MB", data.formatBytes(1024L * 1024L))
        assertEquals("1.00 GB", data.formatBytes(1024L * 1024L * 1024L))
    }

    @Test
    fun formatRate_appendsPerSecondSuffix() {
        val data = TrafficStatsData()

        assertEquals("250.0 KB/s", data.formatRate(250L * 1024L))
    }
}
