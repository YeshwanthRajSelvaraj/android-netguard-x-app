package com.netguardx.app.data.repository

import com.netguardx.app.data.local.entity.SecurityEvent
import com.netguardx.app.data.local.entity.createSecurityEvent
import com.netguardx.app.data.model.NetworkInfoState
import com.netguardx.app.data.model.SecurityScoreResult
import com.netguardx.app.data.model.SecuritySeverity
import com.netguardx.app.data.model.ThreatItem
import com.netguardx.app.domain.engine.PreConnectionAssessmentEngine
import com.netguardx.app.domain.engine.SecurityScoreEngine
import com.netguardx.app.domain.engine.ThreatDetectionEngine
import com.netguardx.app.service.LocalNetworkDeviceScanner
import com.netguardx.app.service.NetworkMonitor
import com.netguardx.app.service.NotificationHelper
import com.netguardx.app.service.ThreatIntelligenceProvider
import com.netguardx.app.service.TrafficMonitor
import com.netguardx.app.service.TrafficStatsData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class NetworkRepository(
    private val networkMonitor: NetworkMonitor,
    private val trafficMonitor: TrafficMonitor,
    private val scoreEngine: SecurityScoreEngine,
    private val threatEngine: ThreatDetectionEngine,
    val threatIntel: ThreatIntelligenceProvider,
    private val securityEventRepository: SecurityEventRepository,
    private val notificationHelper: NotificationHelper,
    val repositoryScope: CoroutineScope,
    val preConnectionEngine: PreConnectionAssessmentEngine = PreConnectionAssessmentEngine(threatIntel),
    val deviceScanner: LocalNetworkDeviceScanner? = null,
    val airwavesScanner: com.netguardx.app.service.WifiAirwavesScanner? = null
) {

    val networkState: StateFlow<NetworkInfoState> = networkMonitor.networkState
    val trafficData: StateFlow<TrafficStatsData> = trafficMonitor.trafficData

    private val _currentSecurityScore = MutableStateFlow(SecurityScoreResult())
    val currentSecurityScore: StateFlow<SecurityScoreResult> = _currentSecurityScore.asStateFlow()

    private val _isMonitoringActive = MutableStateFlow(false)
    val isMonitoringActive: StateFlow<Boolean> = _isMonitoringActive.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _lastRefreshedTimestamp = MutableStateFlow(System.currentTimeMillis())
    val lastRefreshedTimestamp: StateFlow<Long> = _lastRefreshedTimestamp.asStateFlow()

    private var monitorJob: Job? = null
    private var eventsJob: Job? = null

    init {
        // Initial score calculation
        _currentSecurityScore.value = scoreEngine.calculateScore(networkState.value)

        // Observe network state changes to dynamically evaluate threats and recalculate score
        repositoryScope.launch {
            networkState.collectLatest { state ->
                val detectedThreats = threatEngine.analyzeTransition(state)
                val isFlapping = detectedThreats.any { it.threatId.startsWith("THREAT_NET_FLAP") }

                _currentSecurityScore.value = scoreEngine.calculateScore(state, isFlapping)

                // Persist detected threats to Room and send high-severity notifications if monitoring
                for (threat in detectedThreats) {
                    securityEventRepository.insertEvent(
                        createSecurityEvent(
                            eventType = threat.category.name,
                            severity = threat.severity.name,
                            title = threat.title,
                            description = threat.description,
                            evidence = threat.evidence,
                            networkType = state.transportType.displayName,
                            resolved = false,
                            recommendation = threat.recommendation,
                            timestamp = threat.timestamp
                        )
                    )

                    if (_isMonitoringActive.value &&
                        (threat.severity == SecuritySeverity.HIGH || threat.severity == SecuritySeverity.CRITICAL)
                    ) {
                        notificationHelper.showSecurityThreatAlert(threat)
                    }
                }
            }
        }
    }

    fun startContinuousMonitoring() {
        if (_isMonitoringActive.value) return
        _isMonitoringActive.value = true
        networkMonitor.startMonitoring()
        trafficMonitor.start()

        // Listen to granular monitor callbacks (e.g. WiFi connection, DNS updates)
        eventsJob?.cancel()
        eventsJob = repositoryScope.launch(Dispatchers.IO) {
            networkMonitor.realtimeEvents.collect { eventItem ->
                securityEventRepository.insertEvent(
                    createSecurityEvent(
                        eventType = eventItem.category.name,
                        severity = eventItem.severity.name,
                        title = eventItem.title,
                        description = eventItem.description,
                        evidence = eventItem.evidence,
                        networkType = networkState.value.transportType.displayName,
                        resolved = false,
                        recommendation = eventItem.recommendation,
                        timestamp = eventItem.timestamp
                    )
                )
            }
        }
    }

    fun stopContinuousMonitoring() {
        _isMonitoringActive.value = false
        networkMonitor.stopMonitoring()
        trafficMonitor.stop()
        eventsJob?.cancel()
        eventsJob = null
    }

    fun triggerManualScan(): SecurityScoreResult {
        networkMonitor.refreshNetworkState()
        val currentState = networkState.value
        val result = scoreEngine.calculateScore(currentState)
        _currentSecurityScore.value = result

        // Record a scan event
        repositoryScope.launch(Dispatchers.IO) {
            securityEventRepository.insertEvent(
                createSecurityEvent(
                    eventType = "SECURITY_CHECK",
                    severity = if (result.totalScore >= 90) "INFO" else if (result.totalScore >= 70) "LOW" else "HIGH",
                    title = "Manual Security Audit Performed",
                    description = "Comprehensive network baseline assessment evaluated. Overall score: ${result.totalScore}/100.",
                    evidence = "Checks completed: ${result.checks.size}, Deductions: ${result.deductions.size}. Transport: ${currentState.transportType.displayName}",
                    networkType = currentState.transportType.displayName,
                    resolved = true,
                    recommendation = if (result.deductions.isEmpty()) "Network hygiene is optimal." else result.deductions.first()
                )
            )
        }

        return result
    }

    suspend fun refreshAll(): Boolean {
        if (_isRefreshing.value) return false
        _isRefreshing.value = true
        return try {
            networkMonitor.refreshNetworkState()
            val state = networkState.value
            _currentSecurityScore.value = scoreEngine.calculateScore(state)
            _lastRefreshedTimestamp.value = System.currentTimeMillis()
            true
        } catch (e: Exception) {
            false
        } finally {
            _isRefreshing.value = false
        }
    }
}
