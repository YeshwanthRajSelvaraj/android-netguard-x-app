package com.netguardx.app.ui.screens.network

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.netguardx.app.data.model.NetworkInfoState
import com.netguardx.app.data.repository.NetworkRepository
import kotlinx.coroutines.flow.StateFlow

class NetworkDetailsViewModel(
    private val networkRepository: NetworkRepository
) : ViewModel() {

    val networkState: StateFlow<NetworkInfoState> = networkRepository.networkState

    fun refresh() {
        networkRepository.triggerManualScan()
    }
}

class NetworkDetailsViewModelFactory(
    private val networkRepository: NetworkRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return NetworkDetailsViewModel(networkRepository) as T
    }
}
