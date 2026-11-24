package com.focusguard.core.testing

import com.focusguard.core.domain.model.PausePolicy
import com.focusguard.core.domain.model.WebsitePause
import com.focusguard.core.domain.repository.PauseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakePauseRepository : PauseRepository {
    private val pauses = MutableStateFlow<List<WebsitePause>>(emptyList())
    private val length = MutableStateFlow(PausePolicy.DEFAULT_LENGTH_MINUTES)

    override fun getPausesSince(sinceMillis: Long): Flow<List<WebsitePause>> = pauses.map { all -> all.filter { it.startedAtMillis >= sinceMillis }.sortedBy { it.startedAtMillis } }

    override suspend fun addPause(pause: WebsitePause) {
        pauses.update { it + pause }
    }

    override suspend fun pruneBefore(beforeMillis: Long) {
        pauses.update { all -> all.filter { it.startedAtMillis >= beforeMillis } }
    }

    override fun getPauseLengthMinutes(): Flow<Int> = length

    override suspend fun setPauseLengthMinutes(minutes: Int) {
        length.value = minutes
    }
}
