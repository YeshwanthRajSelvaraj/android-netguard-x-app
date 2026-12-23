package com.netguardx.app.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import com.netguardx.app.data.local.entity.SecurityEvent;
import java.util.List;

@Dao
public interface SecurityEventDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(SecurityEvent event);

    @Query("SELECT * FROM security_events ORDER BY timestamp DESC")
    LiveData<List<SecurityEvent>> getAllEvents();

    @Query("SELECT * FROM security_events ORDER BY timestamp DESC LIMIT :limit")
    LiveData<List<SecurityEvent>> getRecentEvents(int limit);

    @Query("SELECT * FROM security_events WHERE resolved = 0 ORDER BY timestamp DESC")
    LiveData<List<SecurityEvent>> getUnresolvedEvents();

    @Query("SELECT COUNT(*) FROM security_events WHERE resolved = 0")
    LiveData<Integer> getUnresolvedCount();

    @Query("SELECT COUNT(*) FROM security_events")
    LiveData<Integer> getTotalCount();

    @Query("SELECT COUNT(*) FROM security_events WHERE timestamp >= :sinceTimestamp")
    LiveData<Integer> getCountSince(long sinceTimestamp);

    @Query("SELECT COUNT(*) FROM security_events WHERE severity = :severity")
    LiveData<Integer> getCountBySeverity(String severity);

    @Query("UPDATE security_events SET resolved = :resolved WHERE id = :id")
    void setResolved(long id, boolean resolved);

    @Query("DELETE FROM security_events WHERE id = :id")
    void deleteById(long id);

    @Query("DELETE FROM security_events")
    void clearAll();
}
