package com.netguardx.app.data.local.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "security_events")
public class SecurityEvent {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long timestamp;
    public String eventType;
    public String severity;
    public String title;
    public String description;
    public String evidence;
    public String networkType;
    public boolean resolved;
    public String recommendation;

    public SecurityEvent() {
        this.timestamp = System.currentTimeMillis();
        this.eventType = "";
        this.severity = "INFO";
        this.title = "";
        this.description = "";
        this.evidence = "";
        this.networkType = "";
        this.resolved = false;
        this.recommendation = "";
    }

    public SecurityEvent(long id, long timestamp, String eventType, String severity, String title,
                         String description, String evidence, String networkType,
                         boolean resolved, String recommendation) {
        this.id = id;
        this.timestamp = timestamp;
        this.eventType = eventType;
        this.severity = severity;
        this.title = title;
        this.description = description;
        this.evidence = evidence;
        this.networkType = networkType;
        this.resolved = resolved;
        this.recommendation = recommendation;
    }

    public SecurityEvent(String eventType, String severity, String title,
                         String description, String evidence, String networkType,
                         boolean resolved, String recommendation, long timestamp) {
        this(0, timestamp, eventType, severity, title, description, evidence, networkType, resolved, recommendation);
    }
}
