package com.example.notely.domain

/**
 * The twelve card styles. The string id is what a note stores, so an id must never change once it
 * has been written to a database. The drawing for each one lives in ui/cards/styles.
 */
enum class CardStyleId(val id: String, val label: String) {
    BOLD_PASTEL("bold_pastel", "Bold pastel"),
    DARK_LUXE("dark_luxe", "Dark luxe"),
    NEO_BRUTALIST("neo_brutalist", "Neo-brutalist"),
    PAPER_NOTE("paper_note", "Paper note"),
    TICKET("ticket", "Ticket"),
    TERMINAL("terminal", "Terminal"),
    FROSTED_GLASS("frosted_glass", "Frosted glass"),
    EDITORIAL("editorial", "Editorial"),
    AURORA_DARK("aurora_dark", "Aurora dark"),
    SWISS_MINIMAL("swiss_minimal", "Swiss minimal"),
    COVER_CARD("cover_card", "Cover card"),
    JEWEL_TONE("jewel_tone", "Jewel tones");

    companion object {
        fun fromId(id: String?): CardStyleId? = entries.firstOrNull { it.id == id }
    }
}

/** How a note gets its card style when it has not been given one by hand. */
enum class CardStyleMode(val label: String) {
    AUTOMATIC("Automatic by category"),
    MANUAL("Choose per note"),
    SINGLE("One style for every note");

    companion object {
        fun fromName(name: String?): CardStyleMode =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: AUTOMATIC
    }
}
