package com.focusguard.feature.settings.di

import com.focusguard.core.domain.repository.CooldownRepository
import com.focusguard.core.domain.repository.PauseRepository
import com.focusguard.core.domain.repository.PinRepository
import com.focusguard.core.domain.time.ClockProvider
import com.focusguard.core.domain.usecase.cooldown.CancelCooldownOffUseCase
import com.focusguard.core.domain.usecase.cooldown.RequestCooldownOffUseCase
import com.focusguard.core.domain.usecase.cooldown.TurnOnCooldownUseCase
import com.focusguard.core.domain.usecase.pause.SetPauseLengthUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Settings' cooldown and pause-length use cases. */
@Module
@InstallIn(SingletonComponent::class)
object CooldownUseCaseModule {
    @Provides
    fun provideTurnOnCooldown(repo: CooldownRepository): TurnOnCooldownUseCase = TurnOnCooldownUseCase(repo)

    @Provides
    fun provideRequestCooldownOff(
        repo: CooldownRepository,
        pin: PinRepository,
        clock: ClockProvider,
    ): RequestCooldownOffUseCase = RequestCooldownOffUseCase(repo, pin, clock)

    @Provides
    fun provideCancelCooldownOff(repo: CooldownRepository): CancelCooldownOffUseCase = CancelCooldownOffUseCase(repo)

    @Provides
    fun provideSetPauseLength(
        repo: PauseRepository,
        pin: PinRepository,
        cooldown: CooldownRepository,
        clock: ClockProvider,
    ): SetPauseLengthUseCase = SetPauseLengthUseCase(repo, pin, cooldown, clock)
}
