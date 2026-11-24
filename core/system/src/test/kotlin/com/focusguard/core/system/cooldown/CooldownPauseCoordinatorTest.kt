package com.focusguard.core.system.cooldown

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import com.focusguard.core.domain.model.CooldownPolicy
import com.focusguard.core.domain.model.CooldownState
import com.focusguard.core.domain.model.WebsitePause
import com.focusguard.core.domain.usecase.cooldown.CompleteCooldownOffUseCase
import com.focusguard.core.domain.usecase.cooldown.GetCooldownStateUseCase
import com.focusguard.core.domain.usecase.cooldown.RestartCooldownWaitUseCase
import com.focusguard.core.domain.usecase.pause.GetWebsitePausesUseCase
import com.focusguard.core.testing.FakeClockProvider
import com.focusguard.core.testing.FakeCooldownRepository
import com.focusguard.core.testing.FakePauseRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.robolectric.Shadows.shadowOf
import tech.apter.junit.jupiter.robolectric.RobolectricExtension
import java.time.LocalDateTime
import java.time.ZoneId

/** The coordinator against real alarm and notification managers (Robolectric) and fakes. */
@ExtendWith(RobolectricExtension::class)
class CooldownPauseCoordinatorTest {
    private val noon = LocalDateTime.of(2026, 3, 10, 12, 0)
    private val clock = FakeClockProvider().apply { setNow(noon) }
    private val cooldowns = FakeCooldownRepository()
    private val pauses = FakePauseRepository()
    private lateinit var context: Context
    private var wallClock = 1_000_000_000L
    private val elapsed = 5_000L
    private lateinit var coordinator: CooldownPauseCoordinator

