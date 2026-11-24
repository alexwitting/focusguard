package com.focusguard.core.domain.usecase.block

import com.focusguard.core.domain.model.PinVerificationToken
import com.focusguard.core.domain.repository.CooldownRepository
import com.focusguard.core.domain.repository.PinRepository
import com.focusguard.core.domain.repository.WebBlockRuleRepository
import com.focusguard.core.domain.repository.requireUnlocked
import com.focusguard.core.domain.repository.requireValidTokenIfEnabled
import com.focusguard.core.domain.time.ClockProvider

class DeleteWebBlockRuleUseCase(
    private val webBlockRuleRepository: WebBlockRuleRepository,
    private val pinRepository: PinRepository,
    private val cooldownRepository: CooldownRepository,
    private val clockProvider: ClockProvider,
) {
    suspend operator fun invoke(
        domain: String,
        token: PinVerificationToken?,
    ) {
        cooldownRepository.requireUnlocked(clockProvider)
        pinRepository.requireValidTokenIfEnabled(token, "delete web block rules", clockProvider)
        webBlockRuleRepository.deleteWebBlockRule(domain)
    }
}
