package com.focusguard.feature.settings

import app.cash.turbine.test
import com.focusguard.core.domain.model.CooldownState
import com.focusguard.core.domain.model.TimeWindow
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Turning cooldown on and off, and the pause length, from the Settings screen. */
class SettingsCooldownViewModelTest : SettingsViewModelTestBase() {
    @Test
    fun `turning cooldown on asks for confirmation first, and can be backed out of`() =
        runTest {
            val viewModel = createViewModel()
            assertEquals("24hr delay for changes to apply", viewModel.state.value.cooldownSubtitle)

            viewModel.onIntent(SettingsIntent.RequestCooldownOn)
            assertTrue(viewModel.state.value.showCooldownConfirm)
            viewModel.onIntent(SettingsIntent.DismissCooldownConfirm)
            assertFalse(viewModel.state.value.showCooldownConfirm)
            assertFalse(viewModel.state.value.cooldown.enabled)

            viewModel.onIntent(SettingsIntent.RequestCooldownOn)
            viewModel.onIntent(SettingsIntent.ConfirmCooldownOn)
            assertFalse(viewModel.state.value.showCooldownConfirm)
            assertTrue(viewModel.state.value.isLocked)
            assertEquals("On", viewModel.state.value.cooldownSubtitle)
        }

    @Test
    fun `turning cooldown off starts a 24-hour countdown that can be cancelled`() =
        runTest {
            cooldownRepository.setCooldown(CooldownState(enabled = true))
            val viewModel = createViewModel()

            viewModel.onIntent(SettingsIntent.RequestCooldownOff)
            assertTrue(viewModel.state.value.cooldown.isSwitchingOff)
            assertEquals("Turns off in 24 h", viewModel.state.value.cooldownSubtitle)
            assertTrue(viewModel.state.value.isLocked)

            viewModel.onIntent(SettingsIntent.CancelCooldownOff)
            assertFalse(viewModel.state.value.cooldown.isSwitchingOff)
            assertTrue(viewModel.state.value.cooldown.enabled)
        }

    @Test
    fun `with a PIN set, turning cooldown off needs it`() =
        runTest {
            pinRepository.setPin("123456")
            cooldownRepository.setCooldown(CooldownState(enabled = true))
            val viewModel = createViewModel()

            viewModel.onIntent(SettingsIntent.RequestCooldownOff)
            assertEquals(PinStep.VerifyOld, viewModel.state.value.pinStep)
            assertEquals(PinAction.TurnOffCooldown, viewModel.state.value.pendingPinAction)
            assertFalse(viewModel.state.value.cooldown.isSwitchingOff)

            viewModel.onIntent(SettingsIntent.PinInputChanged("123456"))
            viewModel.onIntent(SettingsIntent.SubmitPin)

            assertEquals(PinStep.Hidden, viewModel.state.value.pinStep)
            assertTrue(viewModel.state.value.cooldown.isSwitchingOff)
        }

    @Test
    fun `the pause length can be changed, with the PIN when one is set`() =
        runTest {
            val viewModel = createViewModel()
            assertEquals(15, viewModel.state.value.pauseLengthMinutes)

            viewModel.onIntent(SettingsIntent.SetPauseLength(30))
            assertEquals(30, viewModel.state.value.pauseLengthMinutes)

            pinRepository.setPin("123456")
            viewModel.onIntent(SettingsIntent.SetPauseLength(45))
            assertEquals(PinAction.SetPauseLength, viewModel.state.value.pendingPinAction)
            assertEquals(30, viewModel.state.value.pauseLengthMinutes)
            viewModel.onIntent(SettingsIntent.PinInputChanged("123456"))
            viewModel.onIntent(SettingsIntent.SubmitPin)
            assertEquals(45, viewModel.state.value.pauseLengthMinutes)
        }

    @Test
    fun `with cooldown on, the pause length is locked and the screen says so`() =
        runTest {
            cooldownRepository.setCooldown(CooldownState(enabled = true))
            val viewModel = createViewModel()
            val locked = SettingsEffect.ShowSnackbar("Cooldown is on")

            viewModel.effects.test {
                viewModel.onIntent(SettingsIntent.SetPauseLength(60))
                assertEquals(locked, awaitItem())
            }
            assertEquals(15, viewModel.state.value.pauseLengthMinutes)
            assertEquals(PinStep.Hidden, viewModel.state.value.pinStep)
        }

    @Test
    fun `bedtime can still be changed with cooldown on`() =
        runTest {
            cooldownRepository.setCooldown(CooldownState(enabled = true))
            val viewModel = createViewModel()
            viewModel.onIntent(SettingsIntent.ShowBedtimeDialog)

            viewModel.onIntent(SettingsIntent.SaveBedtime)

            assertEquals(TimeWindow(22, 0, 7, 0), settingsRepository.getBedtime().first())
        }

    @Test
    fun `cooldown actions that fail say so`() =
        runTest {
            val failure = IllegalStateException("disk")
            val viewModel =
                createViewModel(
                    turnOnCooldownOverride = mockk { coEvery { this@mockk() } throws failure },
                    requestCooldownOffOverride = mockk { coEvery { this@mockk(any()) } throws failure },
                    cancelCooldownOffOverride = mockk { coEvery { this@mockk() } throws failure },
                    setPauseLengthOverride = mockk { coEvery { this@mockk(any(), any()) } throws failure },
                )

            viewModel.effects.test {
                viewModel.onIntent(SettingsIntent.ConfirmCooldownOn)
                assertEquals(SettingsEffect.ShowSnackbar("Couldn't turn on cooldown"), awaitItem())
                viewModel.onIntent(SettingsIntent.RequestCooldownOff)
                assertEquals(SettingsEffect.ShowSnackbar("Couldn't start turning cooldown off"), awaitItem())
                viewModel.onIntent(SettingsIntent.CancelCooldownOff)
                assertEquals(SettingsEffect.ShowSnackbar("Couldn't cancel switch-off"), awaitItem())
                viewModel.onIntent(SettingsIntent.SetPauseLength(30))
                assertEquals(SettingsEffect.ShowSnackbar("Couldn't change the pause length"), awaitItem())
            }
        }

    @Test
    fun `a PIN-gated cooldown or pause-length change that fails says so`() =
        runTest {
            pinRepository.setPin("123456")
            val failure = IllegalStateException("disk")
            val viewModel =
                createViewModel(
                    requestCooldownOffOverride = mockk { coEvery { this@mockk(any()) } throws failure },
                    setPauseLengthOverride = mockk { coEvery { this@mockk(any(), any()) } throws failure },
                )

            viewModel.effects.test {
                viewModel.onIntent(SettingsIntent.RequestCooldownOff)
                viewModel.onIntent(SettingsIntent.PinInputChanged("123456"))
                viewModel.onIntent(SettingsIntent.SubmitPin)
                assertEquals(SettingsEffect.ShowSnackbar("Couldn't start turning cooldown off"), awaitItem())

                viewModel.onIntent(SettingsIntent.DismissPinDialog)
                viewModel.onIntent(SettingsIntent.SetPauseLength(30))
                viewModel.onIntent(SettingsIntent.PinInputChanged("123456"))
                viewModel.onIntent(SettingsIntent.SubmitPin)
                assertEquals(SettingsEffect.ShowSnackbar("Couldn't change the pause length"), awaitItem())
            }
        }
}
