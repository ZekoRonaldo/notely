package com.example.notely.sync


import com.example.notely.sync.auth.GoogleAuthManager
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/**
 * What the screens see of sync: whether it is configured at all, which account, when it last ran and
 * what happened. The work itself belongs to [SyncEngine]; this runs it and turns the outcome into a
 * sentence a person can read.
 */
@Singleton
class SyncManager @Inject constructor(
    private val engine: SyncEngine,
    private val stateStore: SyncStateStore,
    private val auth: GoogleAuthManager,
    private val config: SyncConfig,
    private val scheduler: SyncScheduler
) {

    data class UiState(
        val configured: Boolean = false,
        val signedIn: Boolean = false,
        val email: String? = null,
        val lastSyncAt: Long = 0L,
        val lastOutcome: String = "",
        val running: Boolean = false,
        val needsSignIn: Boolean = false,
        /** What the last run actually moved, and why it failed if it did. */
        val lastPushed: Int = 0,
        val lastPulled: Int = 0,
        val lastFailure: String? = null,
        /** Files in the app folder that could not be read and were skipped. */
        val lastSkipped: Int = 0,
        /** How many files the app folder showed on the last run. */
        val lastListed: Int = 0,
        val message: String? = null
    )

    private val _state = MutableStateFlow(UiState(configured = config.isConfigured))
    val state: StateFlow<UiState> = _state

    suspend fun refresh() {
        val stored = stateStore.read()
        _state.update {
            it.copy(
                configured = config.isConfigured,
                signedIn = auth.signedInEmail() != null && auth.validToken() != null,
                // A remembered account with no valid token is the seven-day Testing expiry, not an error.
                needsSignIn = (auth.signedInEmail() ?: stored.accountEmail) != null &&
                    (auth.signedInEmail() == null || auth.validToken() == null),
                email = auth.signedInEmail() ?: stored.accountEmail,
                lastSyncAt = stored.lastSyncAt,
                lastOutcome = stored.lastOutcome
            )
        }
    }

    /** Called after a successful sign-in so the first run starts from a clean state. */
    suspend fun onSignedIn(email: String) {
        val stored = stateStore.read()
        if (stored.accountEmail != null && stored.accountEmail != email) {
            stateStore.resetForNewAccount(email)
        } else {
            stateStore.setAccount(email)
        }
        refresh()
        syncNow()
        scheduler.ensurePeriodic()
    }

    suspend fun onSignedOut() {
        auth.signOut()
        stateStore.setPageToken(null)
        stateStore.setAccount(null)
        scheduler.cancelAll()
        _state.update { it.copy(signedIn = false, email = null, needsSignIn = false, message = "Signed out") }
    }

    suspend fun syncNow(): SyncOutcome {
        if (!config.isConfigured) {
            _state.update { it.copy(configured = false, message = NOT_CONFIGURED_MESSAGE) }
            return SyncOutcome.NotConfigured
        }
        _state.update { it.copy(running = true, message = null) }
        val outcome = engine.sync()
        if (outcome is SyncOutcome.Failed && outcome.failure == SyncFailure.NeedsSignIn) {
            // Pause the background job until he signs in, instead of asking Google every 15 minutes.
            // Signing in calls ensurePeriodic again.
            scheduler.cancelAll()
        }
        val stored = stateStore.read()
        _state.update {
            it.copy(
                running = false,
                // A run that came back needing a sign-in means the token is dead, whatever the
                // keystore still holds. The screen must not call that signed in.
                signedIn = auth.validToken() != null && !(
                    outcome is SyncOutcome.Failed && outcome.failure == SyncFailure.NeedsSignIn
                    ),
                email = auth.signedInEmail() ?: stored.accountEmail,
                lastSyncAt = stored.lastSyncAt,
                lastOutcome = stored.lastOutcome,
                needsSignIn = outcome is SyncOutcome.Failed && outcome.failure == SyncFailure.NeedsSignIn,
                lastPushed = when (outcome) {
                    is SyncOutcome.Success -> outcome.pushed
                    is SyncOutcome.PartlyDone -> outcome.pushed
                    else -> 0
                },
                lastPulled = when (outcome) {
                    is SyncOutcome.Success -> outcome.pulled
                    is SyncOutcome.PartlyDone -> outcome.pulled
                    else -> 0
                },
                lastListed = when (outcome) {
                    is SyncOutcome.Success -> outcome.listed
                    else -> 0
                },
                lastSkipped = when (outcome) {
                    is SyncOutcome.Success -> outcome.skipped
                    is SyncOutcome.PartlyDone -> outcome.skipped
                    else -> 0
                },
                lastFailure = when (outcome) {
                    is SyncOutcome.Success -> null
                    is SyncOutcome.PartlyDone -> describe(outcome.failure)
                    is SyncOutcome.Failed -> describe(outcome.failure)
                    SyncOutcome.NotConfigured -> NOT_CONFIGURED_MESSAGE
                },
                message = describe(outcome)
            )
        }
        return outcome
    }

    /**
     * The files in the app folder this app cannot read, so the UI can show the count before anything
     * is deleted. A failure to list them comes back as a message, not an exception.
     */
    suspend fun unreadableFiles(): Pair<List<UnreadableFile>, String?> = try {
        engine.unreadableFiles().map { UnreadableFile(it.fileId, describeFile(it)) } to null
    } catch (e: RemoteException) {
        emptyList<UnreadableFile>() to describe(e.failure)
    }

    /** One unreadable file as the repair list shows it: its name in Drive and how big it is. */
    data class UnreadableFile(val fileId: String, val label: String)

    private fun describeFile(file: RemoteFile): String {
        val name = file.name ?: file.fileId
        val kind = if (file.unreadable) "" else " · older copy of a note"
        return name + " · " + file.sizeBytes + " bytes" + kind
    }

    /**
     * Removes the files this app cannot read. Only those: every readable note stays where it is.
     * Returns how many went and a sentence for the screen.
     */
    suspend fun repair(): Pair<Int, String> {
        val (ids, error) = unreadableFiles()
        if (error != null) return 0 to error
        if (ids.isEmpty()) return 0 to "Nothing to repair: every file in the app folder is readable and there are no older copies."
        var deleted = 0
        for (id in ids.map { it.fileId }) {
            try {
                engine.deleteFile(id)
                deleted++
            } catch (e: RemoteException) {
                return deleted to "Removed $deleted of ${ids.size} files, then Google said: " + describe(e.failure)
            }
        }
        val noun = if (deleted == 1) "file" else "files"
        return deleted to "Removed $deleted $noun from the app folder: the ones that could not be read and any older copies. Your notes were not touched."
    }

    fun describe(outcome: SyncOutcome): String = when (outcome) {
        is SyncOutcome.Success -> when {
            outcome.pushed == 0 && outcome.pulled == 0 && outcome.deleted == 0 &&
                outcome.skipped == 0 -> "Everything is already up to date"

            else -> buildString {
                append("Synced: ${outcome.pushed} sent, ${outcome.pulled} received")
                if (outcome.deleted > 0) append(", ${outcome.deleted} removed")
                if (outcome.conflicts > 0) append(", ${outcome.conflicts} kept as conflict copies")
                if (outcome.skipped > 0) {
                    append(", ${outcome.skipped} unreadable file")
                    if (outcome.skipped != 1) append("s")
                    append(" skipped")
                }
            }
        }

        SyncOutcome.NotConfigured -> NOT_CONFIGURED_MESSAGE

        is SyncOutcome.PartlyDone -> buildString {
            append("Partly done: ${outcome.pushed} sent, ${outcome.pulled} received, ${outcome.failed} failed ")
            append("and will be tried again. ")
            append(describe(outcome.failure))
            if (outcome.skipped > 0) {
                append(" ${outcome.skipped} unreadable file")
                if (outcome.skipped != 1) append("s")
                append(" skipped.")
            }
        }

        is SyncOutcome.Failed -> describe(outcome.failure)
    }

    fun describe(failure: SyncFailure): String = when (failure) {
        SyncFailure.NotConfigured -> NOT_CONFIGURED_MESSAGE
        SyncFailure.NeedsSignIn ->
            "Sign in with Google to sync. Nothing is lost; the notes stay on this phone."

        SyncFailure.AccountChanged ->
            "A different Google account is signed in. Sign in with the account this phone was using."

        is SyncFailure.RateLimited -> "Google asked to slow down. It will try again in a few minutes."
        SyncFailure.Offline -> "No connection. It will try again when the phone is back online."
        is SyncFailure.ServerError -> "Google returned an error (${failure.status}). It will try again later."
        is SyncFailure.CorruptFile -> "A file in the app folder could not be read: " + failure.detail
        is SyncFailure.Partial -> "Some notes could not be synced."
    }

    companion object {
        const val NOT_CONFIGURED_MESSAGE =
            "Sync is not set up in this build: it needs an OAuth client id. Your notes stay on this phone and nothing is sent anywhere."
    }
}
