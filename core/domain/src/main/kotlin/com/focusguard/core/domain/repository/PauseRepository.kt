package com.focusguard.core.domain.repository

import com.focusguard.core.domain.model.WebsitePause
import kotlinx.coroutines.flow.Flow

interface PauseRepository {
    /** Pauses that started at or after [sinceMillis], oldest first. */
    fun getPausesSince(sinceMillis: Long): Flow<List<WebsitePause>>

    suspend fun addPause(pause: WebsitePause)

    /** Deletes pauses that started before [beforeMillis]. */
    suspend fun pruneBefore(beforeMillis: Long)

    fun getPauseLengthMinutes(): Flow<Int>

    suspend fun setPauseLengthMinutes(minutes: Int)
}
