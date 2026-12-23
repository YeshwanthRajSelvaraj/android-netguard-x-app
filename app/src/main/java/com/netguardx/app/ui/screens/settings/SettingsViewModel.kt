package com.netguardx.app.ui.screens.settings

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.netguardx.app.data.local.keystore.KeystoreManager
import com.netguardx.app.data.repository.NetworkRepository
import com.netguardx.app.data.repository.SecurityEventRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val keystoreManager: KeystoreManager,
    private val networkRepository: NetworkRepository,
    private val securityEventRepository: SecurityEventRepository
) : ViewModel() {

    private val _isKeystoreSecure = MutableStateFlow(true)
    val isKeystoreSecure: StateFlow<Boolean> = _isKeystoreSecure.asStateFlow()

    private val _clearDataSuccess = MutableStateFlow(false)
    val clearDataSuccess: StateFlow<Boolean> = _clearDataSuccess.asStateFlow()

    init {
        _isKeystoreSecure.value = keystoreManager.isKeystoreHardwareBacked()
    }

    fun clearAllData() {
        viewModelScope.launch {
            securityEventRepository.clearAll()
            _clearDataSuccess.value = true
        }
    }

    fun exportReport(context: Context) {
        viewModelScope.launch {
            val net = networkRepository.networkState.value
            val score = networkRepository.currentSecurityScore.value
            val events = securityEventRepository.getAllEvents().first()

            val report = buildString {
                appendLine("=== NETGUARD-X SECURITY AUDIT REPORT ===")
                appendLine("Timestamp: ${java.util.Date()}")
                appendLine("Transport: ${net.transportType.displayName}")
                appendLine("Interface: ${net.interfaceName ?: "N/A"}")
                appendLine("Local IPv4: ${net.localIpv4 ?: "N/A"}")
                appendLine("Gateway: ${net.gateway ?: "N/A"}")
                appendLine("DNS Resolvers: ${net.dnsServers.joinToString()}")
                appendLine("Private DNS (DoT): ${net.isPrivateDnsActive}")
                appendLine("VPN Active: ${net.isVpnActive}")
                appendLine("Security Score: ${score.totalScore}/100 (${score.status.displayName})")
                appendLine("\n--- Score Breakdown ---")
                appendLine("Wi-Fi Security: ${score.wifiScore}/${score.maxWifiScore}")
                appendLine("Internet Validation: ${score.internetValidationScore}/${score.maxInternetValidationScore}")
                appendLine("DNS Security: ${score.dnsSecurityScore}/${score.maxDnsSecurityScore}")
                appendLine("VPN Protection: ${score.vpnProtectionScore}/${score.maxVpnProtectionScore}")
                appendLine("Stability: ${score.stabilityScore}/${score.maxStabilityScore}")
                appendLine("Configuration: ${score.configScore}/${score.maxConfigScore}")
                appendLine("\n--- Total Security Events Logged: ${events.size} ---")
                events.take(20).forEach { e ->
                    appendLine("[${e.severity}] ${e.eventType}: ${e.title} (${e.evidence})")
                }
                appendLine("\n=== End of NetGuard-X Local Audit ===")
            }

            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "NetGuard-X Security Audit Report")
                putExtra(Intent.EXTRA_TEXT, report)
            }
            val shareIntent = Intent.createChooser(sendIntent, "Share Security Report")
            shareIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(shareIntent)
        }
    }
}

class SettingsViewModelFactory(
    private val keystoreManager: KeystoreManager,
    private val networkRepository: NetworkRepository,
    private val securityEventRepository: SecurityEventRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return SettingsViewModel(keystoreManager, networkRepository, securityEventRepository) as T
    }
}
