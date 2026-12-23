package com.netguardx.app.ui.screens.network

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.netguardx.app.data.model.NetworkTransportType
import com.netguardx.app.ui.components.CyberCard
import com.netguardx.app.ui.components.MetricTile
import com.netguardx.app.ui.components.SectionHeader
import com.netguardx.app.ui.components.StatusBadge
import com.netguardx.app.ui.theme.CyberAccent
import com.netguardx.app.ui.theme.CyberBg
import com.netguardx.app.ui.theme.CyberDanger
import com.netguardx.app.ui.theme.CyberPrimary
import com.netguardx.app.ui.theme.CyberTextMuted
import com.netguardx.app.ui.theme.CyberTextPrimary
import com.netguardx.app.ui.theme.CyberTextSecondary
import com.netguardx.app.ui.theme.CyberWarning

@Composable
fun NetworkDetailsScreen(
    viewModel: NetworkDetailsViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.networkState.collectAsState()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "NETWORK DETAILS",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.sp,
                        color = CyberPrimary
                    )
                    Text(
                        text = "Hardware & Interface Diagnostic",
                        fontSize = 11.sp,
                        color = CyberTextMuted,
                        fontFamily = FontFamily.Monospace
                    )
                }

                IconButton(onClick = { viewModel.refresh() }) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh",
                        tint = CyberPrimary
                    )
                }
            }
        }

        // Active Transport Card
        item {
            CyberCard {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PRIMARY INTERFACE",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = CyberTextMuted
                        )
                        StatusBadge(
                            statusText = if (state.isConnected) "ACTIVE" else "DOWN",
                            color = if (state.isConnected) CyberAccent else CyberDanger
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = state.transportType.displayName,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = CyberTextPrimary
                    )
                    Text(
                        text = "Interface: ${state.interfaceName ?: "No physical interface assigned"}",
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        color = CyberTextSecondary
                    )
                }
            }
        }

        // IP & Addressing Section
        item {
            SectionHeader(title = "IP Addressing & Routes", icon = Icons.Default.Lan)
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricTile(
                    label = "IPv4 Address",
                    value = state.localIpv4 ?: "Unavailable",
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Gateway Router",
                    value = state.gateway ?: "Unavailable",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            CyberCard {
                Column {
                    Text(
                        text = "IPv6 GLOBAL ADDRESS",
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        color = CyberTextMuted
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = state.localIpv6 ?: "No global IPv6 address assigned on interface",
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        color = if (state.localIpv6 != null) CyberTextPrimary else CyberTextMuted
                    )
                }
            }
        }

        // DNS & Proxy Configuration
        item {
            SectionHeader(title = "DNS & Gateway Routing", icon = Icons.Default.Security)
        }

        item {
            CyberCard {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "DNS SERVERS",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = CyberTextMuted
                        )
                        StatusBadge(
                            statusText = if (state.isPrivateDnsActive) "DNS-OVER-TLS (DoT)" else "PLAINTEXT UDP",
                            color = if (state.isPrivateDnsActive) CyberAccent else CyberWarning
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (state.dnsServers.isEmpty()) {
                        Text(
                            text = "No DNS servers announced",
                            fontSize = 12.sp,
                            color = CyberTextMuted,
                            fontFamily = FontFamily.Monospace
                        )
                    } else {
                        state.dnsServers.forEachIndexed { index, dns ->
                            Text(
                                text = "DNS #${index + 1}: $dns",
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                color = CyberTextPrimary
                            )
                        }
                    }

                    if (state.isPrivateDnsActive && state.privateDnsServerName != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Private DNS Host: ${state.privateDnsServerName}",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = CyberAccent
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "HTTP Proxy: ${state.httpProxy ?: "Direct (No proxy middlebox configured)"}",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = if (state.httpProxy != null) CyberWarning else CyberTextSecondary
                    )
                }
            }
        }

        // Transport Specific Card (Wi-Fi or Mobile)
        if (state.transportType == NetworkTransportType.WIFI) {
            item {
                SectionHeader(title = "Wi-Fi Parameters (Android API)", icon = Icons.Default.Wifi)
            }

            item {
                CyberCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DetailRow("SSID", state.wifiSsid ?: "Unavailable due to Android privacy restrictions")
                        DetailRow("BSSID (MAC)", state.wifiBssid ?: "Unavailable due to Android privacy restrictions")
                        DetailRow("Security Type", state.wifiSecurityType ?: "Unknown")
                        DetailRow("Signal Strength", state.wifiRssi?.let { "$it dBm (${state.wifiSignalLevel}/4)" } ?: "N/A")
                        DetailRow("Frequency", state.wifiFrequency?.let { "$it MHz (${if (it > 4900) "5 GHz" else "2.4 GHz"})" } ?: "N/A")
                        DetailRow("Link Speed", state.wifiLinkSpeedMbps?.let { "$it Mbps" } ?: "N/A")
                    }
                }
            }
        } else if (state.transportType == NetworkTransportType.CELLULAR) {
            item {
                SectionHeader(title = "Cellular Parameters")
            }

            item {
                CyberCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DetailRow("Carrier Operator", state.carrierName ?: "Mobile Provider")
                        DetailRow("Subscription State", state.mobileNetworkType ?: "Cellular Active")
                        DetailRow("Metered Billing", if (state.isMetered) "Metered (Standard Data Plan)" else "Unmetered")
                    }
                }
            }
        }

        // Capabilities & Flags
        item {
            SectionHeader(title = "Network Capabilities (OS Flags)", icon = Icons.Default.Info)
        }

        item {
            CyberCard {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CapabilityItem("Validated Internet", state.isValidated, "Android validated real outbound connection")
                    CapabilityItem("Captive Portal", state.isCaptivePortal, "Network intercepted by gateway login")
                    CapabilityItem("VPN Encrypted Tunnel", state.isVpnActive, "Encrypted overlay network in effect")
                    CapabilityItem("Metered Connection", state.isMetered, "Data quota or billing rates apply")
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = CyberTextMuted,
            fontFamily = FontFamily.Monospace
        )
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = CyberTextPrimary,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
private fun CapabilityItem(title: String, isFlagged: Boolean, desc: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = CyberTextPrimary
            )
            Text(
                text = desc,
                fontSize = 10.sp,
                color = CyberTextMuted
            )
        }
        StatusBadge(
            statusText = if (isFlagged) "YES" else "NO",
            color = if (isFlagged) CyberAccent else CyberTextMuted
        )
    }
}
