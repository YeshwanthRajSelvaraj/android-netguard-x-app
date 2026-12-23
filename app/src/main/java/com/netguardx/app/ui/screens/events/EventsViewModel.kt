package com.netguardx.app.ui.screens.events

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.netguardx.app.data.local.entity.SecurityEvent
import com.netguardx.app.data.repository.SecurityEventRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class EventsViewModel(
    private val securityEventRepository: SecurityEventRepository
) : ViewModel() {

    private val _statusFilter = MutableStateFlow("ALL") // "ALL", "UNRESOLVED", "RESOLVED"
    val statusFilter: StateFlow<String> = _statusFilter.asStateFlow()

    val events: StateFlow<List<SecurityEvent>> =
        combine(securityEventRepository.getAllEvents(), _statusFilter) { list, filter ->
            when (filter) {
                "UNRESOLVED" -> list.filter { !it.resolved }
                "RESOLVED" -> list.filter { it.resolved }
                else -> list
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unresolvedCount: StateFlow<Int> = securityEventRepository.getUnresolvedCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val totalCount: StateFlow<Int> = securityEventRepository.getTotalCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun setFilter(filter: String) {
        _statusFilter.value = filter
    }

    fun markResolved(id: Long, resolved: Boolean) {
        viewModelScope.launch {
            securityEventRepository.markResolved(id, resolved)
        }
    }

    fun deleteEvent(id: Long) {
        viewModelScope.launch {
            securityEventRepository.deleteEvent(id)
        }
    }

    fun clearAll() {
        viewModelScope.launch {
            securityEventRepository.clearAll()
        }
    }
}

class EventsViewModelFactory(
    private val securityEventRepository: SecurityEventRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return EventsViewModel(securityEventRepository) as T
    }
}
