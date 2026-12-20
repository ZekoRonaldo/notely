package com.example.notely.domain

enum class ThemeMode { SYSTEM, LIGHT, DARK, AMOLED }

/** Six selectable accent palettes, plus Material You dynamic colour when the ROM supports it. */
enum class ThemePreset(val label: String) {
    OCEAN("Ocean"),
    SUNSET("Sunset"),
    FOREST("Forest"),
    GRAPE("Grape"),
    CANDY("Candy"),
    MONO("Mono");

    companion object {
        fun fromName(name: String?): ThemePreset =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: OCEAN
    }
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val preset: ThemePreset = ThemePreset.OCEAN,
    val dynamicColor: Boolean = false,
    val textScale: Float = 1f,
    val gridView: Boolean = true,
    val sort: NoteSort = NoteSort.UPDATED,
    val defaultStyle: NoteStyle = NoteStyle.CLASSIC,
    val cardStyleMode: CardStyleMode = CardStyleMode.AUTOMATIC,
    val singleCardStyle: CardStyleId = CardStyleId.BOLD_PASTEL,
    val geminiModel: String = "gemini-4-neon"
)
