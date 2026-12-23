package com.netguardx.app.ui.screens.scanner

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import com.netguardx.app.data.model.CheckStatus
import com.netguardx.app.data.model.SecurityCheckItem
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
fun ScannerScreen(
    viewModel: ScannerViewModel,
    modifier: Modifier = Modifier
) {
    val scoreResult by viewModel.securityScore.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val progress by viewModel.scanProgress.collectAsState()
    val scanStepMsg by viewModel.currentScanningCheck.collectAsState()

    val timeFormatter = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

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
                        text = "SECURITY SCANNER",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.sp,
                        color = CyberPrimary
                    )
                    Text(
                        text = "Comprehensive Network Security Engine",
                        fontSize = 11.sp,
                        color = CyberTextMuted,
                        fontFamily = FontFamily.Monospace
                    )
                }

                StatusBadge(
                    statusText = scoreResult.status.displayName,
                    color = if (scoreResult.totalScore >= 90) CyberAccent else if (scoreResult.totalScore >= 70) CyberWarning else CyberDanger
                )
            }
        }

        // Scan Action Card
        item {
            CyberCard {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "OVERALL AUDIT SCORE",
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = CyberTextMuted
                            )
                            Text(
                                text = "${scoreResult.totalScore} / 100",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = CyberPrimary
                            )
                        }

                        Button(
                            onClick = { viewModel.runSecurityScan() },
                            enabled = !isScanning,
                            colors = ButtonDefaults.buttonColors(containerColor = CyberPrimary)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = CyberBg,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isScanning) "SCANNING..." else "START SCAN",
                                color = CyberBg,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    if (isScanning) {
                        Spacer(modifier = Modifier.height(12.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth(),
                            color = CyberPrimary,
                            trackColor = CyberSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = scanStepMsg,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = CyberTextSecondary
                        )
                    } else {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Last evaluated at: ${timeFormatter.format(Date(scoreResult.evaluatedAt))}",
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            color = CyberTextMuted
                        )
                    }
                }
            }
        }

        // Weighted Category Breakdown
        item {
            SectionHeader(title = "Weighted Audit Categories", icon = Icons.Default.Security)
        }

        item {
            CyberCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    WeightedBarRow("Wi-Fi & Transport Security", scoreResult.wifiScore, scoreResult.maxWifiScore)
                    WeightedBarRow("Internet Validation", scoreResult.internetValidationScore, scoreResult.maxInternetValidationScore)
                    WeightedBarRow("DNS Security & DoT", scoreResult.dnsSecurityScore, scoreResult.maxDnsSecurityScore)
                    WeightedBarRow("VPN Protection", scoreResult.vpnProtectionScore, scoreResult.maxVpnProtectionScore)
                    WeightedBarRow("Network Stability", scoreResult.stabilityScore, scoreResult.maxStabilityScore)
                    WeightedBarRow("Configuration & Proxy", scoreResult.configScore, scoreResult.maxConfigScore)
                }
            }
        }

        // Detailed Security Checks List
        item {
            SectionHeader(title = "Individual Security Findings (${scoreResult.checks.size})")
        }

        items(scoreResult.checks, key = { it.id }) { check ->
            SecurityCheckCard(check = check)
        }
    }
}

@Composable
private fun WeightedBarRow(title: String, score: Int, max: Int) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = CyberTextPrimary
            )
            Text(
                text = "$score / $max",
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = if (score == max) CyberAccent else if (score > max / 2) CyberWarning else CyberDanger
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { (score.toFloat() / max).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp),
            color = if (score == max) CyberAccent else if (score > max / 2) CyberWarning else CyberDanger,
            trackColor = CyberSurfaceVariant
        )
    }
}

@Composable
private fun SecurityCheckCard(check: SecurityCheckItem) {
    val (statusColor, statusIcon) = when (check.status) {
        CheckStatus.PASS -> Pair(CyberAccent, Icons.Default.CheckCircle)
        CheckStatus.WARNING -> Pair(CyberWarning, Icons.Default.Warning)
        CheckStatus.FAIL -> Pair(CyberDanger, Icons.Default.Error)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(CyberSurfaceVariant, RoundedCornerShape(8.dp))
            .border(1.dp, CyberBorder, RoundedCornerShape(8.dp))
            .padding(12.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = check.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CyberTextPrimary
                    )
                }

                StatusBadge(
                    statusText = "${check.scoreEarned}/${check.maxScore} PTS",
                    color = statusColor
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = check.explanation,
                fontSize = 12.sp,
                color = CyberTextSecondary
            )

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Technical probe: ${check.technicalDetail}",
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                color = CyberTextMuted
            )
        }
    }
}
