package com.netguardx.app.ui.screens.settings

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
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.netguardx.app.ui.components.CyberCard
import com.netguardx.app.ui.components.SectionHeader
import com.netguardx.app.ui.components.StatusBadge
import com.netguardx.app.ui.theme.CyberAccent
import com.netguardx.app.ui.theme.CyberBg
import com.netguardx.app.ui.theme.CyberBorder
import com.netguardx.app.ui.theme.CyberDanger
import com.netguardx.app.ui.theme.CyberPrimary
import com.netguardx.app.ui.theme.CyberTextMuted
import com.netguardx.app.ui.theme.CyberTextPrimary
import com.netguardx.app.ui.theme.CyberTextSecondary

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isKeystoreSecure by viewModel.isKeystoreSecure.collectAsState()
    val clearSuccess by viewModel.clearDataSuccess.collectAsState()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Column {
                Text(
                    text = "SYSTEM SETTINGS",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.sp,
                    color = CyberPrimary
                )
                Text(
                    text = "Privacy, Cryptography & Data Controls",
                    fontSize = 11.sp,
                    color = CyberTextMuted,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        // Cryptography & Keystore
        item {
            SectionHeader(title = "Hardware Keystore Encryption", icon = Icons.Default.Key)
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
                            text = "ANDROID KEYSTORE (TEE/SE)",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = CyberTextMuted
                        )
                        StatusBadge(
                            statusText = if (isKeystoreSecure) "AES-256-GCM SECURE" else "EMULATED",
                            color = if (isKeystoreSecure) CyberAccent else CyberPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "NetGuard-X utilizes the hardware-isolated AndroidKeyStore provider to generate and protect AES-256-GCM keys. All local forensic logs, threat tokens, and configuration state are cryptographically sealed without cloud exposure.",
                        fontSize = 12.sp,
                        color = CyberTextSecondary
                    )
                }
            }
        }

        // Privacy Policy / Data Handling
        item {
            SectionHeader(title = "Privacy Policy & Platform Guarantees", icon = Icons.Default.PrivacyTip)
        }

        item {
            CyberCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "ZERO TELEMETRY GUARANTEE",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = CyberAccent
                    )
                    Text(
                        text = "• 100% On-Device Processing: All network checks, scoring engines, and threat rules execute strictly on your device processor.\n" +
                                "• No Remote Cloud Uploads: Your IP addresses, DNS queries, and Wi-Fi networks are never transmitted to external servers.\n" +
                                "• No Advertising or Tracking IDs: No third-party analytics SDKs are bundled.\n" +
                                "• Transparent Permission Handling: If location permission is not granted, Wi-Fi SSID/BSSID is replaced with 'Unavailable due to Android privacy restrictions' rather than attempting bypasses.",
                        fontSize = 12.sp,
                        color = CyberTextSecondary
                    )
                }
            }
        }

        // Export Report
        item {
            SectionHeader(title = "Data Management & Export", icon = Icons.Default.VerifiedUser)
        }

        item {
            CyberCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { viewModel.exportReport(context) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = CyberPrimary)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            tint = CyberBg,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "EXPORT FORENSIC AUDIT REPORT",
                            color = CyberBg,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    OutlinedButton(
                        onClick = { viewModel.clearAllData() },
                        modifier = Modifier.fillMaxWidth(),
                        border = ButtonDefaults.outlinedButtonBorder.copy(
                            brush = androidx.compose.ui.graphics.SolidColor(CyberDanger)
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteForever,
                            contentDescription = null,
                            tint = CyberDanger,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (clearSuccess) "ALL LOCAL DATA CLEARED" else "PURGE ALL LOCAL LOGS & DATABASE",
                            color = CyberDanger,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // Project Info
        item {
            CyberCard {
                Column {
                    Text(
                        text = "PROJECT METADATA",
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        color = CyberTextMuted
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "NetGuard-X v1.0.0 (Production Build)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = CyberTextPrimary,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "Final-Year Cybersecurity Engineering Capstone\nArchitecture: Clean Architecture + Jetpack Compose + Room + Coroutines",
                        fontSize = 11.sp,
                        color = CyberTextSecondary
                    )
                }
            }
        }
    }
}
