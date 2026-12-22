package com.example.notely.sync

/**
 * What went wrong, in the terms the UI and the worker need: whether to ask the user to sign in,
 * whether to back off, or whether to try again later on its own.
 */
sealed class SyncFailure {
    /** No OAuth client id in the build, so the feature cannot run at all. */
    data object NotConfigured : SyncFailure()

    /** No usable token: never signed in, expired, or revoked. Needs the user. */
    data object NeedsSignIn : SyncFailure()

    /** The account signed in is not the account the local state belongs to. */
    data object AccountChanged : SyncFailure()

    /** Google asked us to slow down. */
    data class RateLimited(val retryAfterSeconds: Long? = null) : SyncFailure()

    /** No network, or a timeout. */
    data object Offline : SyncFailure()

    /** Google answered with something we cannot fix by retrying. */
    data class ServerError(val status: Int, val message: String?) : SyncFailure()

    /** A file in the app data folder that this app cannot read as a note. */
    data class CorruptFile(val fileId: String, val detail: String) : SyncFailure()

    /** Some notes moved, others did not. The failed ones stay dirty for the next run. */
    data class Partial(val failed: Int, val total: Int, val reason: String) : SyncFailure()

    companion object {
        /** Maps an HTTP answer from Drive onto the failure the rest of the app understands. */
        fun forHttp(status: Int, message: String? = null, retryAfterHeader: String? = null): SyncFailure =
            when {
                status == 401 -> NeedsSignIn
                status == 403 && message?.contains("insufficientPermissions", true) == true -> NeedsSignIn
                status == 403 || status == 429 -> RateLimited(retryAfterHeader?.toLongOrNull())
                status in 500..599 -> ServerError(status, message)
                else -> ServerError(status, message)
            }
    }
}
