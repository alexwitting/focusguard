package com.focusguard.core.data.repository

import com.focusguard.core.data.DataTestEnvironment
import com.focusguard.core.domain.model.TimeWindow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.DayOfWeek

/** Settings in a real DataStore file. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SettingsRepositoryImplTest {
    private val env = DataTestEnvironment()
    private val repository = SettingsRepositoryImpl(env.dataStore)

    @After
    fun tearDown() = env.close()

    @Test
    fun `a fresh install has every setting off and no bedtime`() =
        runTest {
            assertFalse(repository.isOnboardingComplete().first())
            assertFalse(repository.isWebContentBlockingEnabled().first())
            assertNull(repository.getBedtime().first())
        }

    @Test
    fun `settings are saved and read back`() =
        runTest {
            repository.setOnboardingComplete()
            repository.enableWebContentBlocking()
            assertTrue(repository.isOnboardingComplete().first())
            assertTrue(repository.isWebContentBlockingEnabled().first())
        }

    @Test
    fun `bedtime round-trips with its days, and clearing it removes it`() =
        runTest {
            val bedtime = TimeWindow(22, 30, 6, 45, setOf(DayOfWeek.SUNDAY, DayOfWeek.MONDAY))

            repository.setBedtime(bedtime)
            assertEquals(bedtime, repository.getBedtime().first())

            repository.setBedtime(null)
            assertNull(repository.getBedtime().first())
        }
}
