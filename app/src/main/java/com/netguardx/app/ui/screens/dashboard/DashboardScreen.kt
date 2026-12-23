package com.netguardx.app.ui.screens.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SignalWifi4Bar
import androidx.compose.material.icons.filled.SignalWifiOff
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.netguardx.app.data.model.NetworkTransportType
import com.netguardx.app.ui.components.CyberCard
import com.netguardx.app.ui.components.MetricTile
import com.netguardx.app.ui.components.SectionHeader
import com.netguardx.app.ui.components.SecurityScoreDial
import com.netguardx.app.ui.components.StatusBadge
import com.netguardx.app.ui.theme.CyberAccent
import com.netguardx.app.ui.theme.CyberBg
import com.netguardx.app.ui.theme.CyberBorder
import com.netguardx.app.ui.theme.CyberDanger
import com.netguardx.app.ui.theme.CyberPrimary
import com.netguardx.app.ui.theme.CyberSecondary
import com.netguardx.app.ui.theme.CyberSurfaceVariant
import com.netguardx.app.ui.theme.CyberTextMuted
import com.netguardx.app.ui.theme.CyberTextPrimary
import com.netguardx.app.ui.theme.CyberTextSecondary
import com.netguardx.app.ui.theme.CyberWarning
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onNavigateToScanner: () -> Unit,
    onNavigateToEvents: () -> Unit,
    onNavigateToPreConnection: () -> Unit = {},
    onNavigateToDevices: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val netState by viewModel.networkState.collectAsState()
    val scoreResult by viewModel.securityScore.collectAsState()
    val isMonitoring by viewModel.isMonitoringActive.collectAsState()
    val totalEvents by viewModel.totalEventsCount.collectAsState()
    val unresolvedEvents by viewModel.unresolvedCount.collectAsState()
    val traffic by viewModel.trafficData.collectAsState()

    val timeFormatter = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // App Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "NETGUARD-X",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 2.sp,
                        color = CyberPrimary
                    )
                    Text(
                        text = "Network Threat Detection System",
                        fontSize = 11.sp,
                        color = CyberTextMuted,
                        fontFamily = FontFamily.Monospace
                    )
                }

                // Monitoring status pill
                Row(
                    modifier = Modifier
                        .background(
                            if (isMonitoring) CyberAccent.copy(alpha = 0.15f) else CyberSurfaceVariant,
                            RoundedCornerShape(12.dp)
                        )
                        .border(
                            1.dp,
                            if (isMonitoring) CyberAccent.copy(alpha = 0.5f) else CyberBorder,
                            RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(
                                if (isMonitoring) CyberAccent else CyberTextMuted,
                                CircleShape
                            )
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isMonitoring) "ACTIVE" else "STANDBY",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = if (isMonitoring) CyberAccent else CyberTextMuted
                    )
                }
            }
        }

        // Active Transport Card
        item {
            CyberCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .background(CyberPrimary.copy(alpha = 0.15f), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when (netState.transportType) {
                                    NetworkTransportType.WIFI -> Icons.Default.Wifi
                                    NetworkTransportType.NONE -> Icons.Default.SignalWifiOff
                                    else -> Icons.Default.SignalWifi4Bar
                                },
                                contentDescription = null,
                                tint = CyberPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "ACTIVE NETWORK",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = CyberTextMuted
                            )
                            Text(
                                text = netState.transportType.displayName,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = CyberTextPrimary
                            )
                            val subLabel = when (netState.transportType) {
                                NetworkTransportType.WIFI -> netState.wifiSsid ?: "Wi-Fi Connected"
                                NetworkTransportType.CELLULAR -> netState.carrierName ?: "Cellular"
                                else -> "No active transport"
                            }
                            Text(
                                text = subLabel,
                                fontSize = 12.sp,
                                color = CyberTextSecondary
                            )
                        }
                    }

                    StatusBadge(
                        statusText = if (netState.isConnected) {
                            if (netState.isValidated) "VALIDATED" else "CONNECTED"
                        } else "OFFLINE",
                        color = if (netState.isValidated) CyberAccent else if (netState.isConnected) CyberWarning else CyberDanger
                    )
                }
            }
        }

        // Security Score Dial Card
        item {
            CyberCard {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "REAL-TIME SECURITY RATING",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = CyberTextMuted,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    SecurityScoreDial(
                        score = scoreResult.totalScore,
                        status = scoreResult.status
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    // Breakdown Quick Pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ScoreCategoryPill("Wi-Fi", scoreResult.wifiScore, scoreResult.maxWifiScore)
                        ScoreCategoryPill("Internet", scoreResult.internetValidationScore, scoreResult.maxInternetValidationScore)
                        ScoreCategoryPill("DNS", scoreResult.dnsSecurityScore, scoreResult.maxDnsSecurityScore)
                        ScoreCategoryPill("VPN", scoreResult.vpnProtectionScore, scoreResult.maxVpnProtectionScore)
                    }
                }
            }
        }

        // Action Buttons Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { viewModel.triggerQuickScan(); onNavigateToScanner() },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = CyberPrimary)
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = CyberBg,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "SECURITY AUDIT",
                        color = CyberBg,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                OutlinedButton(
                    onClick = { viewModel.toggleMonitoring() },
                    modifier = Modifier.weight(1f),
                    border = ButtonDefaults.outlinedButtonBorder.copy(
                        brush = androidx.compose.ui.graphics.SolidColor(
                            if (isMonitoring) CyberDanger else CyberAccent
                        )
                    )
                ) {
                    Text(
                        text = if (isMonitoring) "STOP MONITOR" else "START MONITOR",
                        color = if (isMonitoring) CyberDanger else CyberAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        // New Security Modules Action Row (Pre-Connection Check & Device Discovery)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Pre-Connection Scanner Card
                CyberCard(modifier = Modifier.weight(1f)) {
                    Column(
                        modifier = Modifier.clickable { onNavigateToPreConnection() },
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.NetworkCheck,
                                contentDescription = null,
                                tint = CyberPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "PRE-SCAN",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = CyberPrimary
                            )
                        }
                        Text(
                            text = "Check Wi-Fi / cellular safety before connecting.",
                            fontSize = 11.sp,
                            color = CyberTextSecondary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Text(
                                text = "Pre-Check",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = CyberAccent,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = CyberAccent,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }

                // Local Device Discovery Card
                CyberCard(modifier = Modifier.weight(1f)) {
                    Column(
                        modifier = Modifier.clickable { onNavigateToDevices() },
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Devices,
                                contentDescription = null,
                                tint = CyberAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "LAN AUDIT",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = CyberAccent
                            )
                        }
                        Text(
                            text = "Discover reachable devices on current subnet.",
                            fontSize = 11.sp,
                            color = CyberTextSecondary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Text(
                                text = "Audit LAN",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = CyberPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = CyberPrimary,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }
        }

        // Live Real-Time Network Parameters Grid
        item {
            SectionHeader(title = "Network Parameters", icon = Icons.Default.NetworkCheck)
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricTile(
                    label = "Local IP",
                    value = netState.localIpv4 ?: "N/A",
                    modifier = Modifier.weight(1f),
                    subValue = netState.interfaceName ?: "No interface"
                )
                MetricTile(
                    label = "Gateway Router",
                    value = netState.gateway ?: "N/A",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricTile(
                    label = "DNS Resolver",
                    value = netState.dnsServers.firstOrNull() ?: "None",
                    modifier = Modifier.weight(1f),
                    subValue = if (netState.isPrivateDnsActive) "DoT Encrypted" else "Plaintext UDP"
                )
                MetricTile(
                    label = "Threat Events",
                    value = "$unresolvedEvents Active",
                    accentColor = if (unresolvedEvents > 0) CyberDanger else CyberAccent,
                    modifier = Modifier.weight(1f),
                    subValue = "$totalEvents Total logged"
                )
            }
        }

        // Aggregate Traffic Stats Card
        item {
            SectionHeader(title = "Traffic Bandwidth (TrafficStats)")
        }

        item {
            CyberCard {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "AGGREGATE DEVICE THROUGHPUT",
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            color = CyberTextMuted
                        )
                        Text(
                            text = "Last: ${timeFormatter.format(Date(traffic.sampleTimestamp))}",
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            color = CyberTextMuted
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowDownward,
                                contentDescription = null,
                                tint = CyberAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Column {
                                Text(
                                    text = "DL RATE",
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = CyberTextMuted
                                )
                                Text(
                                    text = traffic.formatRate(traffic.rxRateBytesPerSec),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = CyberTextPrimary
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowUpward,
                                contentDescription = null,
                                tint = CyberPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Column {
                                Text(
                                    text = "UL RATE",
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = CyberTextMuted
                                )
                                Text(
                                    text = traffic.formatRate(traffic.txRateBytesPerSec),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = CyberTextPrimary
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Session: Rx ${traffic.formatBytes(traffic.sessionRxBytes)} | Tx ${traffic.formatBytes(traffic.sessionTxBytes)} (Standard Android API aggregate)",
                        fontSize = 10.sp,
                        color = CyberTextMuted,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

@Composable
private fun ScoreCategoryPill(title: String, score: Int, max: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = title,
            fontSize = 10.sp,
            color = CyberTextMuted,
            fontFamily = FontFamily.Monospace
        )
        Text(
            text = "$score/$max",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (score == max) CyberAccent else if (score > max / 2) CyberWarning else CyberDanger,
            fontFamily = FontFamily.Monospace
        )
    }
}
