package com.netguardx.app.ui.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.netguardx.app.data.local.entity.SecurityEvent
import com.netguardx.app.data.model.NetworkInfoState
import com.netguardx.app.data.model.SecurityScoreResult
import com.netguardx.app.data.repository.NetworkRepository
import com.netguardx.app.data.repository.SecurityEventRepository
import com.netguardx.app.service.TrafficStatsData
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DashboardViewModel(
    private val networkRepository: NetworkRepository,
    private val securityEventRepository: SecurityEventRepository
) : ViewModel() {

    val networkState: StateFlow<NetworkInfoState> = networkRepository.networkState
    val securityScore: StateFlow<SecurityScoreResult> = networkRepository.currentSecurityScore
    val isMonitoringActive: StateFlow<Boolean> = networkRepository.isMonitoringActive
    val trafficData: StateFlow<TrafficStatsData> = networkRepository.trafficData

    val totalEventsCount: StateFlow<Int> = securityEventRepository.getTotalCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val unresolvedCount: StateFlow<Int> = securityEventRepository.getUnresolvedCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val recentEvents: StateFlow<List<SecurityEvent>> = securityEventRepository.getRecentEvents(5)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun toggleMonitoring() {
        if (isMonitoringActive.value) {
            networkRepository.stopContinuousMonitoring()
        } else {
            networkRepository.startContinuousMonitoring()
        }
    }

    fun triggerQuickScan() {
        networkRepository.triggerManualScan()
    }
}

class DashboardViewModelFactory(
    private val networkRepository: NetworkRepository,
    private val securityEventRepository: SecurityEventRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return DashboardViewModel(networkRepository, securityEventRepository) as T
    }
}
