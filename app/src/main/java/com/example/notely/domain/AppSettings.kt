package com.example.notely.domain

/** Light, dark, or whatever the phone is set to. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/**
 * Everything the settings screen can change. There is one accent pair and one background pair for
 * the whole app; the thirteen note styles carry their own fixed identity inside them.
 */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val textScale: Float = 1f,
    val sort: NoteSort = NoteSort.UPDATED,
    val layout: ListLayout = ListLayout.SINGLE,
    val styleMode: StyleMode = StyleMode.AUTOMATIC,
    val singleStyle: NoteStyleId = NoteStyleId.FROSTED_GLASS,
    val geminiModel: String = "gemini-4-neon",
    // Settings > Editor. Every one of these changes what the editor does; none is decoration.
    val formattingBarMode: FormattingBarMode = FormattingBarMode.ALWAYS,
    val markdownShortcuts: Boolean = true,
    val autoLinkUrls: Boolean = true,
    val editorTextSize: EditorTextSize = EditorTextSize.NORMAL,
    val pastePlainText: Boolean = false
)
