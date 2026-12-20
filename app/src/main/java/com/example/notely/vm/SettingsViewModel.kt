package com.example.notely.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.app.Activity
import android.content.Intent
import android.content.IntentSender
import com.example.notely.BuildConfig
import com.example.notely.data.settings.SettingsRepository
import com.example.notely.domain.AppSettings
import com.example.notely.domain.NoteSort
import com.example.notely.domain.NoteStyle
import com.example.notely.domain.ThemeMode
import com.example.notely.domain.ThemePreset
import com.example.notely.sync.SyncManager
import com.example.notely.sync.auth.GoogleAuthManager
import com.example.notely.sync.auth.SignInResult
import com.example.notely.util.SecureKeyStore
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val secureKeyStore: SecureKeyStore,
    private val syncManager: SyncManager,
    private val googleAuth: GoogleAuthManager
) : ViewModel() {

    fun setCardStyleMode(mode: com.example.notely.domain.CardStyleMode) =
        viewModelScope.launch { settingsRepository.setCardStyleMode(mode) }

    fun setSingleCardStyle(style: com.example.notely.domain.CardStyleId) =
        viewModelScope.launch { settingsRepository.setSingleCardStyle(style) }

    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    private val _hasGeminiKey = MutableStateFlow(secureKeyStore.hasGeminiKey())
    val hasGeminiKey: StateFlow<Boolean> = _hasGeminiKey

    /** Empty until the OAuth web client id is in local.properties and the app is rebuilt. */
    val syncConfigured: Boolean get() = BuildConfig.WEB_CLIENT_ID.isNotBlank()

    val syncState: StateFlow<SyncManager.UiState> = syncManager.state

    private val _signInError = MutableStateFlow<String?>(null)
    val signInError: StateFlow<String?> = _signInError

    init {
        viewModelScope.launch { syncManager.refresh() }
    }

    /** Interactive sign-in: Credential Manager picks the account, then Google asks for the Drive scope. */
    fun signIn(activity: Activity, onConsent: (IntentSender) -> Unit) = viewModelScope.launch {
        _signInError.value = null
        when (val result = googleAuth.signIn(activity)) {
            is SignInResult.SignedIn -> syncManager.onSignedIn(result.email)
            is SignInResult.NeedsConsent -> onConsent(result.intent)
            is SignInResult.Failed -> _signInError.value = result.message
            SignInResult.Cancelled -> Unit
            SignInResult.NotConfigured -> _signInError.value = SyncManager.NOT_CONFIGURED_MESSAGE
        }
    }

    /** The result of the consent screen the sign-in asked for. */
    fun completeConsent(data: Intent?) = viewModelScope.launch {
        when (val result = googleAuth.completeConsent(data)) {
            is SignInResult.SignedIn -> syncManager.onSignedIn(result.email)
            is SignInResult.Failed -> _signInError.value = result.message
            is SignInResult.NeedsConsent -> _signInError.value = "Google asked for consent again; try once more."
            SignInResult.Cancelled -> Unit
            SignInResult.NotConfigured -> _signInError.value = SyncManager.NOT_CONFIGURED_MESSAGE
        }
    }

    fun syncNow() = viewModelScope.launch { syncManager.syncNow() }

    fun signOut() = viewModelScope.launch { syncManager.onSignedOut() }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    fun setPreset(preset: ThemePreset) = viewModelScope.launch { settingsRepository.setPreset(preset) }
    fun setDynamicColor(enabled: Boolean) = viewModelScope.launch { settingsRepository.setDynamicColor(enabled) }
    fun setTextScale(scale: Float) = viewModelScope.launch { settingsRepository.setTextScale(scale) }
    fun setGridView(grid: Boolean) = viewModelScope.launch { settingsRepository.setGridView(grid) }
    fun setSort(sort: NoteSort) = viewModelScope.launch { settingsRepository.setSort(sort) }
    fun setDefaultStyle(style: NoteStyle) = viewModelScope.launch { settingsRepository.setDefaultStyle(style) }
    fun setModel(model: String) = viewModelScope.launch { settingsRepository.setGeminiModel(model) }

    fun saveGeminiKey(key: String) {
        secureKeyStore.setGeminiKey(key)
        _hasGeminiKey.value = secureKeyStore.hasGeminiKey()
    }

    fun clearGeminiKey() {
        secureKeyStore.setGeminiKey(null)
        _hasGeminiKey.value = false
    }
}
