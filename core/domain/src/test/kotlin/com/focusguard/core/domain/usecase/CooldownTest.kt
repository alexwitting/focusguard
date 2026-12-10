package com.focusguard.core.domain.usecase

import com.focusguard.core.domain.model.AppBlockRule
import com.focusguard.core.domain.model.BlockingStrategy
import com.focusguard.core.domain.model.ContentFilter
import com.focusguard.core.domain.model.CooldownLockedException
import com.focusguard.core.domain.model.CooldownState
import com.focusguard.core.domain.model.PinAttemptResult
import com.focusguard.core.domain.model.TimeWindow
import com.focusguard.core.domain.model.WebBlockRule
import com.focusguard.core.domain.usecase.block.DeleteAppBlockRuleUseCase
import com.focusguard.core.domain.usecase.block.DeleteWebBlockRuleUseCase
import com.focusguard.core.domain.usecase.block.SetContentFilterUseCase
import com.focusguard.core.domain.usecase.block.UpsertAppBlockRuleUseCase
import com.focusguard.core.domain.usecase.block.UpsertWebBlockRuleUseCase
import com.focusguard.core.domain.usecase.cooldown.CancelCooldownOffUseCase
import com.focusguard.core.domain.usecase.cooldown.CompleteCooldownOffUseCase
import com.focusguard.core.domain.usecase.cooldown.GetCooldownStateUseCase
import com.focusguard.core.domain.usecase.cooldown.RequestCooldownOffUseCase
import com.focusguard.core.domain.usecase.cooldown.RestartCooldownWaitUseCase
import com.focusguard.core.domain.usecase.cooldown.TurnOnCooldownUseCase
import com.focusguard.core.domain.usecase.pause.SetPauseLengthUseCase
import com.focusguard.core.domain.usecase.pin.VerifyPinUseCase
import com.focusguard.core.domain.usecase.settings.SetBedtimeUseCase
import com.focusguard.core.testing.FakeBlockRuleRepository
import com.focusguard.core.testing.FakeClockProvider
import com.focusguard.core.testing.FakeCooldownRepository
import com.focusguard.core.testing.FakePauseRepository
import com.focusguard.core.testing.FakePinRepository
import com.focusguard.core.testing.FakeSettingsRepository
import com.focusguard.core.testing.FakeWebBlockRuleRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.LocalDateTime

/** Cooldown locks the block list until its 24-hour switch-off completes. */
class CooldownTest {
    private val start = LocalDateTime.of(2026, 3, 10, 12, 0)
    private val clock = FakeClockProvider().apply { setNow(start) }
    private val cooldowns = FakeCooldownRepository()
    private val pins = FakePinRepository()
    private val appRules = FakeBlockRuleRepository()
    private val webRules = FakeWebBlockRuleRepository()
    private val settings = FakeSettingsRepository()
    private val pauses = FakePauseRepository()

    private val state = GetCooldownStateUseCase(cooldowns)
    private val turnOn = TurnOnCooldownUseCase(cooldowns)
    private val requestOff = RequestCooldownOffUseCase(cooldowns, pins, clock)
    private val cancelOff = CancelCooldownOffUseCase(cooldowns)
    private val completeOff = CompleteCooldownOffUseCase(cooldowns, clock)
    private val restartWait = RestartCooldownWaitUseCase(cooldowns, clock)

    private val rule = AppBlockRule(packageName = "com.app", label = "App", strategy = BlockingStrategy.TimeLimit(30))

    /** Every change cooldown locks, each made without a PIN. */
    private val lockedChanges: List<Pair<String, suspend () -> Unit>> =
        listOf(
            "add or edit an app rule" to { UpsertAppBlockRuleUseCase(appRules, pins, cooldowns, clock)(rule, null) },
            "remove an app rule" to { DeleteAppBlockRuleUseCase(appRules, pins, cooldowns, clock)("com.app", null) },
            "add a website" to { UpsertWebBlockRuleUseCase(webRules, pins, cooldowns, clock)(WebBlockRule(domain = "example.com"), null) },
            "remove a website" to { DeleteWebBlockRuleUseCase(webRules, pins, cooldowns, clock)("example.com", null) },
            "switch a content filter" to { SetContentFilterUseCase(webRules, pins, cooldowns, clock)(ContentFilter.REELS, true, null) },
            "change the pause length" to { SetPauseLengthUseCase(pauses, pins, cooldowns, clock)(30, null) },
        )

