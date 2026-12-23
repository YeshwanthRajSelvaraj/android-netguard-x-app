package com.netguardx.app.ui.screens.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.netguardx.app.data.model.SecurityScoreResult
import com.netguardx.app.data.repository.NetworkRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ScannerViewModel(
    private val networkRepository: NetworkRepository
) : ViewModel() {

    val securityScore: StateFlow<SecurityScoreResult> = networkRepository.currentSecurityScore

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _scanProgress = MutableStateFlow(1f)
    val scanProgress: StateFlow<Float> = _scanProgress.asStateFlow()

    private val _currentScanningCheck = MutableStateFlow("")
    val currentScanningCheck: StateFlow<String> = _currentScanningCheck.asStateFlow()

    fun runSecurityScan() {
        if (_isScanning.value) return

        viewModelScope.launch {
            _isScanning.value = true
            _scanProgress.value = 0f

            val checkSteps = listOf(
                "Probing network physical transport & encryption...",
                "Testing end-to-end internet validation reachability...",
                "Auditing DNS resolver trust and DNS-over-TLS (DoT)...",
                "Inspecting VPN encapsulation status...",
                "Analyzing network interface flapping & route stability...",
                "Evaluating proxy configuration & link properties..."
            )

            for (i in checkSteps.indices) {
                _currentScanningCheck.value = checkSteps[i]
                delay(300)
                _scanProgress.value = (i + 1).toFloat() / checkSteps.size
            }

            networkRepository.triggerManualScan()
            _isScanning.value = false
            _currentScanningCheck.value = "Security baseline assessment complete"
        }
    }
}

class ScannerViewModelFactory(
    private val networkRepository: NetworkRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return ScannerViewModel(networkRepository) as T
    }
}
