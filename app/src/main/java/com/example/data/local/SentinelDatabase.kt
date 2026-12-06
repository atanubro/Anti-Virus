package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ScanRecordEntity::class,
        ThreatFindingEntity::class,
        QuarantineItemEntity::class,
        AllowlistItemEntity::class,
        FirewallRuleEntity::class,
        FirewallLogEntity::class,
        SecurityAlertEntity::class,
        VaultItemEntity::class,
        ThreatSignatureEntity::class,
        LockedAppEntity::class,
        SecurityLogEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class SentinelDatabase : RoomDatabase() {
    abstract fun securityDao(): SecurityDao

    companion object {
        @Volatile
        private var INSTANCE: SentinelDatabase? = null

        fun getInstance(context: Context): SentinelDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SentinelDatabase::class.java,
                    "sentinel_guard_security.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
