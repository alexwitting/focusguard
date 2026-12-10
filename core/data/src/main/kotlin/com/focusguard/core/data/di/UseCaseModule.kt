package com.focusguard.core.data.di

import com.focusguard.core.domain.repository.CooldownRepository
import com.focusguard.core.domain.repository.PauseRepository
import com.focusguard.core.domain.repository.SettingsRepository
import com.focusguard.core.domain.repository.SystemHealthRepository
import com.focusguard.core.domain.time.ClockProvider
import com.focusguard.core.domain.usecase.cooldown.CompleteCooldownOffUseCase
import com.focusguard.core.domain.usecase.cooldown.GetCooldownStateUseCase
import com.focusguard.core.domain.usecase.cooldown.RestartCooldownWaitUseCase
import com.focusguard.core.domain.usecase.pause.GetPauseLengthUseCase
import com.focusguard.core.domain.usecase.pause.GetWebsitePausesUseCase
import com.focusguard.core.domain.usecase.pause.StartWebsitePauseUseCase
import com.focusguard.core.domain.usecase.settings.EnableWebContentBlockingUseCase
import com.focusguard.core.domain.usecase.settings.GetSystemHealthUseCase
import com.focusguard.core.domain.usecase.settings.GetWebContentBlockingEnabledUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Use cases needed by more than one feature module. */
@Module
@InstallIn(SingletonComponent::class)
object UseCaseModule {
    @Provides
    fun provideGetSystemHealth(repo: SystemHealthRepository): GetSystemHealthUseCase = GetSystemHealthUseCase(repo)

    // Used by Settings (browser-scan row) and Block ("sites aren't blocked" prompt).
    @Provides
    fun provideGetWebContentBlockingEnabled(repo: SettingsRepository): GetWebContentBlockingEnabledUseCase = GetWebContentBlockingEnabledUseCase(repo)

    @Provides
    fun provideEnableWebContentBlocking(repo: SettingsRepository): EnableWebContentBlockingUseCase = EnableWebContentBlockingUseCase(repo)

    // Cooldown and pause: used by Block, Settings and the system services.
    @Provides
    fun provideGetCooldownState(repo: CooldownRepository): GetCooldownStateUseCase = GetCooldownStateUseCase(repo)

    @Provides
    fun provideCompleteCooldownOff(
        repo: CooldownRepository,
        clock: ClockProvider,
    ): CompleteCooldownOffUseCase = CompleteCooldownOffUseCase(repo, clock)

    @Provides
    fun provideRestartCooldownWait(
        repo: CooldownRepository,
        clock: ClockProvider,
    ): RestartCooldownWaitUseCase = RestartCooldownWaitUseCase(repo, clock)

    @Provides
    fun provideGetWebsitePauses(
        repo: PauseRepository,
        clock: ClockProvider,
    ): GetWebsitePausesUseCase = GetWebsitePausesUseCase(repo, clock)

    @Provides
    fun provideStartWebsitePause(
        repo: PauseRepository,
        clock: ClockProvider,
    ): StartWebsitePauseUseCase = StartWebsitePauseUseCase(repo, clock)

    @Provides
    fun provideGetPauseLength(repo: PauseRepository): GetPauseLengthUseCase = GetPauseLengthUseCase(repo)
}
