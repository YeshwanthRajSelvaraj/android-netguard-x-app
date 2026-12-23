package com.netguardx.app.data.local.entity

fun createSecurityEvent(
    eventType: String,
    severity: String,
    title: String,
    description: String,
    evidence: String,
    networkType: String,
    resolved: Boolean = false,
    recommendation: String = "",
    timestamp: Long = System.currentTimeMillis()
): SecurityEvent {
    return SecurityEvent(
        0L,
        timestamp,
        eventType,
        severity,
        title,
        description,
        evidence,
        networkType,
        resolved,
        recommendation
    )
}
