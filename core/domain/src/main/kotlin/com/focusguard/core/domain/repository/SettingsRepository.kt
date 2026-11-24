package com.focusguard.core.domain.repository

import com.focusguard.core.domain.model.TimeWindow
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    fun getBedtime(): Flow<TimeWindow?>

    suspend fun setBedtime(window: TimeWindow?)

    fun isOnboardingComplete(): Flow<Boolean>

    suspend fun setOnboardingComplete()

    fun isWebContentBlockingEnabled(): Flow<Boolean>

    // Enable-only by design — once on, this cannot be turned back off from within the app.
    suspend fun enableWebContentBlocking()
}
