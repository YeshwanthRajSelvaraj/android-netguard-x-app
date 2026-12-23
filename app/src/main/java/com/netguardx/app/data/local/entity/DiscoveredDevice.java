package com.netguardx.app.data.local.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "discovered_devices")
public class DiscoveredDevice {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public String ipAddress;
    public String macAddress;
    public String hostname;
    public String status;
    public String openPorts;
    public long firstSeenTimestamp;
    public long lastSeenTimestamp;
    public boolean isNewlyObserved;
    public String vendor;

    public DiscoveredDevice() {
        this.ipAddress = "";
        this.macAddress = "Restricted (Android Privacy Sandbox)";
        this.hostname = "";
        this.status = "REACHABLE";
        this.openPorts = "None";
        this.firstSeenTimestamp = System.currentTimeMillis();
        this.lastSeenTimestamp = System.currentTimeMillis();
        this.isNewlyObserved = true;
        this.vendor = "Unknown";
    }

    public DiscoveredDevice(long id, String ipAddress, String macAddress, String hostname,
                            String status, String openPorts, long firstSeenTimestamp,
                            long lastSeenTimestamp, boolean isNewlyObserved, String vendor) {
        this.id = id;
        this.ipAddress = ipAddress;
        this.macAddress = macAddress;
        this.hostname = hostname;
        this.status = status;
        this.openPorts = openPorts;
        this.firstSeenTimestamp = firstSeenTimestamp;
        this.lastSeenTimestamp = lastSeenTimestamp;
        this.isNewlyObserved = isNewlyObserved;
        this.vendor = vendor;
    }

    public DiscoveredDevice(String ipAddress, String macAddress, String hostname,
                            String status, String openPorts, long firstSeenTimestamp,
                            long lastSeenTimestamp, boolean isNewlyObserved, String vendor) {
        this(0, ipAddress, macAddress, hostname, status, openPorts, firstSeenTimestamp, lastSeenTimestamp, isNewlyObserved, vendor);
    }
}
