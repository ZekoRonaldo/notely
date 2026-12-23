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
import com.example.notely.domain.ThemeMode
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

    fun setStyleMode(mode: com.example.notely.domain.StyleMode) =
        viewModelScope.launch { settingsRepository.setStyleMode(mode) }

    fun setSingleStyle(style: com.example.notely.domain.NoteStyleId) =
        viewModelScope.launch { settingsRepository.setSingleStyle(style) }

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

    /** What the repair dialog shows: the unreadable files found, and what happened once removed. */
    data class RepairState(
        val open: Boolean = false,
        val checking: Boolean = false,
        val ids: List<SyncManager.UnreadableFile> = emptyList(),
        val message: String? = null
    )

    private val _repair = MutableStateFlow(RepairState())
    val repair: StateFlow<RepairState> = _repair

    /** Looks for files in the app folder this app cannot read, before anything is deleted. */
    fun checkForRepair() = viewModelScope.launch {
        _repair.value = RepairState(open = true, checking = true)
        val (ids, error) = syncManager.unreadableFiles()
        _repair.value = RepairState(open = true, checking = false, ids = ids, message = error)
    }

    /** Deletes only the unreadable files, then syncs so the good ones come down straight away. */
    fun confirmRepair() = viewModelScope.launch {
        val (deleted, message) = syncManager.repair()
        _repair.value = RepairState(open = true, checking = false, ids = emptyList(), message = message)
        if (deleted > 0) syncManager.syncNow()
    }

    fun dismissRepair() {
        _repair.value = RepairState()
    }

    fun signOut() = viewModelScope.launch { syncManager.onSignedOut() }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    fun setTextScale(scale: Float) = viewModelScope.launch { settingsRepository.setTextScale(scale) }
    fun setLayout(layout: com.example.notely.domain.ListLayout) =
        viewModelScope.launch { settingsRepository.setLayout(layout) }
    fun setSort(sort: NoteSort) = viewModelScope.launch { settingsRepository.setSort(sort) }
    fun setModel(model: String) = viewModelScope.launch { settingsRepository.setGeminiModel(model) }

    // Settings > Editor. Each of these changes what the editor does the moment it is flipped.
    fun setFormattingBarMode(mode: com.example.notely.domain.FormattingBarMode) =
        viewModelScope.launch { settingsRepository.setFormattingBarMode(mode) }

    fun setMarkdownShortcuts(enabled: Boolean) =
        viewModelScope.launch { settingsRepository.setMarkdownShortcuts(enabled) }

    fun setAutoLinkUrls(enabled: Boolean) =
        viewModelScope.launch { settingsRepository.setAutoLinkUrls(enabled) }

    fun setEditorTextSize(size: com.example.notely.domain.EditorTextSize) =
        viewModelScope.launch { settingsRepository.setEditorTextSize(size) }

    fun setPastePlainText(enabled: Boolean) =
        viewModelScope.launch { settingsRepository.setPastePlainText(enabled) }

    fun saveGeminiKey(key: String) {
        secureKeyStore.setGeminiKey(key)
        _hasGeminiKey.value = secureKeyStore.hasGeminiKey()
    }

    fun clearGeminiKey() {
        secureKeyStore.setGeminiKey(null)
        _hasGeminiKey.value = false
    }
}
