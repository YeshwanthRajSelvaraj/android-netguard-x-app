package com.netguardx.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Dashboard : Screen("dashboard", "Dashboard", Icons.Default.Shield)
    object PreConnection : Screen("pre_connection", "Pre-Scan", Icons.Default.NetworkCheck)
    object Monitor : Screen("monitor", "Monitor", Icons.Default.Analytics)
    object Scanner : Screen("scanner", "Scanner", Icons.Default.Security)
    object DeviceDiscovery : Screen("devices", "Devices", Icons.Default.Devices)
    object NetworkDetails : Screen("network", "Network", Icons.Default.Lan)
    object Events : Screen("events", "Events", Icons.Default.History)
    object Settings : Screen("settings", "Settings", Icons.Default.Settings)
}
