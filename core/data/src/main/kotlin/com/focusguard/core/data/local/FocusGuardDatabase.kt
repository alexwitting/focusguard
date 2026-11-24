package com.focusguard.core.data.local

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.DeleteTable
import androidx.room.RoomDatabase
import androidx.room.migration.AutoMigrationSpec
import com.focusguard.core.data.local.dao.AppBlockRuleDao
import com.focusguard.core.data.local.dao.PauseDao
import com.focusguard.core.data.local.dao.UsageDao
import com.focusguard.core.data.local.dao.WebBlockRuleDao
import com.focusguard.core.data.local.entity.AppBlockRuleEntity
import com.focusguard.core.data.local.entity.AppUsageSessionEntity
import com.focusguard.core.data.local.entity.BlockedAttemptEntity
import com.focusguard.core.data.local.entity.WebBlockRuleEntity
import com.focusguard.core.data.local.entity.WebsitePauseEntity

@Database(
    entities = [
        AppBlockRuleEntity::class,
        WebBlockRuleEntity::class,
        AppUsageSessionEntity::class,
        BlockedAttemptEntity::class,
        WebsitePauseEntity::class,
    ],
    version = 3,
    exportSchema = true,
    // 2: website_pauses. 3: extension_records dropped.
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3, spec = FocusGuardDatabase.DropExtensions::class),
    ],
)
abstract class FocusGuardDatabase : RoomDatabase() {
    abstract fun appBlockRuleDao(): AppBlockRuleDao

    abstract fun webBlockRuleDao(): WebBlockRuleDao

    abstract fun usageDao(): UsageDao

    abstract fun pauseDao(): PauseDao

    @DeleteTable(tableName = "extension_records")
    class DropExtensions : AutoMigrationSpec
}
