package com.netguardx.app.ui.screens.events

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.netguardx.app.data.local.entity.SecurityEvent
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
fun EventsScreen(
    viewModel: EventsViewModel,
    modifier: Modifier = Modifier
) {
    val events by viewModel.events.collectAsState()
    val filter by viewModel.statusFilter.collectAsState()
    val unresolvedCount by viewModel.unresolvedCount.collectAsState()
    val totalCount by viewModel.totalCount.collectAsState()

    val timeFormatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBg)
            .padding(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "SECURITY EVENTS",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.sp,
                    color = CyberPrimary
                )
                Text(
                    text = "$unresolvedCount active threats / $totalCount total records",
                    fontSize = 11.sp,
                    color = CyberTextMuted,
                    fontFamily = FontFamily.Monospace
                )
            }

            if (events.isNotEmpty()) {
                IconButton(onClick = { viewModel.clearAll() }) {
                    Icon(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = "Clear All",
                        tint = CyberDanger
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Filter chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("ALL", "UNRESOLVED", "RESOLVED").forEach { f ->
                FilterChip(
                    selected = filter == f,
                    onClick = { viewModel.setFilter(f) },
                    label = {
                        Text(
                            text = f,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyberPrimary.copy(alpha = 0.2f),
                        selectedLabelColor = CyberPrimary,
                        containerColor = CyberSurfaceVariant,
                        labelColor = CyberTextMuted
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (events.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "NO SECURITY EVENTS",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = CyberTextMuted
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Detected threats and diagnostic logs will be safely stored in the local Room database.",
                        fontSize = 12.sp,
                        color = CyberTextMuted,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(events, key = { it.id }) { event ->
                    DetailedEventCard(
                        event = event,
                        timeFormatter = timeFormatter,
                        onResolve = { viewModel.markResolved(event.id, !event.resolved) },
                        onDelete = { viewModel.deleteEvent(event.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailedEventCard(
    event: SecurityEvent,
    timeFormatter: SimpleDateFormat,
    onResolve: () -> Unit,
    onDelete: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    val severityColor = when (event.severity.uppercase()) {
        "CRITICAL", "HIGH" -> CyberDanger
        "MEDIUM" -> CyberWarning
        "LOW" -> CyberPrimary
        else -> CyberAccent
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(CyberSurfaceVariant, RoundedCornerShape(10.dp))
            .border(1.dp, if (event.resolved) CyberBorder else severityColor.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
            .clickable { expanded = !expanded }
            .padding(14.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusBadge(statusText = event.severity, color = severityColor)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = event.networkType,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        color = CyberTextMuted
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (event.resolved) {
                        Text(
                            text = "RESOLVED",
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            color = CyberAccent
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = CyberTextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = event.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = CyberTextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = event.description,
                fontSize = 12.sp,
                color = CyberTextSecondary
            )

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = timeFormatter.format(Date(event.timestamp)),
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                color = CyberTextMuted
            )

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    if (event.evidence.isNotBlank()) {
                        Text(
                            text = "FORENSIC EVIDENCE:",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = CyberPrimary
                        )
                        Text(
                            text = event.evidence,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = CyberTextSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    if (event.recommendation.isNotBlank()) {
                        Text(
                            text = "RECOMMENDED MITIGATION:",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = CyberAccent
                        )
                        Text(
                            text = event.recommendation,
                            fontSize = 11.sp,
                            color = CyberTextSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onResolve,
                            border = ButtonDefaults.outlinedButtonBorder.copy(
                                brush = androidx.compose.ui.graphics.SolidColor(CyberBorder)
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = if (event.resolved) CyberWarning else CyberAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (event.resolved) "MARK UNRESOLVED" else "RESOLVE",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = if (event.resolved) CyberWarning else CyberAccent
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(onClick = onDelete) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete",
                                tint = CyberDanger,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
