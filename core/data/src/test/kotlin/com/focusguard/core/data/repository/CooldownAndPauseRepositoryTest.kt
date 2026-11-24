package com.focusguard.core.data.repository

import com.focusguard.core.data.DataTestEnvironment
import com.focusguard.core.domain.model.CooldownState
import com.focusguard.core.domain.model.WebsitePause
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Cooldown state and pause length in a real DataStore file; pause history in real Room. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CooldownAndPauseRepositoryTest {
    private val env = DataTestEnvironment()
    private val cooldown = CooldownRepositoryImpl(env.dataStore)
    private val pauses = PauseRepositoryImpl(env.db.pauseDao(), env.dataStore)

    @After
    fun tearDown() = env.close()

    @Test
    fun `cooldown starts off, and its on state and switch-off request are saved and cleared`() =
        runTest {
            assertEquals(CooldownState(), cooldown.getCooldown().first())

            cooldown.setCooldown(CooldownState(enabled = true, switchOffRequestedAtMillis = 1_000))
            assertEquals(CooldownState(true, 1_000), cooldown.getCooldown().first())

            cooldown.setCooldown(CooldownState(enabled = true))
            assertEquals(CooldownState(enabled = true), cooldown.getCooldown().first())
        }

    @Test
    fun `the pause length defaults to 15 minutes and is saved`() =
        runTest {
            assertEquals(15, pauses.getPauseLengthMinutes().first())

            pauses.setPauseLengthMinutes(45)

            assertEquals(45, pauses.getPauseLengthMinutes().first())
        }

    @Test
    fun `pauses are listed from a start time and pruned`() =
        runTest {
            pauses.addPause(WebsitePause("reddit.com", startedAtMillis = 1_000, endsAtMillis = 2_000))
            pauses.addPause(WebsitePause("reddit.com", startedAtMillis = 10_000, endsAtMillis = 20_000))
            pauses.addPause(WebsitePause("youtube.com", startedAtMillis = 12_000, endsAtMillis = 30_000))

            assertEquals(listOf(10_000L, 12_000L), pauses.getPausesSince(5_000).first().map { it.startedAtMillis })

            assertEquals(listOf(2_000L, 20_000L, 30_000L), pauses.getPausesSince(0).first().map { it.endsAtMillis })

            pauses.pruneBefore(11_000)
            assertEquals(listOf("youtube.com"), pauses.getPausesSince(0).first().map { it.domain })
        }
}
