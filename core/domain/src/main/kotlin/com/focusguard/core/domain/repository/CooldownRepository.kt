package com.focusguard.core.domain.repository

import com.focusguard.core.domain.model.CooldownLockedException
import com.focusguard.core.domain.model.CooldownState
import com.focusguard.core.domain.time.ClockProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

interface CooldownRepository {
    fun getCooldown(): Flow<CooldownState>

    suspend fun setCooldown(state: CooldownState)
}

/** Called by every use case that changes something cooldown locks. Throws while it's locked. */
suspend fun CooldownRepository.requireUnlocked(clock: ClockProvider) {
    if (getCooldown().first().isLockedAt(clock.epochMillis())) throw CooldownLockedException()
}