    private fun millis(at: LocalDateTime) = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    @BeforeEach
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        coordinator =
            CooldownPauseCoordinator(
                getCooldown = GetCooldownStateUseCase(cooldowns),
                completeCooldownOff = CompleteCooldownOffUseCase(cooldowns, clock),
                restartCooldownWait = RestartCooldownWaitUseCase(cooldowns, clock),
                getPauses = GetWebsitePausesUseCase(pauses, clock),
                clock = clock,
                alarms = CooldownPauseAlarms(context),
                notifier = CooldownPauseNotifier(context),
                clockJumps = ClockJumpDetector(context, { wallClock }, { elapsed }),
            )
    }

    private val nm get() = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private fun titles(): List<String> =
        nm.activeNotifications
            .map {
                it.notification.extras
                    .getString("android.title")
                    .orEmpty()
            }.sorted()

    private fun alarmTimes(): List<Long> = shadowOf(context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).scheduledAlarms.map { it.triggerAtTime }.sorted()

    @Test
    fun `a pending switch-off arms its alarm and shows a countdown notification`() =
        runTest {
            val requestedAt = millis(noon.minusHours(2))
            cooldowns.setCooldown(CooldownState(enabled = true, switchOffRequestedAtMillis = requestedAt))

            coordinator.refresh()

            assertEquals(listOf(requestedAt + CooldownPolicy.SWITCH_OFF_WAIT_MILLIS), alarmTimes())
            assertEquals(listOf("Cooldown is turning off"), titles())
            assertTrue(nm.activeNotifications.single().isOngoing)
        }

    @Test
    fun `when the wait is over, cooldown switches off and a notification says so`() =
        runTest {
            cooldowns.setCooldown(CooldownState(enabled = true, switchOffRequestedAtMillis = millis(noon.minusHours(24))))

            coordinator.refresh()

            assertEquals(CooldownState(), cooldowns.getCooldown().first())
            assertEquals(listOf("Cooldown is off"), titles())
            assertTrue(alarmTimes().isEmpty())
        }

    @Test
    fun `cancelling the switch-off removes its alarm and countdown`() =
        runTest {
            cooldowns.setCooldown(CooldownState(enabled = true, switchOffRequestedAtMillis = millis(noon)))
            coordinator.refresh()

            cooldowns.setCooldown(CooldownState(enabled = true))
            coordinator.refresh()

            assertTrue(titles().isEmpty())
            assertTrue(alarmTimes().isEmpty())
        }

    @Test
    fun `each running pause has a countdown with no actions, and the next end arms the alarm`() =
        runTest {
            pauses.addPause(WebsitePause("reddit.com", millis(noon), millis(noon.plusMinutes(15))))
            pauses.addPause(WebsitePause("youtube.com", millis(noon), millis(noon.plusMinutes(5))))

            coordinator.refresh()

            assertEquals(listOf("reddit.com is paused", "youtube.com is paused"), titles())
            assertTrue(nm.activeNotifications.all { it.notification.actions == null })
            assertEquals(listOf(millis(noon.plusMinutes(5))), alarmTimes())

            clock.setNow(noon.plusMinutes(5))
            coordinator.refresh(recheckBrowser = true)
            assertEquals(listOf("reddit.com is paused"), titles())
            assertEquals(listOf(millis(noon.plusMinutes(15))), alarmTimes())

            clock.setNow(noon.plusMinutes(15))
            coordinator.refresh()
            assertTrue(titles().isEmpty())
            assertTrue(alarmTimes().isEmpty())
        }

    @Test
    fun `a forward clock jump restarts the switch-off wait, a small correction doesn't`() =
        runTest {
            val requestedAt = millis(noon.minusHours(5))
            cooldowns.setCooldown(CooldownState(enabled = true, switchOffRequestedAtMillis = requestedAt))
            coordinator.onRestart()

            wallClock += 60_000
            coordinator.onClockChanged()
            assertEquals(requestedAt, cooldowns.getCooldown().first().switchOffRequestedAtMillis)

            wallClock += 3 * 60 * 60_000L
            coordinator.onClockChanged()
            assertEquals(millis(noon), cooldowns.getCooldown().first().switchOffRequestedAtMillis)
        }

    @Test
    fun `after a restart a clock change can't be detected, so the wait is kept`() =
        runTest {
            val requestedAt = millis(noon.minusHours(5))
            cooldowns.setCooldown(CooldownState(enabled = true, switchOffRequestedAtMillis = requestedAt))
            coordinator.onRestart()

            Settings.Global.putInt(context.contentResolver, Settings.Global.BOOT_COUNT, 7)
            wallClock += 3 * 60 * 60_000L
            coordinator.onClockChanged()

            assertEquals(requestedAt, cooldowns.getCooldown().first().switchOffRequestedAtMillis)
        }

    @Test
    fun `once started, it follows changes to cooldown and pauses`() =
        runTest {
            coordinator.start()

            cooldowns.setCooldown(CooldownState(enabled = true, switchOffRequestedAtMillis = millis(noon)))

            val deadline = System.currentTimeMillis() + 2_000
            while (titles().isEmpty() && System.currentTimeMillis() < deadline) Thread.sleep(20)
            assertEquals(listOf("Cooldown is turning off"), titles())
            assertFalse(alarmTimes().isEmpty())
        }

    @Test
    fun `the receiver's broadcasts each reach the right handling`() =
        runTest {
            // Alarm: a due switch-off completes.
            cooldowns.setCooldown(CooldownState(enabled = true, switchOffRequestedAtMillis = millis(noon.minusHours(24))))
            coordinator.handle(CooldownPauseReceiver.ACTION_ALARM)
            assertFalse(cooldowns.getCooldown().first().enabled)

            // Restart records the clock; a later forward jump is then caught.
            val requestedAt = millis(noon.minusHours(1))
            cooldowns.setCooldown(CooldownState(enabled = true, switchOffRequestedAtMillis = requestedAt))
            coordinator.handle(Intent.ACTION_BOOT_COMPLETED)
            coordinator.handle(Intent.ACTION_MY_PACKAGE_REPLACED)
            wallClock += 3 * 60 * 60_000L
            coordinator.handle(Intent.ACTION_TIME_CHANGED)
            assertEquals(clock.epochMillis(), cooldowns.getCooldown().first().switchOffRequestedAtMillis)

            // Anything else is ignored.
            coordinator.handle("something.else")
            assertTrue(cooldowns.getCooldown().first().isSwitchingOff)
        }
}
