package com.focusguard.core.system.cooldown

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Detects the phone's clock being moved forward. Within one boot, wall-clock time minus time since
 * boot stays constant unless the clock is changed, so a rise in that value is a forward jump.
 * After a restart the time since boot resets, so a jump made while the phone was off is missed.
 */
@Singleton
class ClockJumpDetector internal constructor(
    private val context: Context,
    private val wallClockMillis: () -> Long,
    private val elapsedSinceBootMillis: () -> Long,
) {
    // Real wall-clock time by definition: the point is to compare it with time since boot.
    @Inject
    constructor(
        @ApplicationContext context: Context,
    ) : this(context, System::currentTimeMillis, SystemClock::elapsedRealtime)

    private val prefs get() = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Saves the current clock as the baseline, unless one already exists for this boot. */
    fun recordIfMissing() {
        if (prefs.getInt(KEY_BOOT, NO_BOOT) != bootCount()) record()
    }

    fun record() {
        prefs
            .edit()
            .putInt(KEY_BOOT, bootCount())
            .putLong(KEY_BOOT_WALL_TIME, bootWallTime())
            .apply()
    }

    /** True if the clock moved forward since the baseline was saved this boot. */
    fun jumpedForward(): Boolean {
        if (prefs.getInt(KEY_BOOT, NO_BOOT) != bootCount()) return false
        return bootWallTime() - prefs.getLong(KEY_BOOT_WALL_TIME, bootWallTime()) > TOLERANCE_MILLIS
    }

    private fun bootWallTime(): Long = wallClockMillis() - elapsedSinceBootMillis()

    private fun bootCount(): Int = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)

    private companion object {
        const val PREFS = "focusguard_clock"
        const val KEY_BOOT = "boot_count"
        const val KEY_BOOT_WALL_TIME = "boot_wall_time"
        const val NO_BOOT = -1

        // Network time corrections move the clock by seconds; ignore those.
        const val TOLERANCE_MILLIS = 2 * 60_000L
    }
}
