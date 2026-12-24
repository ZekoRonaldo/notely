package com.example.notely.ui.redesign

import androidx.compose.ui.graphics.Color

/**
 * The three redesign directions, as pictures only. Nothing here is wired into the app's navigation:
 * each direction is a set of composables that the render test draws so a direction can be chosen
 * before any of it is built into the shipped screens.
 */
enum class Direction(val label: String, val note: String) {
    DECK("Deck", "Full-width cards, large type, one floating action, a slide-out drawer, filled squircle icons."),
    TILES("Tiles", "A masonry grid with a hero tile, segmented tabs, settings as a grid of tiles, line glyphs in rounded squares."),
    EDITORIAL("Editorial", "Dense text, hairline rules, no cards, grouped plain settings, small monochrome glyphs, a top drawer.")
}

/** One synthetic note, for the previews. No real note text is ever used. */
data class PreviewNote(
    val title: String,
    val preview: String,
    val tag: String,
    val words: Int,
    val minutes: Int
)

/** The same four notes in every direction, so the only difference on screen is the structure. */
val previewNotes = listOf(
    PreviewNote("Roof repair", "He said Tuesday morning, and to send a photo of the ceiling first. The leak is above the window, not the door.", "Home", 24, 2),
    PreviewNote("Quarterly budget", "The three line items that moved: rent, the van, and the insurance renewal.", "Work", 41, 3),
    PreviewNote("Ideas for the shop", "A window display that changes with the season, and a card for regulars.", "Ideas", 18, 1),
    PreviewNote("Call the dentist", "Thursday after four, ask about the crown.", "Health", 9, 1)
)

/** The ink each direction draws with, so a direction is recognisable at a glance. */
object DirectionColours {
    val deckPage = Color(0xFFF6F1E7)
    val deckCard = Color(0xFFFFFFFF)
    val deckInk = Color(0xFF14110C)
    val deckAccent = Color(0xFF2F5D45)

    val tilesPage = Color(0xFFF1F4F9)
    val tilesTile = Color(0xFFFFFFFF)
    val tilesInk = Color(0xFF0F1620)
    val tilesAccent = Color(0xFF1F4E8C)

    val editorialPage = Color(0xFFFBFAF7)
    val editorialInk = Color(0xFF14140F)
    val editorialRule = Color(0xFFD9D5C9)
    val editorialAccent = Color(0xFF8A2F2F)
}
