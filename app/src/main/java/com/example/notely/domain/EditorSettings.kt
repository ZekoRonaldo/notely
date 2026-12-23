package com.example.notely.domain

/** Whether the formatting bar is always there, or only appears while text is selected. */
enum class FormattingBarMode(val label: String) {
    ALWAYS("Always"),
    ON_SELECTION("Only while a selection exists");

    companion object {
        fun fromName(name: String?): FormattingBarMode =
            entries.firstOrNull { it.name == name } ?: ALWAYS
    }
}

/** The editor's body size, as a multiplier on whatever the note's style already sets. */
enum class EditorTextSize(val label: String, val multiplier: Float) {
    SMALL("Small", 0.9f),
    NORMAL("Normal", 1f),
    LARGE("Large", 1.15f);

    companion object {
        fun fromName(name: String?): EditorTextSize =
            entries.firstOrNull { it.name == name } ?: NORMAL
    }
}
