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
        val stored = stateStore.read()
        _state.update {
            it.copy(
                running = false,
                signedIn = auth.validToken() != null,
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

    fun describe(outcome: SyncOutcome): String = when (outcome) {
        is SyncOutcome.Success -> when {
            outcome.pushed == 0 && outcome.pulled == 0 && outcome.deleted == 0 ->
                "Everything is already up to date"

            else -> buildString {
                append("Synced: ${outcome.pushed} sent, ${outcome.pulled} received")
                if (outcome.deleted > 0) append(", ${outcome.deleted} removed")
                if (outcome.conflicts > 0) append(", ${outcome.conflicts} kept as conflict copies")
            }
        }

        SyncOutcome.NotConfigured -> NOT_CONFIGURED_MESSAGE

        is SyncOutcome.PartlyDone ->
            "Partly done: ${outcome.pushed} sent, ${outcome.pulled} received, ${outcome.failed} failed " +
                "and will be tried again. " + describe(outcome.failure)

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
