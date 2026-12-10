package com.focusguard.feature.settings

import com.focusguard.core.domain.usecase.cooldown.CancelCooldownOffUseCase
import com.focusguard.core.domain.usecase.cooldown.GetCooldownStateUseCase
import com.focusguard.core.domain.usecase.cooldown.RequestCooldownOffUseCase
import com.focusguard.core.domain.usecase.cooldown.TurnOnCooldownUseCase
import com.focusguard.core.domain.usecase.pause.GetPauseLengthUseCase
import com.focusguard.core.domain.usecase.pause.SetPauseLengthUseCase
import com.focusguard.core.domain.usecase.pin.DisablePinUseCase
import com.focusguard.core.domain.usecase.pin.GetPinEnabledUseCase
import com.focusguard.core.domain.usecase.pin.SetPinUseCase
import com.focusguard.core.domain.usecase.pin.VerifyPinUseCase
import com.focusguard.core.domain.usecase.settings.EnableWebContentBlockingUseCase
import com.focusguard.core.domain.usecase.settings.GetBedtimeUseCase
import com.focusguard.core.domain.usecase.settings.GetSystemHealthUseCase
import com.focusguard.core.domain.usecase.settings.GetWebContentBlockingEnabledUseCase
import com.focusguard.core.domain.usecase.settings.SetBedtimeUseCase
import com.focusguard.core.testing.FakeClockProvider
import com.focusguard.core.testing.FakeCooldownRepository
import com.focusguard.core.testing.FakePauseRepository
import com.focusguard.core.testing.FakePinRepository
import com.focusguard.core.testing.FakeSettingsRepository
import com.focusguard.core.testing.FakeSystemHealthRepository
import com.focusguard.core.testing.MainDispatcherExtension
import io.mockk.every
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDateTime

/**
 * Shared setup for the Settings ViewModel tests: the real ViewModel and use cases over the
 * `:core:testing` fakes, with overrides to force a use case to fail.
 */
abstract class SettingsViewModelTestBase {
    @JvmField
    @RegisterExtension
    val mainDispatcherExtension = MainDispatcherExtension()

    protected val systemHealthRepository = FakeSystemHealthRepository()
    protected val settingsRepository = FakeSettingsRepository()
    protected val pinRepository = FakePinRepository()
    protected val cooldownRepository = FakeCooldownRepository()
    protected val pauseRepository = FakePauseRepository()
    protected val clock = FakeClockProvider().apply { setNow(LocalDateTime.of(2026, 3, 10, 12, 0)) }

    @BeforeEach
    fun stubLog() {
        // android.util.Log throws in plain JVM tests.
        mockkStatic(android.util.Log::class)
        every { android.util.Log.e(any(), any(), any()) } returns 0
    }

    @AfterEach
    fun unstubLog() {
        unmockkStatic(android.util.Log::class)
    }

    @Suppress("LongParameterList") // every parameter is an optional override
    protected fun createViewModel(
        setBedtimeOverride: SetBedtimeUseCase? = null,
        disablePinOverride: DisablePinUseCase? = null,
        setPinOverride: SetPinUseCase? = null,
        enableWebContentBlockingOverride: EnableWebContentBlockingUseCase? = null,
        getBedtimeOverride: GetBedtimeUseCase? = null,
        turnOnCooldownOverride: TurnOnCooldownUseCase? = null,
        requestCooldownOffOverride: RequestCooldownOffUseCase? = null,
        cancelCooldownOffOverride: CancelCooldownOffUseCase? = null,
        setPauseLengthOverride: SetPauseLengthUseCase? = null,
    ): SettingsViewModel =
        SettingsViewModel(
            getSystemHealth = GetSystemHealthUseCase(systemHealthRepository),
            getBedtime = getBedtimeOverride ?: GetBedtimeUseCase(settingsRepository),
            setBedtime = setBedtimeOverride ?: SetBedtimeUseCase(settingsRepository, pinRepository, clock),
            verifyPin = VerifyPinUseCase(pinRepository, clock),
            setPin = setPinOverride ?: SetPinUseCase(pinRepository),
            disablePin = disablePinOverride ?: DisablePinUseCase(pinRepository, clock),
            getPinEnabled = GetPinEnabledUseCase(pinRepository),
            getWebContentBlockingEnabled = GetWebContentBlockingEnabledUseCase(settingsRepository),
            enableWebContentBlocking = enableWebContentBlockingOverride ?: EnableWebContentBlockingUseCase(settingsRepository),
            getCooldownState = GetCooldownStateUseCase(cooldownRepository),
            turnOnCooldown = turnOnCooldownOverride ?: TurnOnCooldownUseCase(cooldownRepository),
            requestCooldownOff = requestCooldownOffOverride ?: RequestCooldownOffUseCase(cooldownRepository, pinRepository, clock),
            cancelCooldownOff = cancelCooldownOffOverride ?: CancelCooldownOffUseCase(cooldownRepository),
            getPauseLength = GetPauseLengthUseCase(pauseRepository),
            setPauseLength = setPauseLengthOverride ?: SetPauseLengthUseCase(pauseRepository, pinRepository, cooldownRepository, clock),
            clockProvider = clock,
        )
}
