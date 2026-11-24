package com.focusguard.core.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import com.focusguard.core.domain.model.CooldownState
import com.focusguard.core.domain.repository.CooldownRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class CooldownRepositoryImpl
    @Inject
    constructor(
        private val dataStore: DataStore<Preferences>,
    ) : CooldownRepository {
        override fun getCooldown(): Flow<CooldownState> = dataStore.data.map { CooldownState(enabled = it[ENABLED] ?: false, switchOffRequestedAtMillis = it[SWITCH_OFF_REQUESTED_AT]) }

        override suspend fun setCooldown(state: CooldownState) {
            dataStore.edit { prefs ->
                prefs[ENABLED] = state.enabled
                val requestedAt = state.switchOffRequestedAtMillis
                if (requestedAt == null) prefs.remove(SWITCH_OFF_REQUESTED_AT) else prefs[SWITCH_OFF_REQUESTED_AT] = requestedAt
            }
        }

        private companion object {
            val ENABLED = booleanPreferencesKey("cooldown_enabled")
            val SWITCH_OFF_REQUESTED_AT = longPreferencesKey("cooldown_switch_off_requested_at")
        }
    }