    private fun at(hoursLater: Long) = clock.setNow(start.plusHours(hoursLater))

    @Test
    fun `with cooldown on, every block-list change and locked setting is refused`() =
        runTest {
            turnOn()

            for ((name, change) in lockedChanges) {
                assertThrows<CooldownLockedException>(name) { change() }
            }
            assertTrue(appRules.getAppBlockRules().first().isEmpty())
            assertTrue(webRules.getWebBlockRules().first().isEmpty())
            assertTrue(webRules.getContentFilters().first().isEmpty())
            assertEquals(15, pauses.getPauseLengthMinutes().first())
        }

    @Test
    fun `bedtime can still be changed with cooldown on`() =
        runTest {
            turnOn()

            SetBedtimeUseCase(settings, pins, clock)(TimeWindow(22, 0, 7, 0), null)

            assertEquals(TimeWindow(22, 0, 7, 0), settings.getBedtime().first())
        }

    @Test
    fun `turning off waits 24 hours, everything stays locked until then, then it switches off`() =
        runTest {
            turnOn()
            requestOff(null)
            assertTrue(state().first().isSwitchingOff)

            at(hoursLater = 23)
            assertFalse(completeOff())
            assertThrows<CooldownLockedException> { lockedChanges.first().second() }

            at(hoursLater = 24)
            assertTrue(completeOff())
            assertEquals(CooldownState(), state().first())
            lockedChanges.forEach { (_, change) -> change() }
            assertEquals(setOf(ContentFilter.REELS), webRules.getContentFilters().first())
            assertEquals(30, pauses.getPauseLengthMinutes().first())
        }

    @Test
    fun `once the wait is over, changes are allowed even before the switch-off is recorded`() =
        runTest {
            turnOn()
            requestOff(null)
            at(hoursLater = 25)

            UpsertAppBlockRuleUseCase(appRules, pins, cooldowns, clock)(rule, null)

            assertEquals(listOf(rule), appRules.getAppBlockRules().first())
        }

    @Test
    fun `cancelling the switch-off keeps cooldown on`() =
        runTest {
            turnOn()
            requestOff(null)
            at(hoursLater = 12)

            cancelOff()
            at(hoursLater = 30)

            assertFalse(completeOff())
            assertTrue(state().first().enabled)
            assertNull(state().first().switchOffRequestedAtMillis)
        }

    @Test
    fun `a clock jump restarts the 24 hours from the new time`() =
        runTest {
            turnOn()
            requestOff(null)

            at(hoursLater = 20)
            restartWait()
            at(hoursLater = 30)
            assertFalse(completeOff(), "only 10 hours since the restart")

            at(hoursLater = 44)
            assertTrue(completeOff())
        }

    @Test
    fun `restarting the wait does nothing when no switch-off is pending`() =
        runTest {
            turnOn()

            restartWait()

            assertEquals(CooldownState(enabled = true), state().first())
        }

    @Test
    fun `turning off needs the PIN when one is set`() =
        runTest {
            pins.setPin("123456")
            turnOn()

            assertThrows<IllegalArgumentException> { requestOff(null) }
            assertFalse(state().first().isSwitchingOff)

            requestOff((VerifyPinUseCase(pins, clock)("123456") as PinAttemptResult.Success).token)
            assertTrue(state().first().isSwitchingOff)
        }

    @Test
    fun `turning off can't be requested twice or while cooldown is off`() =
        runTest {
            assertThrows<IllegalStateException> { requestOff(null) }

            turnOn()
            requestOff(null)
            val requestedAt = state().first().switchOffRequestedAtMillis
            at(hoursLater = 5)
            assertThrows<IllegalStateException> { requestOff(null) }
            assertEquals(requestedAt, state().first().switchOffRequestedAtMillis)
        }

    @Test
    fun `turning on again while on doesn't cancel a pending switch-off`() =
        runTest {
            turnOn()
            requestOff(null)

            turnOn()

            assertTrue(state().first().isSwitchingOff)
        }

    @Test
    fun `with cooldown off nothing is due`() =
        runTest {
            assertFalse(completeOff())
            cancelOff()
            assertEquals(CooldownState(), state().first())
        }
}
