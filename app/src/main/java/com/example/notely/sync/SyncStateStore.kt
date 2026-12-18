package com.example.notely.sync

/** The small amount of state a sync needs to remember between runs. */
data class SyncState(
    val accountEmail: String? = null,
    val pageToken: String? = null,
    val lastSyncAt: Long = 0L,
    val lastOutcome: String = ""
)

/**
 * Where that state lives. An interface so the engine can be tested with an in-memory version while
 * the app uses DataStore.
 */
interface SyncStateStore {
    suspend fun read(): SyncState

    suspend fun setAccount(email: String?)
    suspend fun setPageToken(token: String?)
    suspend fun recordRun(finishedAt: Long, outcome: String)

    /** Called when the account changes, so the next run starts from a clean first sync. */
    suspend fun resetForNewAccount(email: String)
}
