package com.focusguard.core.testing

import com.focusguard.core.domain.model.TimeWindow
import com.focusguard.core.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeSettingsRepository : SettingsRepository {
    private val _bedtime = MutableStateFlow<TimeWindow?>(null)
    private val _onboardingComplete = MutableStateFlow(false)
    private val _webContentBlockingEnabled = MutableStateFlow(false)

    override fun getBedtime(): Flow<TimeWindow?> = _bedtime

    override suspend fun setBedtime(window: TimeWindow?) {
        _bedtime.value = window
    }

    override fun isOnboardingComplete(): Flow<Boolean> = _onboardingComplete

    override suspend fun setOnboardingComplete() {
        _onboardingComplete.value = true
    }

    override fun isWebContentBlockingEnabled(): Flow<Boolean> = _webContentBlockingEnabled

    override suspend fun enableWebContentBlocking() {
        _webContentBlockingEnabled.value = true
    }
}
