package com.focusguard.core.domain.model

/**
 * Cooldown mode. While [enabled], the block list and its settings are locked. Turning it off
 * waits [CooldownPolicy.SWITCH_OFF_WAIT_MILLIS] from [switchOffRequestedAtMillis].
 */
data class CooldownState(
    val enabled: Boolean = false,
    val switchOffRequestedAtMillis: Long? = null,
) {
    /** When a requested switch-off completes, or null if none is pending. */
    val switchOffAtMillis: Long?
        get() = switchOffRequestedAtMillis?.plus(CooldownPolicy.SWITCH_OFF_WAIT_MILLIS)

    val isSwitchingOff: Boolean get() = enabled && switchOffRequestedAtMillis != null

    /** Whether changes are locked at [nowMillis]. A switch-off that's due no longer locks. */
    fun isLockedAt(nowMillis: Long): Boolean {
        val offAt = switchOffAtMillis
        return enabled && (offAt == null || nowMillis < offAt)
    }
}

object CooldownPolicy {
    const val SWITCH_OFF_WAIT_MILLIS = 24 * 60 * 60 * 1000L
}

/** Thrown by a use case asked to change something cooldown locks. */
class CooldownLockedException : IllegalStateException("Cooldown is on. Turn it off to make changes.")
