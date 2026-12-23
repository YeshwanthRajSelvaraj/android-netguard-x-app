package com.netguardx.app

import com.netguardx.app.service.LocalRuleThreatIntelligenceProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ThreatIntelligenceProviderTest {

    private lateinit var provider: LocalRuleThreatIntelligenceProvider

    @Before
    fun setUp() {
        provider = LocalRuleThreatIntelligenceProvider()
    }

    @Test
    fun testKnownMaliciousDnsResolverDetected() = runBlocking {
        val result = provider.checkDnsResolver("198.101.242.72")
        assertTrue(result.isMalicious)
        assertEquals(95, result.score)
        assertEquals("Known Malicious / Hijacked Resolver", result.classification)
        assertEquals("EXACT_IP_MATCH", result.matchType)
    }

    @Test
    fun testTrustedPublicDnsResolverVerified() = runBlocking {
        val result = provider.checkDnsResolver("1.1.1.1")
        assertFalse(result.isMalicious)
        assertEquals(5, result.score)
        assertEquals("VERIFIED_INFRASTRUCTURE", result.matchType)
    }

    @Test
    fun testBssidMaliciousMatch() = runBlocking {
        val result = provider.checkBssid("00:13:37:A4:B2:C0")
        assertTrue(result.isMalicious)
        assertEquals(98, result.score)
        assertEquals("BSSID_SIGNATURE", result.matchType)
    }

    @Test
    fun testCleanBssidLookup() = runBlocking {
        val result = provider.checkBssid("FC:EC:DA:11:22:33")
        assertFalse(result.isMalicious)
        assertEquals(0, result.score)
        assertEquals("LOOKUP_CLEAN", result.matchType)
    }

    @Test
    fun testCacheFreshnessRecorded() = runBlocking {
        val first = provider.checkDnsResolver("8.8.8.8")
        val second = provider.checkDnsResolver("8.8.8.8")
        assertEquals(first.freshnessTimestamp, second.freshnessTimestamp)
    }
}
