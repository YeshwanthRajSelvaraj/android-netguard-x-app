package com.netguardx.app.data.model

data class ThreatItem(
    val threatId: String,
    val category: EventCategory,
    val severity: SecuritySeverity,
    val title: String,
    val description: String,
    val evidence: String,
    val recommendation: String,
    val timestamp: Long = System.currentTimeMillis()
)
