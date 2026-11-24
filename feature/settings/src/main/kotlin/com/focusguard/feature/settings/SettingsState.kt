package com.focusguard.feature.settings

import com.focusguard.core.domain.model.CooldownState
import com.focusguard.core.domain.model.PausePolicy
import com.focusguard.core.domain.model.PermissionsHealth
import com.focusguard.core.domain.model.PinVerificationToken
import com.focusguard.core.domain.model.SystemHealth
import com.focusguard.core.domain.model.TimeWindow
import com.focusguard.core.ui.formatCountdown
import java.time.DayOfWeek

data class SettingsState(
    val systemHealth: SystemHealth = SystemHealth(false, false),
    val permissions: PermissionsHealth = PermissionsHealth(false, false, false, false, false),
    val isPinEnabled: Boolean = false,
    val webContentBlockingEnabled: Boolean = false,
    val isEnablingWebContentBlocking: Boolean = false,
    val bedtime: TimeWindow? = null,
    val isLoading: Boolean = true,
    // PIN dialog
    val pinStep: PinStep = PinStep.Hidden,
    val pendingPinAction: PinAction = PinAction.None,
    val pinInput: String = "",
    val pinError: String? = null,
    val pendingToken: PinVerificationToken? = null,
    // Bedtime dialog
    val showBedtimeDialog: Boolean = false,
    val bedtimeEdit: BedtimeEdit = BedtimeEdit(),
    // Cooldown and website pause
    val cooldown: CooldownState = CooldownState(),
    val showCooldownConfirm: Boolean = false,
    val pauseLengthMinutes: Int = PausePolicy.DEFAULT_LENGTH_MINUTES,
    /** The time the screen was last updated, for the switch-off countdown. */
    val nowMillis: Long = 0,
) {
    /** While cooldown is on, the block list and pause length can't be changed. */
    val isLocked: Boolean get() = cooldown.isLockedAt(nowMillis)

    val cooldownSubtitle: String
        get() {
            val offAt = cooldown.switchOffAtMillis
            return when {
                !cooldown.enabled -> Copy.Cooldown.OFF_SUBTITLE
                offAt != null -> Copy.Cooldown.turnsOffIn(formatCountdown(offAt - nowMillis))
                else -> Copy.ON
            }
        }
}

/** ConfirmNew: a new PIN is typed twice, so one typo can't lock you out of your own rules. */
enum class PinStep { Hidden, VerifyOld, EnterNew, ConfirmNew }

enum class PinAction { None, Change, Disable, SaveBedtime, ClearBedtime, TurnOffCooldown, SetPauseLength }

data class BedtimeEdit(
    val startHour: Int = 22,
    val startMinute: Int = 0,
    val endHour: Int = 7,
    val endMinute: Int = 0,
    val days: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
)

sealed interface SettingsIntent {
    /** Bedtime dialog edits, saving and clearing. */
    sealed interface Bedtime : SettingsIntent

    // PIN
    data object RequestSetPin : SettingsIntent

    data object RequestChangePin : SettingsIntent

    data object RequestDisablePin : SettingsIntent

    data class PinInputChanged(
        val value: String,
    ) : SettingsIntent

    data object SubmitPin : SettingsIntent

    data object DismissPinDialog : SettingsIntent

    // Bedtime
    data object ShowBedtimeDialog : Bedtime

    data object DismissBedtimeDialog : Bedtime

    data class BedtimeStartChanged(
        val hour: Int,
        val minute: Int,
    ) : Bedtime

    data class BedtimeEndChanged(
        val hour: Int,
        val minute: Int,
    ) : Bedtime

    data class BedtimeDayToggled(
        val day: DayOfWeek,
    ) : Bedtime

    data object SaveBedtime : Bedtime

    data object ClearBedtime : Bedtime

    // Website content blocking — enable-only, no corresponding "disable" intent.
    data object EnableWebContentBlocking : SettingsIntent

    /** Turning cooldown on and off. */
    sealed interface Cooldown : SettingsIntent

    /** Asks to turn cooldown on; a confirmation comes first. */
    data object RequestCooldownOn : Cooldown

    data object ConfirmCooldownOn : Cooldown

    data object DismissCooldownConfirm : Cooldown

    /** Starts the 24-hour wait to turn cooldown off (after the PIN, if set). */
    data object RequestCooldownOff : Cooldown

    data object CancelCooldownOff : Cooldown

    data class SetPauseLength(
        val minutes: Int,
    ) : SettingsIntent
}

sealed interface SettingsEffect {
    data class ShowSnackbar(
        val message: String,
    ) : SettingsEffect
}
