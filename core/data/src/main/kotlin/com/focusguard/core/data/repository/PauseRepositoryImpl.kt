package com.focusguard.core.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import com.focusguard.core.data.local.dao.PauseDao
import com.focusguard.core.data.local.entity.WebsitePauseEntity
import com.focusguard.core.domain.model.PausePolicy
import com.focusguard.core.domain.model.WebsitePause
import com.focusguard.core.domain.repository.PauseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** Pause history in Room; the pause length in DataStore. */
class PauseRepositoryImpl
    @Inject
    constructor(
        private val dao: PauseDao,
        private val dataStore: DataStore<Preferences>,
    ) : PauseRepository {
        override fun getPausesSince(sinceMillis: Long): Flow<List<WebsitePause>> = dao.getSince(sinceMillis).map { rows -> rows.map { WebsitePause(it.domain, it.startedAt, it.endsAt) } }

        override suspend fun addPause(pause: WebsitePause) = dao.insert(WebsitePauseEntity(domain = pause.domain, startedAt = pause.startedAtMillis, endsAt = pause.endsAtMillis))

        override suspend fun pruneBefore(beforeMillis: Long) = dao.deleteBefore(beforeMillis)

        override fun getPauseLengthMinutes(): Flow<Int> = dataStore.data.map { it[PAUSE_LENGTH] ?: PausePolicy.DEFAULT_LENGTH_MINUTES }

        override suspend fun setPauseLengthMinutes(minutes: Int) {
            dataStore.edit { it[PAUSE_LENGTH] = minutes }
        }

        private companion object {
            val PAUSE_LENGTH = intPreferencesKey("pause_length_minutes")
        }
    }
