package com.example.notely.sync

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

/** [SyncStateStore] in the same DataStore the settings use, under its own keys. */
@Singleton
class DataStoreSyncStateStore @Inject constructor(
    private val dataStore: DataStore<Preferences>
) : SyncStateStore {

    private object Keys {
        val email = stringPreferencesKey("sync_account_email")
        val pageToken = stringPreferencesKey("sync_page_token")
        val lastSyncAt = longPreferencesKey("sync_last_at")
        val outcome = stringPreferencesKey("sync_last_outcome")
    }

    override suspend fun read(): SyncState {
        val prefs = dataStore.data.first()
        return SyncState(
            accountEmail = prefs[Keys.email],
            pageToken = prefs[Keys.pageToken],
            lastSyncAt = prefs[Keys.lastSyncAt] ?: 0L,
            lastOutcome = prefs[Keys.outcome] ?: ""
        )
    }

    override suspend fun setAccount(email: String?) {
        dataStore.edit { prefs ->
            if (email.isNullOrBlank()) prefs.remove(Keys.email) else prefs[Keys.email] = email
        }
    }

    override suspend fun setPageToken(token: String?) {
        dataStore.edit { prefs ->
            if (token.isNullOrBlank()) prefs.remove(Keys.pageToken) else prefs[Keys.pageToken] = token
        }
    }

    override suspend fun recordRun(finishedAt: Long, outcome: String) {
        dataStore.edit { prefs ->
            prefs[Keys.lastSyncAt] = finishedAt
            prefs[Keys.outcome] = outcome
        }
    }

    override suspend fun resetForNewAccount(email: String) {
        dataStore.edit { prefs ->
            prefs[Keys.email] = email
            prefs.remove(Keys.pageToken)
            prefs.remove(Keys.lastSyncAt)
            prefs[Keys.outcome] = "account changed; the next sync starts fresh"
        }
    }
}
