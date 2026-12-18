package com.example.notely.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.notely.domain.AppSettings
import com.example.notely.domain.NoteSort
import com.example.notely.domain.NoteStyle
import com.example.notely.domain.ThemeMode
import com.example.notely.domain.ThemePreset
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class SettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {

    private object Keys {
        val themeMode = stringPreferencesKey("theme_mode")
        val preset = stringPreferencesKey("theme_preset")
        val dynamicColor = booleanPreferencesKey("dynamic_color")
        val textScale = floatPreferencesKey("text_scale")
        val gridView = booleanPreferencesKey("grid_view")
        val sort = stringPreferencesKey("sort")
        val defaultStyle = stringPreferencesKey("default_note_style")
        val model = stringPreferencesKey("gemini_model")
    }

    val settings: Flow<AppSettings> = dataStore.data.map { prefs ->
        AppSettings(
            themeMode = prefs[Keys.themeMode]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
            preset = ThemePreset.fromName(prefs[Keys.preset]),
            dynamicColor = prefs[Keys.dynamicColor] ?: false,
            textScale = prefs[Keys.textScale] ?: 1f,
            gridView = prefs[Keys.gridView] ?: true,
            sort = prefs[Keys.sort]?.let { runCatching { NoteSort.valueOf(it) }.getOrNull() } ?: NoteSort.UPDATED,
            defaultStyle = prefs[Keys.defaultStyle]?.let { runCatching { NoteStyle.valueOf(it) }.getOrNull() }
                ?: NoteStyle.CLASSIC,
            geminiModel = prefs[Keys.model] ?: DEFAULT_GEMINI_MODEL
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) = dataStore.edit { it[Keys.themeMode] = mode.name }
    suspend fun setPreset(preset: ThemePreset) = dataStore.edit { it[Keys.preset] = preset.name }
    suspend fun setDynamicColor(enabled: Boolean) = dataStore.edit { it[Keys.dynamicColor] = enabled }
    suspend fun setTextScale(scale: Float) = dataStore.edit { it[Keys.textScale] = scale }
    suspend fun setGridView(grid: Boolean) = dataStore.edit { it[Keys.gridView] = grid }
    suspend fun setSort(sort: NoteSort) = dataStore.edit { it[Keys.sort] = sort.name }
    suspend fun setDefaultStyle(style: NoteStyle) = dataStore.edit { it[Keys.defaultStyle] = style.name }
    suspend fun setGeminiModel(model: String) = dataStore.edit { it[Keys.model] = model.trim() }

    companion object {
        /** Verified against the Gemini API model list in Google's docs on 2026-12-18. */
        const val DEFAULT_GEMINI_MODEL = "gemini-4-neon"
    }
}
