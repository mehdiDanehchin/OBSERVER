package com.observer.core.datastore

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

const val CONSENT_VERSION = "1.0.0"

private val Context.dataStore by preferencesDataStore(name = "observer_preferences")

class ObserverPreferences(private val context: Context) {

    private object Keys {
        val consentedVersion = stringPreferencesKey("consented_version")
        val darkTheme = booleanPreferencesKey("dark_theme")
        val participantId = stringPreferencesKey("participant_id")
        val launchCount = intPreferencesKey("launch_count")
    }

    val consentVersion: Flow<String?> = context.dataStore.data.map { it[Keys.consentedVersion] }

    val hasCurrentConsent: Flow<Boolean> =
        consentVersion.map { it == CONSENT_VERSION }

    val darkTheme: Flow<Boolean> = context.dataStore.data.map { it[Keys.darkTheme] ?: true }

    val participantId: Flow<String?> = context.dataStore.data.map { it[Keys.participantId] }

    suspend fun acceptConsent(version: String = CONSENT_VERSION) {
        context.dataStore.edit {
            it[Keys.consentedVersion] = version
            if (it[Keys.participantId].isNullOrBlank()) {
                it[Keys.participantId] = java.util.UUID.randomUUID().toString()
            }
        }
    }

    suspend fun setDarkTheme(dark: Boolean) {
        context.dataStore.edit { it[Keys.darkTheme] = dark }
    }

    /** Withdraws consent. The participant id and the stored sessions stay untouched. */
    suspend fun clearConsent() {
        context.dataStore.edit { it.remove(Keys.consentedVersion) }
    }

    suspend fun ensureParticipantId(): String {
        var id: String? = null
        context.dataStore.edit {
            val existing = it[Keys.participantId]
            if (existing.isNullOrBlank()) {
                val created = java.util.UUID.randomUUID().toString()
                it[Keys.participantId] = created
                id = created
            } else {
                id = existing
            }
            it[Keys.launchCount] = (it[Keys.launchCount] ?: 0) + 1
        }
        return id ?: java.util.UUID.randomUUID().toString()
    }
}
