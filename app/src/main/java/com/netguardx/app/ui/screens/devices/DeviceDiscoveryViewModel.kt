package com.netguardx.app.ui.screens.devices

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asFlow
import androidx.lifecycle.viewModelScope
import com.netguardx.app.data.local.dao.DiscoveredDeviceDao
import com.netguardx.app.data.local.entity.DiscoveredDevice
import com.netguardx.app.data.repository.NetworkRepository
import com.netguardx.app.service.DeviceScanProgress
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DeviceDiscoveryViewModel(
    private val networkRepository: NetworkRepository,
    private val deviceDao: DiscoveredDeviceDao
) : ViewModel() {

    val scanProgress: StateFlow<DeviceScanProgress> =
        networkRepository.deviceScanner?.scanProgress ?: MutableStateFlow(DeviceScanProgress()).asStateFlow()

    val devicesList: StateFlow<List<DiscoveredDevice>> = deviceDao.getAllDevices().asFlow()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val totalCount: StateFlow<Int> = deviceDao.getTotalDeviceCount().asFlow()
        .stateIn(viewModelScope, SharingStarted.Lazily, 0)

    val newlyObservedCount: StateFlow<Int> = deviceDao.getNewlyObservedCount().asFlow()
        .stateIn(viewModelScope, SharingStarted.Lazily, 0)

    fun startScan(checkPorts: Boolean = true) {
        viewModelScope.launch {
            val localIp = networkRepository.networkState.value.localIpv4
            networkRepository.deviceScanner?.scanLocalSubnet(localIp, checkPorts)
        }
    }

    fun markDeviceAsKnown(id: Long) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            deviceDao.markAsKnown(id)
        }
    }

    fun clearInventory() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            deviceDao.clearAll()
        }
    }
}

class DeviceDiscoveryViewModelFactory(
    private val networkRepository: NetworkRepository,
    private val deviceDao: DiscoveredDeviceDao
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return DeviceDiscoveryViewModel(networkRepository, deviceDao) as T
    }
}
