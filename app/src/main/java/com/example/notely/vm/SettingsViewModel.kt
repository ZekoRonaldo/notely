package com.example.notely.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.notely.BuildConfig
import com.example.notely.data.settings.SettingsRepository
import com.example.notely.domain.AppSettings
import com.example.notely.domain.NoteSort
import com.example.notely.domain.NoteStyle
import com.example.notely.domain.ThemeMode
import com.example.notely.domain.ThemePreset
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
    private val secureKeyStore: SecureKeyStore
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    private val _hasGeminiKey = MutableStateFlow(secureKeyStore.hasGeminiKey())
    val hasGeminiKey: StateFlow<Boolean> = _hasGeminiKey

    /** Empty until he adds the OAuth web client id to local.properties and rebuilds. */
    val syncConfigured: Boolean get() = BuildConfig.WEB_CLIENT_ID.isNotBlank()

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
