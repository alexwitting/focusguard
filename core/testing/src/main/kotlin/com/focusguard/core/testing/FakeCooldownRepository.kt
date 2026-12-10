package com.focusguard.core.testing

import com.focusguard.core.domain.model.CooldownState
import com.focusguard.core.domain.repository.CooldownRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeCooldownRepository : CooldownRepository {
    private val state = MutableStateFlow(CooldownState())

    override fun getCooldown(): Flow<CooldownState> = state

    override suspend fun setCooldown(state: CooldownState) {
        this.state.value = state
    }
}
