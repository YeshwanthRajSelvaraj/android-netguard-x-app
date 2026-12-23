package com.netguardx.app.ui.screens.devices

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Router
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import com.netguardx.app.data.local.entity.DiscoveredDevice
import com.netguardx.app.ui.components.CyberCard
import com.netguardx.app.ui.components.SectionHeader
import com.netguardx.app.ui.components.StatusBadge
import com.netguardx.app.ui.theme.CyberAccent
import com.netguardx.app.ui.theme.CyberBg
import com.netguardx.app.ui.theme.CyberBorder
import com.netguardx.app.ui.theme.CyberDanger
import com.netguardx.app.ui.theme.CyberPrimary
import com.netguardx.app.ui.theme.CyberSurfaceVariant
import com.netguardx.app.ui.theme.CyberTextMuted
import com.netguardx.app.ui.theme.CyberTextPrimary
import com.netguardx.app.ui.theme.CyberTextSecondary
import com.netguardx.app.ui.theme.CyberWarning
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DeviceDiscoveryScreen(
    viewModel: DeviceDiscoveryViewModel,
    modifier: Modifier = Modifier
) {
    val progress by viewModel.scanProgress.collectAsState()
    val devices by viewModel.devicesList.collectAsState()
    val totalCount by viewModel.totalCount.collectAsState()
    val newlyObservedCount by viewModel.newlyObservedCount.collectAsState()

    val timeFormatter = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Screen Header
        item {
            Column {
                Text(
                    text = "LOCAL NETWORK DEVICES",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.sp,
                    color = CyberPrimary
                )
                Text(
                    text = "Authorized Subnet Reachability & Device Inventory",
                    fontSize = 11.sp,
                    color = CyberTextMuted,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        // Action & Scan Progress Card
        item {
            CyberCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "AUDIT TARGET SUBNET",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = CyberTextMuted
                            )
                            Text(
                                text = progress.currentSubnet.ifBlank { "Local Network Interface" },
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = CyberTextPrimary
                            )
                        }

                        StatusBadge(
                            statusText = if (progress.isScanning) "SCANNING..." else "READY",
                            color = if (progress.isScanning) CyberWarning else CyberAccent
                        )
                    }

                    if (progress.isScanning) {
                        val progressFraction = if (progress.totalToScan > 0) {
                            progress.scannedCount.toFloat() / progress.totalToScan.toFloat()
                        } else 0f
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            LinearProgressIndicator(
                                progress = { progressFraction },
                                modifier = Modifier.fillMaxWidth().height(6.dp),
                                color = CyberPrimary,
                                trackColor = CyberSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Probing hosts: ${progress.scannedCount}/${progress.totalToScan}",
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = CyberTextMuted
                                )
                                Text(
                                    text = "Found: ${progress.discoveredCount}",
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = CyberAccent
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { viewModel.startScan(checkPorts = true) },
                            enabled = !progress.isScanning,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = CyberPrimary)
                        ) {
                            if (progress.isScanning) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = CyberBg)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("AUDITING...", color = CyberBg, fontFamily = FontFamily.Monospace)
                            } else {
                                Icon(Icons.Default.Lan, contentDescription = null, tint = CyberBg, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("START LOCAL SCAN", color = CyberBg, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                            }
                        }

                        if (devices.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { viewModel.clearInventory() },
                                enabled = !progress.isScanning,
                                border = ButtonDefaults.outlinedButtonBorder.copy(
                                    brush = androidx.compose.ui.graphics.SolidColor(CyberBorder)
                                )
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = CyberTextMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    if (progress.error != null) {
                        Text(
                            text = progress.error!!,
                            color = CyberDanger,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // Summary Badges Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryTile(label = "INVENTORY", value = "$totalCount Nodes", color = CyberTextPrimary, modifier = Modifier.weight(1f))
                SummaryTile(label = "NEWLY OBSERVED", value = "$newlyObservedCount New", color = if (newlyObservedCount > 0) CyberWarning else CyberAccent, modifier = Modifier.weight(1f))
                SummaryTile(label = "ACTIVE NOW", value = "${devices.count { it.status == "REACHABLE" }} Online", color = CyberAccent, modifier = Modifier.weight(1f))
            }
        }

        // Device Inventory List
        item {
            SectionHeader(title = "Discovered Device Inventory", icon = Icons.Default.Devices)
        }

        if (devices.isEmpty() && !progress.isScanning) {
            item {
                CyberCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.Router, contentDescription = null, tint = CyberTextMuted, modifier = Modifier.size(40.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No devices in local inventory yet.",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = CyberTextSecondary
                        )
                        Text(
                            text = "Tap 'START LOCAL SCAN' to probe reachable hosts on this subnet.",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = CyberTextMuted
                        )
                    }
                }
            }
        } else {
            items(devices, key = { it.id }) { device ->
                DiscoveredDeviceCard(
                    device = device,
                    onAcknowledge = { viewModel.markDeviceAsKnown(device.id) },
                    timeFormatter = timeFormatter
                )
            }
        }

        // Privacy and Android Limitations Notice
        item {
            CyberCard {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = CyberTextMuted, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "LEGAL & ANDROID ARCHITECTURAL BOUNDARIES",
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            color = CyberTextMuted
                        )
                    }
                    Text(
                        text = "• Discovery only targets the local RFC 1918 IPv4 subnet to which your device is currently linked.",
                        fontSize = 11.sp,
                        color = CyberTextMuted
                    )
                    Text(
                        text = "• Android 10+ restricts ARP table inspection (/proc/net/arp) to prevent hardware MAC address tracking. MAC addresses are therefore reported as privacy-restricted.",
                        fontSize = 11.sp,
                        color = CyberTextMuted
                    )
                    Text(
                        text = "• Client isolation on guest Wi-Fi routers and host firewalls may drop discovery probes. Failure to discover a host does not guarantee it is absent.",
                        fontSize = 11.sp,
                        color = CyberTextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .background(CyberSurfaceVariant, RoundedCornerShape(8.dp))
            .border(1.dp, CyberBorder, RoundedCornerShape(8.dp))
            .padding(10.dp)
    ) {
        Column {
            Text(text = label, fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = CyberTextMuted)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = value, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = color)
        }
    }
}

@Composable
private fun DiscoveredDeviceCard(
    device: DiscoveredDevice,
    onAcknowledge: () -> Unit,
    timeFormatter: SimpleDateFormat
) {
    CyberCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = device.ipAddress,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = CyberTextPrimary
                    )
                    Text(
                        text = if (device.hostname.isNotBlank()) device.hostname else "Hostname Unresolved",
                        fontSize = 11.sp,
                        color = CyberTextSecondary
                    )
                }

                StatusBadge(
                    statusText = if (device.isNewlyObserved) "NEWLY OBSERVED" else device.status,
                    color = if (device.isNewlyObserved) CyberWarning
                    else if (device.status == "REACHABLE") CyberAccent
                    else CyberTextMuted
                )
            }

            // Technical details row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(text = "MAC ADDRESS", fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = CyberTextMuted)
                    Text(text = device.macAddress, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = CyberTextSecondary)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(text = "AUDIT PORTS", fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = CyberTextMuted)
                    Text(text = device.openPorts, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = CyberAccent)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Last seen: ${timeFormatter.format(Date(device.lastSeenTimestamp))}",
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    color = CyberTextMuted
                )

                if (device.isNewlyObserved) {
                    Text(
                        text = "Acknowledge Device",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = CyberPrimary,
                        modifier = Modifier.clickable { onAcknowledge() }
                    )
                }
            }
        }
    }
}
