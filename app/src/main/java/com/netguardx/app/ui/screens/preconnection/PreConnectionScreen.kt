package com.netguardx.app.ui.screens.preconnection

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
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
import com.netguardx.app.data.model.AssessmentNetworkType
import com.netguardx.app.data.model.PreConnectionRiskLevel
import com.netguardx.app.data.model.SecurityProtocol
import com.netguardx.app.ui.components.CyberCard
import com.netguardx.app.ui.components.SectionHeader
import com.netguardx.app.ui.components.StatusBadge
import com.netguardx.app.ui.theme.CyberAccent
import com.netguardx.app.ui.theme.CyberBg
import com.netguardx.app.ui.theme.CyberBorder
import com.netguardx.app.ui.theme.CyberDanger
import com.netguardx.app.ui.theme.CyberPrimary
import com.netguardx.app.ui.theme.CyberSurface
import com.netguardx.app.ui.theme.CyberSurfaceVariant
import com.netguardx.app.ui.theme.CyberTextMuted
import com.netguardx.app.ui.theme.CyberTextPrimary
import com.netguardx.app.ui.theme.CyberTextSecondary
import com.netguardx.app.ui.theme.CyberWarning
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PreConnectionScreen(
    viewModel: PreConnectionViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val nearbyBeacons by viewModel.nearbyBeacons.collectAsState()
    val isAirwavesScanning by viewModel.isAirwavesScanning.collectAsState()
    val airwavesScanMessage by viewModel.airwavesScanMessage.collectAsState()
    val airwavesLastScanTimestamp by viewModel.airwavesLastScanTimestamp.collectAsState()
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
                    text = "SCAN BEFORE CONNECTING",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.sp,
                    color = CyberPrimary
                )
                Text(
                    text = "Pre-Connection Threat Assessment & Cipher Evaluation",
                    fontSize = 11.sp,
                    color = CyberTextMuted,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        // Network Type Tab Selector
        item {
            TabRow(
                selectedTabIndex = state.selectedType.ordinal,
                containerColor = CyberSurface,
                contentColor = CyberPrimary,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[state.selectedType.ordinal]),
                        color = CyberPrimary
                    )
                }
            ) {
                Tab(
                    selected = state.selectedType == AssessmentNetworkType.WIFI,
                    onClick = { viewModel.setNetworkType(AssessmentNetworkType.WIFI) },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Wifi, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Wi-Fi Network", fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                        }
                    }
                )
                Tab(
                    selected = state.selectedType == AssessmentNetworkType.MOBILE,
                    onClick = { viewModel.setNetworkType(AssessmentNetworkType.MOBILE) },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CellTower, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Mobile Network", fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                        }
                    }
                )
            }
        }

        // Nearby Wi-Fi Discovery (OTA Airwaves Scanner)
        if (state.selectedType == AssessmentNetworkType.WIFI) {
            item {
                CyberCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Wifi,
                                    contentDescription = null,
                                    tint = CyberPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text(
                                        text = "NEARBY WI-FI DISCOVERY",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        color = CyberPrimary
                                    )
                                    airwavesLastScanTimestamp?.let {
                                        Text(
                                            text = "Scanned at ${timeFormatter.format(Date(it))}",
                                            fontSize = 9.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = CyberTextMuted
                                        )
                                    }
                                }
                            }

                            // Prominent Scan Nearby Wi-Fi Button
                            Button(
                                onClick = { viewModel.scanNearbyAirwaves() },
                                enabled = !isAirwavesScanning,
                                shape = RoundedCornerShape(6.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CyberPrimary,
                                    contentColor = CyberBg
                                ),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                if (isAirwavesScanning) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = CyberBg
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("SCANNING AIRWAVES...", fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                                } else {
                                    Icon(
                                        Icons.Default.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = CyberBg
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("SCAN NEARBY WI-FI", fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (!airwavesScanMessage.isNullOrBlank()) {
                            Text(
                                text = airwavesScanMessage ?: "",
                                fontSize = 10.sp,
                                color = CyberTextSecondary,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        // Transparent Platform Boundaries & Scan Throttling Notice
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(CyberSurfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                .border(1.dp, CyberBorder, RoundedCornerShape(6.dp))
                                .padding(8.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "• Android Scan Throttling: Android restricts foreground apps to at most 4 Wi-Fi scans per 2 minutes. Cached airwave beacons are retained between cycles.",
                                    fontSize = 9.sp,
                                    color = CyberTextMuted
                                )
                                Text(
                                    text = "• Location Permission: ACCESS_FINE_LOCATION is required by Android to observe 802.11 beacon frames to prevent device location fingerprinting.",
                                    fontSize = 9.sp,
                                    color = CyberTextMuted
                                )
                            }
                        }

                        if (nearbyBeacons.isEmpty() && !isAirwavesScanning) {
                            Text(
                                text = "No beacons detected yet. Tap 'SCAN NEARBY WI-FI' to probe local 2.4/5 GHz airwaves.",
                                fontSize = 11.sp,
                                color = CyberTextSecondary,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                nearbyBeacons.forEach { beacon ->
                                    val isSelected = state.inputSsid == beacon.ssid
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                if (isSelected) CyberPrimary.copy(alpha = 0.12f) else CyberSurfaceVariant,
                                                RoundedCornerShape(8.dp)
                                            )
                                            .border(
                                                1.dp,
                                                if (isSelected) CyberPrimary else CyberBorder,
                                                RoundedCornerShape(8.dp)
                                            )
                                            .padding(10.dp)
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Wifi,
                                                        contentDescription = null,
                                                        tint = when (beacon.protocol) {
                                                            SecurityProtocol.OPEN -> CyberWarning
                                                            SecurityProtocol.WEP -> CyberDanger
                                                            SecurityProtocol.WPA3_SAE -> CyberAccent
                                                            else -> CyberPrimary
                                                        },
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Column {
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Text(
                                                                text = beacon.ssid,
                                                                fontSize = 13.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = CyberTextPrimary,
                                                                fontFamily = FontFamily.Monospace
                                                            )
                                                            if (beacon.isSimulated) {
                                                                Spacer(modifier = Modifier.width(6.dp))
                                                                Text(
                                                                    text = "(Virtual RF)",
                                                                    fontSize = 9.sp,
                                                                    color = CyberTextMuted,
                                                                    fontFamily = FontFamily.Monospace
                                                                )
                                                            }
                                                        }
                                                        Text(
                                                            text = "${beacon.bssid} • ${if (beacon.is5Ghz) "5.0 GHz" else "2.4 GHz"} • Ch ${if (beacon.channel > 0) beacon.channel else "N/A"} (${beacon.frequencyMhz} MHz)",
                                                            fontSize = 10.sp,
                                                            color = CyberTextMuted,
                                                            fontFamily = FontFamily.Monospace
                                                        )
                                                    }
                                                }

                                                // Badges: New/Seen + Encrypted/Open
                                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    // New Network Badge
                                                    Box(
                                                        modifier = Modifier
                                                            .background(
                                                                if (beacon.isNewComparedToPreviousScan) CyberAccent.copy(alpha = 0.2f) else CyberSurfaceVariant,
                                                                RoundedCornerShape(4.dp)
                                                            )
                                                            .border(
                                                                1.dp,
                                                                if (beacon.isNewComparedToPreviousScan) CyberAccent else CyberBorder,
                                                                RoundedCornerShape(4.dp)
                                                            )
                                                            .padding(horizontal = 5.dp, vertical = 2.dp)
                                                    ) {
                                                        Text(
                                                            text = if (beacon.isNewComparedToPreviousScan) "NEW" else "SEEN",
                                                            fontSize = 8.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (beacon.isNewComparedToPreviousScan) CyberAccent else CyberTextMuted,
                                                            fontFamily = FontFamily.Monospace
                                                        )
                                                    }

                                                    // Encryption Status Badge
                                                    val encColor = if (beacon.isEncrypted) CyberPrimary else CyberWarning
                                                    Box(
                                                        modifier = Modifier
                                                            .background(encColor.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                                                            .border(1.dp, encColor, RoundedCornerShape(4.dp))
                                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                                    ) {
                                                        Text(
                                                            text = if (beacon.isEncrypted) beacon.protocol.name.replace("_", " ") else "OPEN",
                                                            fontSize = 8.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = encColor,
                                                            fontFamily = FontFamily.Monospace
                                                        )
                                                    }
                                                }
                                            }

                                            // Signal strength & Action Row
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = "RSSI: ${beacon.levelRssi} dBm (${beacon.signalPercentage}%)",
                                                        fontSize = 10.sp,
                                                        color = CyberTextSecondary,
                                                        fontFamily = FontFamily.Monospace
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(
                                                        text = timeFormatter.format(Date(beacon.timestamp)),
                                                        fontSize = 9.sp,
                                                        color = CyberTextMuted,
                                                        fontFamily = FontFamily.Monospace
                                                    )
                                                }

                                                // Explicit Assess Security Button
                                                Button(
                                                    onClick = { viewModel.selectBeacon(beacon) },
                                                    shape = RoundedCornerShape(4.dp),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = CyberAccent.copy(alpha = 0.2f),
                                                        contentColor = CyberAccent
                                                    ),
                                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                                    modifier = Modifier.height(28.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.Security,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = "ASSESS SECURITY",
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = FontFamily.Monospace
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Wi-Fi Input Form
        if (state.selectedType == AssessmentNetworkType.WIFI) {
            item {
                CyberCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "WI-FI PARAMETERS",
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = CyberTextMuted
                            )
                            if (state.currentConnectedSsid != null) {
                                Text(
                                    text = "Auto-fill detected",
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = CyberAccent,
                                    modifier = Modifier.clickable { viewModel.fillFromCurrentNetwork() }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = state.inputSsid,
                            onValueChange = { viewModel.updateSsid(it) },
                            label = { Text("Network SSID (Name)") },
                            placeholder = { Text("e.g. Office_Guest_WiFi") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CyberPrimary,
                                unfocusedBorderColor = CyberBorder,
                                focusedTextColor = CyberTextPrimary,
                                unfocusedTextColor = CyberTextPrimary,
                                focusedLabelColor = CyberPrimary,
                                unfocusedLabelColor = CyberTextMuted
                            )
                        )

                        OutlinedTextField(
                            value = state.inputBssid,
                            onValueChange = { viewModel.updateBssid(it) },
                            label = { Text("Access Point BSSID (MAC Address, optional)") },
                            placeholder = { Text("e.g. AA:BB:CC:DD:EE:FF") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CyberPrimary,
                                unfocusedBorderColor = CyberBorder,
                                focusedTextColor = CyberTextPrimary,
                                unfocusedTextColor = CyberTextPrimary,
                                focusedLabelColor = CyberPrimary,
                                unfocusedLabelColor = CyberTextMuted
                            )
                        )

                        Text(
                            text = "SECURITY PROTOCOL / ENCRYPTION TYPE",
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            color = CyberTextMuted
                        )

                        // Protocol selector chips
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf(
                                SecurityProtocol.WPA3_SAE,
                                SecurityProtocol.WPA2_PSK,
                                SecurityProtocol.OPEN,
                                SecurityProtocol.WEP,
                                SecurityProtocol.ENTERPRISE
                            )) { proto ->
                                val isSelected = state.selectedProtocol == proto
                                Box(
                                    modifier = Modifier
                                        .background(
                                            if (isSelected) CyberPrimary.copy(alpha = 0.2f) else CyberSurfaceVariant,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .border(
                                            1.dp,
                                            if (isSelected) CyberPrimary else CyberBorder,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable { viewModel.updateProtocol(proto) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = if (proto.isEncrypted) Icons.Default.Lock else Icons.Default.LockOpen,
                                            contentDescription = null,
                                            tint = if (proto == SecurityProtocol.OPEN) CyberWarning else if (proto == SecurityProtocol.WEP) CyberDanger else CyberAccent,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = proto.displayName.split(" ").first(),
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = if (isSelected) CyberPrimary else CyberTextSecondary
                                        )
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = { viewModel.runAssessment() },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !state.isAssessing && state.inputSsid.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = CyberPrimary)
                        ) {
                            if (state.isAssessing) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = CyberBg)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("ANALYZING LINK SECURITY...", color = CyberBg, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Default.Security, contentDescription = null, tint = CyberBg, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("ANALYZE PRE-CONNECTION RISK", color = CyberBg, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Mobile Network Profile
        if (state.selectedType == AssessmentNetworkType.MOBILE) {
            item {
                CyberCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "CELLULAR INTERFACE INSPECTION",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = CyberTextMuted
                        )
                        Text(
                            text = "Android Telephony APIs inspect current radio registration, carrier parameters, and 2G/GSM downgrade risks.",
                            fontSize = 12.sp,
                            color = CyberTextSecondary
                        )

                        Button(
                            onClick = { viewModel.runAssessment() },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !state.isAssessing,
                            colors = ButtonDefaults.buttonColors(containerColor = CyberPrimary)
                        ) {
                            if (state.isAssessing) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = CyberBg)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("EVALUATING CELLULAR...", color = CyberBg, fontFamily = FontFamily.Monospace)
                            } else {
                                Icon(Icons.Default.CellTower, contentDescription = null, tint = CyberBg, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("ANALYZE CELLULAR PROFILE", color = CyberBg, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Assessment Results Section
        val result = state.result
        if (result != null) {
            item {
                SectionHeader(title = "Assessment Results", icon = Icons.Default.Security)
            }

            // Summary Status Card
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
                                    text = result.networkIdentifier,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CyberTextPrimary
                                )
                                Text(
                                    text = "${result.networkType.displayName} • ${timeFormatter.format(Date(result.scanTimestamp))}",
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = CyberTextMuted
                                )
                            }

                            StatusBadge(
                                statusText = result.riskLevelDisplay,
                                color = when (result.status) {
                                    PreConnectionRiskLevel.NO_KNOWN_THREAT -> CyberAccent
                                    PreConnectionRiskLevel.CAUTION -> CyberWarning
                                    PreConnectionRiskLevel.HIGH_RISK -> CyberDanger
                                    PreConnectionRiskLevel.INSUFFICIENT_INFO -> CyberTextMuted
                                    PreConnectionRiskLevel.SCAN_FAILED -> CyberDanger
                                }
                            )
                        }

                        // Score & Confidence row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Safety Rating: ${result.preConnectionScore}/100",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = if (result.preConnectionScore >= 80) CyberAccent else if (result.preConnectionScore >= 50) CyberWarning else CyberDanger
                            )
                            Text(
                                text = "Confidence: ${result.confidence}",
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = CyberTextSecondary
                            )
                        }

                        // Findings list
                        Text(
                            text = "TECHNICAL FINDINGS:",
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            color = CyberTextMuted
                        )
                        result.findings.forEach { finding ->
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(
                                    imageVector = if (result.status == PreConnectionRiskLevel.HIGH_RISK) Icons.Default.Error
                                    else if (result.status == PreConnectionRiskLevel.CAUTION) Icons.Default.Warning
                                    else Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = if (result.status == PreConnectionRiskLevel.HIGH_RISK) CyberDanger
                                    else if (result.status == PreConnectionRiskLevel.CAUTION) CyberWarning
                                    else CyberAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = finding,
                                    fontSize = 12.sp,
                                    color = CyberTextSecondary
                                )
                            }
                        }

                        // Recommended Action box
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(CyberSurfaceVariant, RoundedCornerShape(8.dp))
                                .border(1.dp, CyberBorder, RoundedCornerShape(8.dp))
                                .padding(10.dp)
                        ) {
                            Column {
                                Text(
                                    text = "RECOMMENDED ACTION:",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = CyberPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = result.recommendedAction,
                                    fontSize = 12.sp,
                                    color = CyberTextPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Evidence Examined Breakdown Card
            item {
                CyberCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "EVIDENCE BREAKDOWN (PRE VS POST CONNECTION)",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = CyberTextMuted
                        )

                        result.evidenceExamined.forEach { ev ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = ev.name,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = CyberTextPrimary
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (ev.isPreConnectionAvailable) "[PRE-CONNECT]" else "[POST-CONNECT ONLY]",
                                            fontSize = 9.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = if (ev.isPreConnectionAvailable) CyberAccent else CyberWarning
                                        )
                                    }
                                    Text(
                                        text = ev.notes,
                                        fontSize = 10.sp,
                                        color = CyberTextMuted
                                    )
                                }
                                Text(
                                    text = ev.value,
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = CyberTextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Transparent Limitations Disclosure Card
            if (result.limitations.isNotEmpty()) {
                item {
                    CyberCard {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Info, contentDescription = null, tint = CyberTextMuted, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "ASSESSMENT LIMITATIONS (ANDROID SANDBOX HONESTY)",
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = CyberTextMuted
                                )
                            }
                            result.limitations.forEach { limit ->
                                Text(
                                    text = "• $limit",
                                    fontSize = 11.sp,
                                    color = CyberTextMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
