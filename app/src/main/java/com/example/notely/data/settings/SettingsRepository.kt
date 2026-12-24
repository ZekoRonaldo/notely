package com.example.notely.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.notely.domain.AppSettings
import com.example.notely.domain.EditorTextSize
import com.example.notely.domain.FormattingBarMode
import com.example.notely.domain.ListLayout
import com.example.notely.domain.NoteSort
import com.example.notely.domain.NoteStyleId
import com.example.notely.domain.StyleMode
import com.example.notely.domain.ThemeMode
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
        val textScale = floatPreferencesKey("text_scale")
        val sort = stringPreferencesKey("sort")
        val layout = stringPreferencesKey("list_layout")
        val styleMode = stringPreferencesKey("style_mode")
        val singleStyle = stringPreferencesKey("single_style")
        val model = stringPreferencesKey("gemini_model")
        val formattingBarMode = stringPreferencesKey("editor_formatting_bar")
        val markdownShortcuts = booleanPreferencesKey("editor_markdown_shortcuts")
        val autoLinkUrls = booleanPreferencesKey("editor_auto_link")
        val editorTextSize = stringPreferencesKey("editor_text_size")
        val pastePlainText = booleanPreferencesKey("editor_paste_plain")
        val editorChecklist = booleanPreferencesKey("editor_show_checklist")
        val editorLabels = booleanPreferencesKey("editor_show_labels")
    }

    val settings: Flow<AppSettings> = dataStore.data.map { prefs ->
        AppSettings(
            themeMode = prefs[Keys.themeMode]
                ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            textScale = prefs[Keys.textScale] ?: 1f,
            sort = prefs[Keys.sort]?.let { runCatching { NoteSort.valueOf(it) }.getOrNull() }
                ?: NoteSort.UPDATED,
            layout = ListLayout.fromName(prefs[Keys.layout]),
            styleMode = StyleMode.fromName(prefs[Keys.styleMode]),
            singleStyle = NoteStyleId.fromName(prefs[Keys.singleStyle]) ?: NoteStyleId.FROSTED_GLASS,
            geminiModel = prefs[Keys.model] ?: DEFAULT_GEMINI_MODEL,
            formattingBarMode = FormattingBarMode.fromName(prefs[Keys.formattingBarMode]),
            markdownShortcuts = prefs[Keys.markdownShortcuts] ?: true,
            autoLinkUrls = prefs[Keys.autoLinkUrls] ?: true,
            editorTextSize = EditorTextSize.fromName(prefs[Keys.editorTextSize]),
            pastePlainText = prefs[Keys.pastePlainText] ?: false,
            editorChecklist = prefs[Keys.editorChecklist] ?: false,
            editorLabels = prefs[Keys.editorLabels] ?: false
        )
    }

    suspend fun setEditorChecklist(show: Boolean) = dataStore.edit { it[Keys.editorChecklist] = show }

    suspend fun setEditorLabels(show: Boolean) = dataStore.edit { it[Keys.editorLabels] = show }

    suspend fun setThemeMode(mode: ThemeMode) = dataStore.edit { it[Keys.themeMode] = mode.name }
    suspend fun setTextScale(scale: Float) = dataStore.edit { it[Keys.textScale] = scale }
    suspend fun setSort(sort: NoteSort) = dataStore.edit { it[Keys.sort] = sort.name }
    suspend fun setLayout(layout: ListLayout) = dataStore.edit { it[Keys.layout] = layout.name }
    suspend fun setStyleMode(mode: StyleMode) = dataStore.edit { it[Keys.styleMode] = mode.name }
    suspend fun setSingleStyle(style: NoteStyleId) = dataStore.edit { it[Keys.singleStyle] = style.name }
    suspend fun setGeminiModel(model: String) = dataStore.edit { it[Keys.model] = model.trim() }

    suspend fun setFormattingBarMode(mode: FormattingBarMode) =
        dataStore.edit { it[Keys.formattingBarMode] = mode.name }

    suspend fun setMarkdownShortcuts(enabled: Boolean) =
        dataStore.edit { it[Keys.markdownShortcuts] = enabled }

    suspend fun setAutoLinkUrls(enabled: Boolean) =
        dataStore.edit { it[Keys.autoLinkUrls] = enabled }

    suspend fun setEditorTextSize(size: EditorTextSize) =
        dataStore.edit { it[Keys.editorTextSize] = size.name }

    suspend fun setPastePlainText(enabled: Boolean) =
        dataStore.edit { it[Keys.pastePlainText] = enabled }

    companion object {
        /** Verified against the Gemini API model list in Google's docs on 2026-12-18. */
        const val DEFAULT_GEMINI_MODEL = "gemini-4-neon"
    }
}
