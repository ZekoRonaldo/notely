package com.example.notely.util

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The Gemini API key is encrypted with an AES-256-GCM key that lives in the Android Keystore,
 * and only the ciphertext is written to the app's preferences. Nothing here needs the
 * biometric permissions that androidx.security:security-crypto drags in.
 */
@Singleton
class SecureKeyStore @Inject constructor(@ApplicationContext context: Context) {

    private val prefs = context.getSharedPreferences("notely_secure", Context.MODE_PRIVATE)

    fun geminiKey(): String? {
        val stored = prefs.getString(KEY_GEMINI, null) ?: return null
        return runCatching { decrypt(stored) }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    fun setGeminiKey(key: String?) {
        if (key.isNullOrBlank()) {
            prefs.edit().remove(KEY_GEMINI).apply()
            return
        }
        val encrypted = runCatching { encrypt(key.trim()) }.getOrNull() ?: return
        prefs.edit().putString(KEY_GEMINI, encrypted).apply()
    }

    fun hasGeminiKey(): Boolean = geminiKey() != null

    // ---- Google Drive sync token -------------------------------------------------------------

    /**
     * The Drive access token from the last interactive sign-in, encrypted like the Gemini key. The
     * expiry and the account address are not secrets, so they are kept in the clear.
     */
    fun googleToken(): String? {
        val stored = prefs.getString(KEY_GOOGLE_TOKEN, null) ?: return null
        return runCatching { decrypt(stored) }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    fun googleTokenExpiresAt(): Long = prefs.getLong(KEY_GOOGLE_EXPIRY, 0L)

    fun googleAccountEmail(): String? = prefs.getString(KEY_GOOGLE_EMAIL, null)

    fun setGoogleToken(token: String?, expiresAt: Long, email: String?) {
        val editor = prefs.edit()
        if (token.isNullOrBlank()) {
            editor.remove(KEY_GOOGLE_TOKEN)
        } else {
            runCatching { encrypt(token) }.getOrNull()?.let { editor.putString(KEY_GOOGLE_TOKEN, it) }
        }
        editor.putLong(KEY_GOOGLE_EXPIRY, expiresAt)
        if (email.isNullOrBlank()) editor.remove(KEY_GOOGLE_EMAIL) else editor.putString(KEY_GOOGLE_EMAIL, email)
        editor.apply()
    }

    fun clearGoogleToken() {
        prefs.edit().remove(KEY_GOOGLE_TOKEN).remove(KEY_GOOGLE_EXPIRY).remove(KEY_GOOGLE_EMAIL).apply()
    }

    /** One-time consent before any note text is sent to Google's Gemini API. */
    fun hasAiConsent(): Boolean = prefs.getBoolean(KEY_AI_CONSENT, false)

    fun setAiConsent(granted: Boolean) {
        prefs.edit().putBoolean(KEY_AI_CONSENT, granted).apply()
    }

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    private fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val iv = cipher.iv
        val body = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(iv.size + body.size)
        iv.copyInto(combined, 0)
        body.copyInto(combined, iv.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decrypt(stored: String): String {
        val combined = Base64.decode(stored, Base64.NO_WRAP)
        val iv = combined.copyOfRange(0, IV_SIZE)
        val body = combined.copyOfRange(IV_SIZE, combined.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(body), Charsets.UTF_8)
    }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "notely_gemini_key"
        const val KEY_GEMINI = "gemini_api_key_cipher"
        const val KEY_AI_CONSENT = "ai_consent"
        const val KEY_GOOGLE_TOKEN = "google_access_token_cipher"
        const val KEY_GOOGLE_EXPIRY = "google_access_token_expiry"
        const val KEY_GOOGLE_EMAIL = "google_account_email"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_SIZE = 12
    }
}
