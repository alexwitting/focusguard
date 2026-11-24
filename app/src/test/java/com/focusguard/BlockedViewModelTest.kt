package com.focusguard

import com.focusguard.core.domain.model.BlockReason
import com.focusguard.core.domain.repository.UsageRepository
import com.focusguard.core.testing.FakeUsageRepository
import com.focusguard.core.testing.MainDispatcherExtension
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDate

class BlockedViewModelTest {
    @JvmField
    @RegisterExtension
    val mainDispatcherExtension = MainDispatcherExtension()

    private val usageRepository = FakeUsageRepository()

    @BeforeEach
    fun setUp() {
        // android.util.Log throws in plain JVM tests.
        mockkStatic(android.util.Log::class)
        every { android.util.Log.e(any(), any(), any()) } returns 0
    }

    @AfterEach
    fun tearDown() {
        unmockkStatic(android.util.Log::class)
    }

    @Test
    fun `initialize always records a blocked attempt`() =
        runTest {
            val viewModel = BlockedViewModel(usageRepository)

            viewModel.initialize("com.app", BlockReason.ALWAYS_BLOCKED)

            assertEquals(1, usageRepository.getBlockedAttempts(LocalDate.now()).first())
        }

    @Test
    fun `initialize records a block only once, even when the screen recomposes or rotates`() =
        runTest {
            val viewModel = BlockedViewModel(usageRepository)

            repeat(3) { viewModel.initialize("com.app", BlockReason.ALWAYS_BLOCKED) }

            assertEquals(1, usageRepository.getBlockedAttempts(LocalDate.now()).first())
        }

    @Test
    fun `a new block for a different app is recorded separately`() =
        runTest {
            val viewModel = BlockedViewModel(usageRepository)

            viewModel.initialize("com.app", BlockReason.ALWAYS_BLOCKED)
            viewModel.initialize("com.other", BlockReason.TIME_LIMIT_REACHED)

            assertEquals(2, usageRepository.getBlockedAttempts(LocalDate.now()).first())
        }

    @Test
    fun `a failure to record is logged instead of crashing`() =
        runTest {
            val failing = mockk<UsageRepository> { coEvery { recordBlockedAttempt(any()) } throws IllegalStateException("boom") }
            val viewModel = BlockedViewModel(failing)

            viewModel.initialize("com.app", BlockReason.ALWAYS_BLOCKED)

            coVerify(exactly = 1) { failing.recordBlockedAttempt("com.app") }
        }
}
