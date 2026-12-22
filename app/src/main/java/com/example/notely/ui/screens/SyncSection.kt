package com.example.notely.ui.screens

/**
 * What the Google Drive sync section shows, decided in one place and away from Compose so the rule
 * can be tested: every state the app can reach has to offer the control that gets out of it. The
 * NeedsSignIn state is the one that bit us: the app said "sign in" and offered no way to do it.
 */
data class SyncSectionState(
    val accountLabel: String?,
    val message: String,
    val primary: Primary,
    val showSyncNow: Boolean,
    val showSignOut: Boolean
) {
    enum class Primary { NONE, SIGN_IN, SYNC_NOW }
}

fun syncSectionState(
    configured: Boolean,
    signedIn: Boolean,
    needsSignIn: Boolean,
    email: String?,
    lastSyncAt: Long,
    running: Boolean,
    notConfiguredMessage: String,
    needsSignInMessage: String
): SyncSectionState = when {
    !configured -> SyncSectionState(
        accountLabel = null,
        message = notConfiguredMessage,
        primary = SyncSectionState.Primary.NONE,
        showSyncNow = false,
        showSignOut = false
    )

    // A dead or revoked token comes first: the account is remembered, but it is not signed in.
    needsSignIn -> SyncSectionState(
        accountLabel = email?.let { "Last account: $it" },
        message = needsSignInMessage,
        primary = SyncSectionState.Primary.SIGN_IN,
        showSyncNow = false,
        showSignOut = email != null
    )

    !signedIn -> SyncSectionState(
        accountLabel = email?.let { "Last account: $it" },
        message = if (email != null) {
            "Signed out. Sign in again to keep syncing with the same Google account."
        } else {
            "Signed out. Sign in to keep your notes in your own Google Drive, inside the app's private folder."
        },
        primary = SyncSectionState.Primary.SIGN_IN,
        showSyncNow = false,
        showSignOut = false
    )

    else -> SyncSectionState(
        accountLabel = "Signed in as " + (email ?: "a Google account"),
        message = if (lastSyncAt > 0L) "Last sync " + formatSyncTime(lastSyncAt) else "Not synced yet",
        primary = SyncSectionState.Primary.SYNC_NOW,
        showSyncNow = true,
        showSignOut = true
    )
}
