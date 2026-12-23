package com.netguardx.app.data.local.database;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;
import com.netguardx.app.data.local.dao.DiscoveredDeviceDao;
import com.netguardx.app.data.local.dao.SecurityEventDao;
import com.netguardx.app.data.local.entity.DiscoveredDevice;
import com.netguardx.app.data.local.entity.SecurityEvent;

@Database(entities = {SecurityEvent.class, DiscoveredDevice.class}, version = 2, exportSchema = false)
public abstract class NetGuardDatabase extends RoomDatabase {

    public abstract SecurityEventDao securityEventDao();
    public abstract DiscoveredDeviceDao discoveredDeviceDao();

    public static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            database.execSQL("CREATE TABLE IF NOT EXISTS `discovered_devices` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`ipAddress` TEXT, " +
                    "`macAddress` TEXT, " +
                    "`hostname` TEXT, " +
                    "`status` TEXT, " +
                    "`openPorts` TEXT, " +
                    "`firstSeenTimestamp` INTEGER NOT NULL, " +
                    "`lastSeenTimestamp` INTEGER NOT NULL, " +
                    "`isNewlyObserved` INTEGER NOT NULL, " +
                    "`vendor` TEXT)");
        }
    };

    private static volatile NetGuardDatabase INSTANCE;

    public static NetGuardDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (NetGuardDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                        context.getApplicationContext(),
                        NetGuardDatabase.class,
                        "netguard_x_db"
                    )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration()
                    .build();
                }
            }
        }
        return INSTANCE;
    }
}
