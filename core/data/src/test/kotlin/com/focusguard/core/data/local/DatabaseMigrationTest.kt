package com.focusguard.core.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Upgrades a version 1 database, with data in it, through each schema version. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DatabaseMigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), FocusGuardDatabase::class.java)

    @Test
    fun `version 1 data survives the upgrade, the pause table is added and the extension table dropped`() {
        helper.createDatabase(DB, 1).use { db ->
            db.execSQL("INSERT INTO web_block_rules (domain, blockSubdomains, enabled) VALUES ('reddit.com', 1, 1)")
            db.execSQL("INSERT INTO extension_records (packageName, date) VALUES ('com.app', 1)")
        }

        helper.runMigrationsAndValidate(DB, 2, true).close()
        val upgraded = helper.runMigrationsAndValidate(DB, 3, true)

        upgraded.query("SELECT domain FROM web_block_rules").use { cursor ->
            cursor.moveToFirst()
            assertEquals("reddit.com", cursor.getString(0))
        }
        upgraded.execSQL("INSERT INTO website_pauses (domain, startedAt, endsAt) VALUES ('reddit.com', 1, 2)")
        upgraded.query("SELECT COUNT(*) FROM website_pauses").use { cursor ->
            cursor.moveToFirst()
            assertEquals(1, cursor.getInt(0))
        }
        upgraded.query("SELECT COUNT(*) FROM sqlite_master WHERE name = 'extension_records'").use { cursor ->
            cursor.moveToFirst()
            assertEquals(0, cursor.getInt(0))
        }
    }

    private companion object {
        const val DB = "migration-test"
    }
}
