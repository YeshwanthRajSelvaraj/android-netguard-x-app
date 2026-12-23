package com.netguardx.app.service

import java.util.concurrent.ConcurrentHashMap

data class ThreatIntelResult(
    val query: String,
    val isMalicious: Boolean,
    val score: Int, // 0 (Clean) to 100 (Critical Threat)
    val classification: String,
    val details: String,
    val providerName: String,
    val matchType: String = "EXACT",
    val freshnessTimestamp: Long = System.currentTimeMillis(),
    val isError: Boolean = false,
    val source: String = "Local Curated Security Rulebase"
)

interface ThreatIntelligenceProvider {
    val providerName: String
    suspend fun checkDnsResolver(ipAddress: String): ThreatIntelResult
    suspend fun checkGateway(ipAddress: String): ThreatIntelResult
    suspend fun checkBssid(bssid: String): ThreatIntelResult
    suspend fun checkSsidReputation(ssid: String): ThreatIntelResult
    fun isConfigured(): Boolean
    fun clearCache()
}

class LocalRuleThreatIntelligenceProvider : ThreatIntelligenceProvider {
    override val providerName: String = "NetGuard-X Offline Threat Intelligence"

    // Thread-safe TTL-backed cache (TTL = 1 hour)
    private val cache = ConcurrentHashMap<String, ThreatIntelResult>()
    private val CACHE_TTL_MS = 3600_000L

    private val knownMaliciousDnsList = setOf(
        "198.101.242.72", // Known malicious test resolvers
        "185.220.101.5",
        "45.154.255.89"
    )

    private val trustedPublicDns = setOf(
        "1.1.1.1", "1.0.0.1",
        "8.8.8.8", "8.8.4.4",
        "9.9.9.9", "149.112.112.112",
        "208.67.222.222", "208.67.220.220"
    )

    // Curated known rogue / honeypot access point BSSIDs (e.g. default Wi-Fi Pineapple BSSIDs or test rogue APs)
    private val knownRogueBssids = setOf(
        "00:13:37:A4:B2:C0",
        "00:C0:CA:98:76:54",
        "DE:AD:BE:EF:00:01"
    )

    // Known high-risk phishing / deceptive captive portal SSID patterns
    private val suspiciousSsidPatterns = listOf(
        "FREE_AIRPORT_WIFI_NO_PASSWORD",
        "STARBUCKS_FREE_HIGH_SPEED",
        "HOTEL_GUEST_UNSECURED"
    )

    override suspend fun checkDnsResolver(ipAddress: String): ThreatIntelResult {
        val cacheKey = "DNS:$ipAddress"
        cache[cacheKey]?.let {
            if (System.currentTimeMillis() - it.freshnessTimestamp < CACHE_TTL_MS) return it
        }

        val result = if (knownMaliciousDnsList.contains(ipAddress)) {
            ThreatIntelResult(
                query = ipAddress,
                isMalicious = true,
                score = 95,
                classification = "Known Malicious / Hijacked Resolver",
                details = "IP matches curated threat-intelligence repository of suspicious resolvers.",
                providerName = providerName,
                matchType = "EXACT_IP_MATCH"
            )
        } else if (trustedPublicDns.contains(ipAddress)) {
            ThreatIntelResult(
                query = ipAddress,
                isMalicious = false,
                score = 5,
                classification = "Verified Secure Public DNS",
                details = "Resolver belongs to verified reputable Anycast DNS infrastructure.",
                providerName = providerName,
                matchType = "VERIFIED_INFRASTRUCTURE"
            )
        } else {
            ThreatIntelResult(
                query = ipAddress,
                isMalicious = false,
                score = 25,
                classification = "Local / ISP Resolver",
                details = "Standard unencrypted resolver provided by network operator or DHCP.",
                providerName = providerName,
                matchType = "HEURISTIC"
            )
        }

        cache[cacheKey] = result
        return result
    }

    override suspend fun checkGateway(ipAddress: String): ThreatIntelResult {
        val cacheKey = "GW:$ipAddress"
        cache[cacheKey]?.let {
            if (System.currentTimeMillis() - it.freshnessTimestamp < CACHE_TTL_MS) return it
        }

        val isPrivateSubnet = ipAddress.startsWith("192.168.") ||
                ipAddress.startsWith("10.") ||
                (ipAddress.startsWith("172.") && try {
                    val secondOctet = ipAddress.split(".")[1].toInt()
                    secondOctet in 16..31
                } catch (e: Exception) { false })

        val result = if (isPrivateSubnet) {
            ThreatIntelResult(
                query = ipAddress,
                isMalicious = false,
                score = 10,
                classification = "RFC 1918 Private Gateway",
                details = "Standard private subnet gateway router address.",
                providerName = providerName,
                matchType = "RFC_1918_VERIFIED"
            )
        } else {
            ThreatIntelResult(
                query = ipAddress,
                isMalicious = false,
                score = 45,
                classification = "Public or Non-Standard Gateway",
                details = "Gateway is in a non-standard subnet range. Verify local routing topology.",
                providerName = providerName,
                matchType = "NON_STANDARD_SUBNET"
            )
        }

        cache[cacheKey] = result
        return result
    }

    override suspend fun checkBssid(bssid: String): ThreatIntelResult {
        val cleanBssid = bssid.uppercase().trim()
        val cacheKey = "BSSID:$cleanBssid"
        cache[cacheKey]?.let {
            if (System.currentTimeMillis() - it.freshnessTimestamp < CACHE_TTL_MS) return it
        }

        val result = if (knownRogueBssids.contains(cleanBssid)) {
            ThreatIntelResult(
                query = cleanBssid,
                isMalicious = true,
                score = 98,
                classification = "Confirmed Rogue Access Point BSSID",
                details = "Hardware identifier matches documented penetration-testing hardware / rogue AP signature.",
                providerName = providerName,
                matchType = "BSSID_SIGNATURE"
            )
        } else {
            ThreatIntelResult(
                query = cleanBssid,
                isMalicious = false,
                score = 0,
                classification = "No Threat Record",
                details = "BSSID is not cataloged in known malicious AP repositories.",
                providerName = providerName,
                matchType = "LOOKUP_CLEAN"
            )
        }

        cache[cacheKey] = result
        return result
    }

    override suspend fun checkSsidReputation(ssid: String): ThreatIntelResult {
        val cleanSsid = ssid.trim().replace("\"", "")
        val cacheKey = "SSID:$cleanSsid"
        cache[cacheKey]?.let {
            if (System.currentTimeMillis() - it.freshnessTimestamp < CACHE_TTL_MS) return it
        }

        val matchesSuspicious = suspiciousSsidPatterns.any {
            cleanSsid.contains(it, ignoreCase = true)
        }

        val result = if (matchesSuspicious) {
            ThreatIntelResult(
                query = cleanSsid,
                isMalicious = false,
                score = 60,
                classification = "Deceptive / Generic Phishing Honeypot Pattern",
                details = "Network SSID closely resembles known opportunistic captive-portal bait templates.",
                providerName = providerName,
                matchType = "PATTERN_HEURISTIC"
            )
        } else {
            ThreatIntelResult(
                query = cleanSsid,
                isMalicious = false,
                score = 0,
                classification = "Standard SSID Identifier",
                details = "Network name does not match known deceptive phishing lures.",
                providerName = providerName,
                matchType = "NEUTRAL"
            )
        }

        cache[cacheKey] = result
        return result
    }

    override fun isConfigured(): Boolean = true

    override fun clearCache() {
        cache.clear()
    }
}
