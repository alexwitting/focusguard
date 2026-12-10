package com.focusguard.core.domain.usecase

import com.focusguard.core.domain.model.CooldownLockedException
import com.focusguard.core.domain.model.PauseStatus
import com.focusguard.core.domain.model.PinAttemptResult
import com.focusguard.core.domain.usecase.cooldown.TurnOnCooldownUseCase
import com.focusguard.core.domain.usecase.pause.GetPauseLengthUseCase
import com.focusguard.core.domain.usecase.pause.GetWebsitePausesUseCase
import com.focusguard.core.domain.usecase.pause.SetPauseLengthUseCase
import com.focusguard.core.domain.usecase.pause.StartWebsitePauseUseCase
import com.focusguard.core.domain.usecase.pause.pauseStatusOf
import com.focusguard.core.domain.usecase.pin.VerifyPinUseCase
import com.focusguard.core.testing.FakeClockProvider
import com.focusguard.core.testing.FakeCooldownRepository
import com.focusguard.core.testing.FakePauseRepository
import com.focusguard.core.testing.FakePinRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.time.LocalDateTime
import java.time.ZoneId

/** Pausing a website: the set length, two pauses a day, and a 4-hour gap between them. */
class WebsitePauseTest {
    private val morning = LocalDateTime.of(2026, 3, 10, 9, 0)
    private val clock = FakeClockProvider().apply { setNow(morning) }
    private val pauses = FakePauseRepository()
    private val pins = FakePinRepository()
    private val cooldowns = FakeCooldownRepository()

    private val start = StartWebsitePauseUseCase(pauses, clock)
    private val recent = GetWebsitePausesUseCase(pauses, clock)
    private val setLength = SetPauseLengthUseCase(pauses, pins, cooldowns, clock)

    private fun millis(at: LocalDateTime) = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private suspend fun status(domain: String = "reddit.com") = pauseStatusOf(domain, recent().first(), clock)

    @Test
    fun `a pause lasts the set length, 15 minutes by default, then the site is blocked again`() =
        runTest {
            assertEquals(PauseStatus.Available, status())

            val pause = start("reddit.com")

            assertEquals(millis(morning.plusMinutes(15)), pause.endsAtMillis)
            assertEquals(PauseStatus.Active(pause.endsAtMillis), status())
            clock.setNow(morning.plusMinutes(15))
            assertEquals(PauseStatus.Waiting(millis(morning.plusMinutes(15).plusHours(4))), status())
        }

    @Test
    fun `after a pause the site waits 4 hours, and only two pauses fit in a day`() =
        runTest {
            start("reddit.com")
            clock.setNow(morning.plusMinutes(15).plusHours(4))
            assertEquals(PauseStatus.Available, status())

            start("reddit.com")
            clock.setNow(morning.plusHours(10))
            assertEquals(PauseStatus.NoneLeftToday, status())
            assertThrows<IllegalStateException> { start("reddit.com") }

            clock.setNow(morning.plusDays(1))
            assertEquals(PauseStatus.Available, status())
        }

    @Test
    fun `each website has its own pauses`() =
        runTest {
            start("reddit.com")

            assertEquals(PauseStatus.Available, status("youtube.com"))
            start("youtube.com")
            assertEquals(2, recent().first().size)
        }

    @Test
    fun `a site that's paused, waiting or out of pauses can't be paused`() =
        runTest {
            start("reddit.com")
            assertThrows<IllegalStateException> { start("reddit.com") }

            clock.setNow(morning.plusHours(1))
            assertThrows<IllegalStateException> { start("reddit.com") }
        }

    @Test
    fun `pausing works with cooldown on, but the length can't be changed then`() =
        runTest {
            TurnOnCooldownUseCase(cooldowns)()

            start("reddit.com")

            assertThrows<CooldownLockedException> { setLength(30, null) }
            assertEquals(15, GetPauseLengthUseCase(pauses)().first())
        }

    @Test
    fun `a new length applies to the next pause, not one already running`() =
        runTest {
            val running = start("reddit.com")

            setLength(60, null)
            val next = start("youtube.com")

            assertEquals(millis(morning.plusMinutes(15)), recent().first().first { it.domain == "reddit.com" }.endsAtMillis)
            assertEquals(running.endsAtMillis, recent().first().first { it.domain == "reddit.com" }.endsAtMillis)
            assertEquals(millis(morning.plusMinutes(60)), next.endsAtMillis)
        }

    @Test
    fun `changing the length needs the PIN when one is set`() =
        runTest {
            pins.setPin("123456")

            assertThrows<IllegalArgumentException> { setLength(30, null) }
            setLength(30, (VerifyPinUseCase(pins, clock)("123456") as PinAttemptResult.Success).token)

            assertEquals(30, GetPauseLengthUseCase(pauses)().first())
        }

    @ParameterizedTest
    @ValueSource(ints = [0, 4, 20, 61])
    fun `only the preset lengths can be chosen`(minutes: Int) =
        runTest {
            assertThrows<IllegalArgumentException> { setLength(minutes, null) }
        }
}
