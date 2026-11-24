package com.focusguard.core.domain.usecase.cooldown

import com.focusguard.core.domain.model.CooldownState
import com.focusguard.core.domain.model.PinVerificationToken
import com.focusguard.core.domain.repository.CooldownRepository
import com.focusguard.core.domain.repository.PinRepository
import com.focusguard.core.domain.repository.requireValidTokenIfEnabled
import com.focusguard.core.domain.time.ClockProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class GetCooldownStateUseCase(
    private val repository: CooldownRepository,
) {
    operator fun invoke(): Flow<CooldownState> = repository.getCooldown()
}

/** Turns cooldown on straight away. Turning on only tightens, so it needs no PIN. */
class TurnOnCooldownUseCase(
    private val repository: CooldownRepository,
) {
    suspend operator fun invoke() {
        if (!repository.getCooldown().first().enabled) repository.setCooldown(CooldownState(enabled = true))
    }
}

/** Starts the 24-hour wait to turn cooldown off. Needs the PIN when one is set. */
class RequestCooldownOffUseCase(
    private val repository: CooldownRepository,
    private val pinRepository: PinRepository,
    private val clockProvider: ClockProvider,
) {
    suspend operator fun invoke(token: PinVerificationToken?) {
        val state = repository.getCooldown().first()
        check(state.enabled) { "Cooldown is already off" }
        check(!state.isSwitchingOff) { "Cooldown is already turning off" }
        pinRepository.requireValidTokenIfEnabled(token, "turn off cooldown", clockProvider)
        repository.setCooldown(state.copy(switchOffRequestedAtMillis = clockProvider.epochMillis()))
    }
}

/** Cancels a pending switch-off; cooldown stays on. */
class CancelCooldownOffUseCase(
    private val repository: CooldownRepository,
) {
    suspend operator fun invoke() {
        val state = repository.getCooldown().first()
        if (state.isSwitchingOff) repository.setCooldown(state.copy(switchOffRequestedAtMillis = null))
    }
}

/** Turns cooldown off if its switch-off wait is over. Returns true when it did. */
class CompleteCooldownOffUseCase(
    private val repository: CooldownRepository,
    private val clockProvider: ClockProvider,
) {
    suspend operator fun invoke(): Boolean {
        val offAt = repository.getCooldown().first().switchOffAtMillis ?: return false
        if (clockProvider.epochMillis() < offAt) return false
        repository.setCooldown(CooldownState())
        return true
    }
}

/** After the clock jumps forward, starts a pending switch-off's 24 hours again from now. */
class RestartCooldownWaitUseCase(
    private val repository: CooldownRepository,
    private val clockProvider: ClockProvider,
) {
    suspend operator fun invoke() {
        val state = repository.getCooldown().first()
        if (state.isSwitchingOff) repository.setCooldown(state.copy(switchOffRequestedAtMillis = clockProvider.epochMillis()))
    }
}
