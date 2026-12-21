package com.example.notely.sync.auth

import android.accounts.Account
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.notely.sync.SyncConfig
import com.example.notely.sync.TimeSource
import com.example.notely.util.SecureKeyStore
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.tasks.await

sealed class SignInResult {
    data class SignedIn(val email: String, val expiresAt: Long) : SignInResult()

    /** Google wants the user to confirm the Drive scope; the caller must launch this. */
    data class NeedsConsent(val intent: IntentSender, val email: String) : SignInResult()

    data class Failed(val message: String) : SignInResult()

    data object Cancelled : SignInResult()

    data object NotConfigured : SignInResult()
}

/**
 * Google sign-in in the two steps a Drive-scoped app actually needs:
 *
 *  1. Credential Manager picks the account and returns an ID token, so the app knows which Google
 *     account this is. This is the step that needs the OAuth web client id from the build.
 *  2. The Identity Authorization API asks that account for an access token limited to
 *     drive.appdata. This step needs an OAuth client registered for this package name and the
 *     signing certificate's SHA-1, which is what the README checklist covers.
 *
 * Only the access token is kept, encrypted, with its expiry. There is no refresh token: a client-side
 * Google sign-in does not get one, so the background sync uses the token while it is valid and the
 * app asks for a fresh one next time it is opened. That limit is in the README as well.
 */
@Singleton
class GoogleAuthManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val keyStore: SecureKeyStore,
    private val config: SyncConfig,
    private val clock: TimeSource
) {

    private var pendingEmail: String? = null

    fun isConfigured(): Boolean = config.isConfigured

    fun signedInEmail(): String? = keyStore.googleAccountEmail()

    /** A token still good for at least another minute, or null. */
    fun validToken(): String? {
        val token = keyStore.googleToken() ?: return null
        val expiry = keyStore.googleTokenExpiresAt()
        return if (expiry - EXPIRY_MARGIN_MS > clock.now()) token else null
    }

    suspend fun signIn(activity: Activity): SignInResult {
        if (!config.isConfigured) return SignInResult.NotConfigured
        val picked = try {
            pickAccount(activity)
        } catch (e: Exception) {
            return SignInResult.Failed(configurationMessage(e))
        }
        val email = picked ?: return SignInResult.Cancelled
        return authorize(activity, email)
    }

    /**
     * A configuration failure is almost always the Android OAuth client not knowing this build's
     * signing certificate. Say that, with the SHA-1 to compare, instead of a generic refusal.
     */
    private fun configurationMessage(e: Exception): String {
        val text = (e.message ?: "") + " " + e.javaClass.simpleName
        val looksLikeConfig = listOf("configuration", "DEVELOPER_ERROR", "invalid_client", "unregistered", "API is not enabled", "10:")
            .any { text.contains(it, ignoreCase = true) }
        return if (looksLikeConfig) {
            "Google refused this build's sign-in as a configuration problem, which almost always means " +
                "the Android OAuth client does not know this app's signing certificate. Package " +
                "com.example.notely, debug certificate SHA-1 $DEBUG_SHA1. Add that SHA-1 to the " +
                "Android client in the Google Cloud console, then install this build again."
        } else {
            "Google sign-in failed: " + (e.message ?: e.javaClass.simpleName)
        }
    }

    /** Asks for the Drive scope for an account the app already knows. */
    suspend fun authorize(activity: Activity, email: String): SignInResult {
        val request = AuthorizationRequest.Builder()
            .setRequestedScopes(listOf(Scope(config.driveScope)))
            .setAccount(Account(email, GOOGLE_ACCOUNT_TYPE))
            .build()
        return try {
            handleAuthorization(Identity.getAuthorizationClient(activity).authorize(request).await(), email)
        } catch (e: Exception) {
            SignInResult.Failed(e.message ?: "Google refused the sign-in")
        }
    }

    /** Called with the result of the consent screen that [SignInResult.NeedsConsent] asked for. */
    suspend fun completeConsent(data: Intent?): SignInResult {
        val email = pendingEmail ?: return SignInResult.Failed("No account to finish signing in")
        if (data == null) return SignInResult.Cancelled
        return try {
            val result = Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(data)
            handleAuthorization(result, email)
        } catch (e: Exception) {
            SignInResult.Failed(e.message ?: "Google refused the sign-in")
        }
    }

    fun signOut() {
        keyStore.clearGoogleToken()
        pendingEmail = null
    }

    private fun handleAuthorization(result: AuthorizationResult, email: String): SignInResult {
        if (result.hasResolution()) {
            val intent = result.pendingIntent
                ?: return SignInResult.Failed("Google asked for consent but sent no way to show it")
            pendingEmail = email
            return SignInResult.NeedsConsent(intent.intentSender, email)
        }
        val token = result.accessToken
        if (token.isNullOrBlank()) return SignInResult.Failed("Google returned no access token")
        val expiresAt = clock.now() + TOKEN_LIFETIME_MS
        keyStore.setGoogleToken(token, expiresAt, email)
        pendingEmail = null
        return SignInResult.SignedIn(email, expiresAt)
    }

    /** The account picker, through Credential Manager. */
    private suspend fun pickAccount(activity: Activity): String? = try {
        val option = GetGoogleIdOption.Builder()
            .setServerClientId(config.webClientId)
            .setFilterByAuthorizedAccounts(false)
            .setAutoSelectEnabled(false)
            .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val credential = CredentialManager.create(context).getCredential(activity, request).credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            GoogleIdTokenCredential.createFrom(credential.data).id
        } else {
            null
        }
    } catch (e: NoCredentialException) {
        // No Google account on this device, or none the Credential Manager can offer.
        null
    } catch (e: GetCredentialCancellationException) {
        // The user closed the account sheet.
        null
    } catch (e: Exception) {
        // Anything else is rethrown so a configuration failure can name itself instead of
        // looking like the user cancelled.
        throw e
    }

    private companion object {
        const val GOOGLE_ACCOUNT_TYPE = "com.google"

        /** Access tokens from Google last an hour; this keeps a margin. */
        const val TOKEN_LIFETIME_MS = 55L * 60L * 1000L
        const val EXPIRY_MARGIN_MS = 60L * 1000L

        /** The debug certificate this build is signed with, for the configuration message. */
        const val DEBUG_SHA1 = "06:38:62:5A:4C:38:58:F8:CD:52:74:6D:95:29:B6:D1:93:5B:77:0E"
    }
}
