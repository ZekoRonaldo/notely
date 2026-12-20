package com.example.notely.domain

/**
 * The thirteen styles. The string id is what a note stores, so an id must never change once it has
 * been written to a database. The drawing for each one lives in ui/styles.
 */
enum class NoteStyleId(val id: String, val label: String) {
    FROSTED_GLASS("frosted_glass", "Frosted glass"),
    GLASS_DAWN("glass_dawn", "Glass dawn"),
    GLASS_VOICE("glass_voice", "Glass voice"),
    EDITORIAL_MAGAZINE("editorial_magazine", "Editorial magazine"),
    BOOK_REVIEW("book_review", "Book review"),
    AURORA_DARK("aurora_dark", "Aurora dark"),
    AURORA_RING("aurora_ring", "Aurora ring"),
    DREAM_JOURNAL("dream_journal", "Dream journal"),
    HABIT_STREAK("habit_streak", "Habit streak"),
    TERMINAL("terminal", "Terminal"),
    LOGCAT("logcat", "Logcat"),
    TICKET("ticket", "Ticket"),
    BOARDING_PASS("boarding_pass", "Boarding pass");

    companion object {
        val ids: Set<String> = entries.map { it.id }.toSet()

        fun fromId(id: String?): NoteStyleId? = entries.firstOrNull { it.id == id }

        fun fromName(name: String?): NoteStyleId? =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) }
    }
}

/** How a note gets its style when it has not been given one by hand. */
enum class StyleMode(val label: String) {
    AUTOMATIC("Automatic by category"),
    SINGLE("One style for every note");

    companion object {
        fun fromName(name: String?): StyleMode =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: AUTOMATIC
    }
}

/** How the notes list lays its cards out. */
enum class ListLayout(val label: String) {
    SINGLE("Single column"),
    TWO_COLUMN("Two columns");

    companion object {
        fun fromName(name: String?): ListLayout =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: SINGLE
    }
}
