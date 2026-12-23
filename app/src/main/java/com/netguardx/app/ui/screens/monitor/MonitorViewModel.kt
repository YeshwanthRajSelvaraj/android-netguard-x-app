package com.netguardx.app.ui.screens.monitor

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.netguardx.app.data.local.entity.SecurityEvent
import com.netguardx.app.data.model.NetworkInfoState
import com.netguardx.app.data.repository.NetworkRepository
import com.netguardx.app.data.repository.SecurityEventRepository
import com.netguardx.app.service.NetworkMonitoringService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MonitorViewModel(
    private val networkRepository: NetworkRepository,
    private val securityEventRepository: SecurityEventRepository
) : ViewModel() {

    val isMonitoringActive: StateFlow<Boolean> = networkRepository.isMonitoringActive
    val networkState: StateFlow<NetworkInfoState> = networkRepository.networkState

    private val _selectedSeverityFilter = MutableStateFlow("ALL")
    val selectedSeverityFilter: StateFlow<String> = _selectedSeverityFilter.asStateFlow()

    val filteredEvents: StateFlow<List<SecurityEvent>> =
        combine(securityEventRepository.getAllEvents(), _selectedSeverityFilter) { events, filter ->
            if (filter == "ALL") events else events.filter { it.severity.equals(filter, ignoreCase = true) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setSeverityFilter(filter: String) {
        _selectedSeverityFilter.value = filter
    }

    fun toggleServiceMonitoring(context: Context) {
        val currentlyActive = isMonitoringActive.value
        val intent = Intent(context, NetworkMonitoringService::class.java).apply {
            action = if (currentlyActive) {
                NetworkMonitoringService.ACTION_STOP_MONITORING
            } else {
                NetworkMonitoringService.ACTION_START_MONITORING
            }
        }

        if (currentlyActive) {
            context.startService(intent)
            networkRepository.stopContinuousMonitoring()
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
            networkRepository.startContinuousMonitoring()
        }
    }

    fun clearLogs() {
        viewModelScope.launch {
            securityEventRepository.clearAll()
        }
    }
}

class MonitorViewModelFactory(
    private val networkRepository: NetworkRepository,
    private val securityEventRepository: SecurityEventRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return MonitorViewModel(networkRepository, securityEventRepository) as T
    }
}
