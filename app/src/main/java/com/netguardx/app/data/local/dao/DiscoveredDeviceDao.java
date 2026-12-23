package com.netguardx.app.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;
import com.netguardx.app.data.local.entity.DiscoveredDevice;
import java.util.List;

@Dao
public interface DiscoveredDeviceDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(DiscoveredDevice device);

    @Update
    void update(DiscoveredDevice device);

    @Query("SELECT * FROM discovered_devices ORDER BY lastSeenTimestamp DESC")
    LiveData<List<DiscoveredDevice>> getAllDevices();

    @Query("SELECT * FROM discovered_devices WHERE ipAddress = :ipAddress LIMIT 1")
    DiscoveredDevice findByIp(String ipAddress);

    @Query("SELECT * FROM discovered_devices WHERE status = 'REACHABLE' ORDER BY ipAddress ASC")
    LiveData<List<DiscoveredDevice>> getReachableDevices();

    @Query("SELECT COUNT(*) FROM discovered_devices")
    LiveData<Integer> getTotalDeviceCount();

    @Query("SELECT COUNT(*) FROM discovered_devices WHERE isNewlyObserved = 1")
    LiveData<Integer> getNewlyObservedCount();

    @Query("UPDATE discovered_devices SET isNewlyObserved = 0 WHERE id = :id")
    void markAsKnown(long id);

    @Query("DELETE FROM discovered_devices WHERE id = :id")
    void deleteById(long id);

    @Query("DELETE FROM discovered_devices")
    void clearAll();
}
