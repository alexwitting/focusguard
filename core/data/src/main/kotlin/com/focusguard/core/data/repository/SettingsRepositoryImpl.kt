package com.focusguard.core.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.focusguard.core.data.local.dto.toJson
import com.focusguard.core.data.local.dto.toTimeWindow
import com.focusguard.core.domain.model.TimeWindow
import com.focusguard.core.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class SettingsRepositoryImpl
    @Inject
    constructor(
        private val dataStore: DataStore<Preferences>,
    ) : SettingsRepository {
        override fun getBedtime(): Flow<TimeWindow?> =
            dataStore.data.map { prefs ->
                prefs[Keys.BEDTIME_JSON]?.toTimeWindow()
            }

        override suspend fun setBedtime(window: TimeWindow?) {
            dataStore.edit { prefs ->
                if (window == null) {
                    prefs.remove(Keys.BEDTIME_JSON)
                } else {
                    prefs[Keys.BEDTIME_JSON] = window.toJson()
                }
            }
        }

        override fun isOnboardingComplete(): Flow<Boolean> = dataStore.data.map { it[Keys.ONBOARDING_COMPLETE] ?: false }

        override suspend fun setOnboardingComplete() {
            dataStore.edit { it[Keys.ONBOARDING_COMPLETE] = true }
        }

        override fun isWebContentBlockingEnabled(): Flow<Boolean> = dataStore.data.map { it[Keys.WEB_CONTENT_BLOCKING_ENABLED] ?: false }

        override suspend fun enableWebContentBlocking() {
            dataStore.edit { it[Keys.WEB_CONTENT_BLOCKING_ENABLED] = true }
        }

        private object Keys {
            val BEDTIME_JSON = stringPreferencesKey("bedtime_json")
            val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
            val WEB_CONTENT_BLOCKING_ENABLED = booleanPreferencesKey("web_content_blocking_enabled")
        }
    }
