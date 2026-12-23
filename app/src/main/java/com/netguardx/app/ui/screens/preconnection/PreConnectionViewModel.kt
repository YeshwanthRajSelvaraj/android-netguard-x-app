package com.netguardx.app.ui.screens.preconnection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.netguardx.app.data.model.AssessmentNetworkType
import com.netguardx.app.data.model.NetworkTransportType
import com.netguardx.app.data.model.PreConnectionAssessmentResult
import com.netguardx.app.data.model.PreConnectionRiskLevel
import com.netguardx.app.data.model.SecurityProtocol
import com.netguardx.app.data.repository.NetworkRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class PreConnectionUiState(
    val selectedType: AssessmentNetworkType = AssessmentNetworkType.WIFI,
    val inputSsid: String = "",
    val inputBssid: String = "",
    val selectedProtocol: SecurityProtocol = SecurityProtocol.WPA2_PSK,
    val isAssessing: Boolean = false,
    val result: PreConnectionAssessmentResult? = null,
    val currentConnectedSsid: String? = null,
    val isCurrentlyConnectedToTarget: Boolean = false
)

class PreConnectionViewModel(
    private val networkRepository: NetworkRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PreConnectionUiState())
    val uiState: StateFlow<PreConnectionUiState> = _uiState.asStateFlow()

    val nearbyBeacons: StateFlow<List<com.netguardx.app.data.model.NearbyWifiBeacon>> =
        networkRepository.airwavesScanner?.nearbyBeacons
            ?: MutableStateFlow<List<com.netguardx.app.data.model.NearbyWifiBeacon>>(emptyList()).asStateFlow()

    val isAirwavesScanning: StateFlow<Boolean> =
        networkRepository.airwavesScanner?.isScanning ?: MutableStateFlow(false).asStateFlow()

    val airwavesScanMessage: StateFlow<String?> =
        networkRepository.airwavesScanner?.scanStatusMessage ?: MutableStateFlow<String?>(null).asStateFlow()

    val airwavesLastScanTimestamp: StateFlow<Long?> =
        networkRepository.airwavesScanner?.lastScanTimestamp ?: MutableStateFlow<Long?>(null).asStateFlow()

    init {
        // Pre-fill with detected Wi-Fi if available
        val currentNet = networkRepository.networkState.value
        if (currentNet.transportType == NetworkTransportType.WIFI) {
            val currentSsid = currentNet.wifiSsid?.replace("\"", "") ?: ""
            val currentBssid = currentNet.wifiBssid ?: ""
            val protocol = when {
                currentNet.wifiSecurityType?.contains("WPA3", ignoreCase = true) == true -> SecurityProtocol.WPA3_SAE
                currentNet.wifiSecurityType?.contains("WPA2", ignoreCase = true) == true -> SecurityProtocol.WPA2_PSK
                currentNet.wifiSecurityType?.contains("WEP", ignoreCase = true) == true -> SecurityProtocol.WEP
                currentNet.wifiSecurityType?.contains("OPEN", ignoreCase = true) == true -> SecurityProtocol.OPEN
                else -> SecurityProtocol.WPA2_PSK
            }
            _uiState.value = _uiState.value.copy(
                inputSsid = currentSsid,
                inputBssid = currentBssid,
                selectedProtocol = protocol,
                currentConnectedSsid = currentSsid
            )
        }

        // Trigger initial airwaves scan
        scanNearbyAirwaves()
    }

    fun scanNearbyAirwaves() {
        viewModelScope.launch {
            networkRepository.airwavesScanner?.scanAirwaves()
        }
    }

    fun selectBeacon(beacon: com.netguardx.app.data.model.NearbyWifiBeacon) {
        _uiState.value = _uiState.value.copy(
            inputSsid = if (beacon.ssid == "[Hidden SSID]") "" else beacon.ssid,
            inputBssid = beacon.bssid,
            selectedProtocol = beacon.protocol
        )
        runAssessment()
    }

    fun setNetworkType(type: AssessmentNetworkType) {
        _uiState.value = _uiState.value.copy(selectedType = type, result = null)
        if (type == AssessmentNetworkType.MOBILE) {
            runAssessment()
        }
    }

    fun updateSsid(ssid: String) {
        _uiState.value = _uiState.value.copy(inputSsid = ssid)
    }

    fun updateBssid(bssid: String) {
        _uiState.value = _uiState.value.copy(inputBssid = bssid)
    }

    fun updateProtocol(protocol: SecurityProtocol) {
        _uiState.value = _uiState.value.copy(selectedProtocol = protocol)
    }

    fun fillFromCurrentNetwork() {
        val currentNet = networkRepository.networkState.value
        if (currentNet.transportType == NetworkTransportType.WIFI) {
            val currentSsid = currentNet.wifiSsid?.replace("\"", "") ?: ""
            val currentBssid = currentNet.wifiBssid ?: ""
            _uiState.value = _uiState.value.copy(
                inputSsid = currentSsid,
                inputBssid = currentBssid,
                isCurrentlyConnectedToTarget = true
            )
        }
    }

    fun runAssessment() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isAssessing = true)
            val currentState = _uiState.value
            val netState = networkRepository.networkState.value

            val assessmentResult = if (currentState.selectedType == AssessmentNetworkType.WIFI) {
                val isConnected = netState.transportType == NetworkTransportType.WIFI &&
                        (netState.wifiSsid?.replace("\"", "") == currentState.inputSsid)

                networkRepository.preConnectionEngine.assessWifiNetwork(
                    ssid = currentState.inputSsid,
                    bssid = currentState.inputBssid.ifBlank { null },
                    protocol = currentState.selectedProtocol,
                    isConnected = isConnected,
                    postConnectState = if (isConnected) netState else null
                )
            } else {
                networkRepository.preConnectionEngine.assessMobileNetwork(netState)
            }

            _uiState.value = _uiState.value.copy(
                isAssessing = false,
                result = assessmentResult
            )
        }
    }
}

class PreConnectionViewModelFactory(
    private val networkRepository: NetworkRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return PreConnectionViewModel(networkRepository) as T
    }
}
