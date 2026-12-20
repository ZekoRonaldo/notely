package com.example.notely

import com.example.notely.domain.NoteStyleId
import com.example.notely.domain.StyleMapping
import com.example.notely.domain.StyleMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The automatic mapping from section 3.3 of the spec: a note's category or tag picks its style, an
 * audio attachment claims the voice style, and everything else is decided by the note id so it never
 * changes between two draws.
 */
class StyleMappingTest {

    @Test
    fun englishCategoriesPickTheirStyle() {
        assertEquals(NoteStyleId.FROSTED_GLASS, StyleMapping.automatic(listOf("Travel"), false, "a"))
        assertEquals(NoteStyleId.GLASS_DAWN, StyleMapping.automatic(listOf("Daily plan"), false, "a"))
        assertEquals(NoteStyleId.EDITORIAL_MAGAZINE, StyleMapping.automatic(listOf("Essays"), false, "a"))
        assertEquals(NoteStyleId.BOOK_REVIEW, StyleMapping.automatic(listOf("Reading"), false, "a"))
        assertEquals(NoteStyleId.AURORA_DARK, StyleMapping.automatic(listOf("Work"), false, "a"))
        assertEquals(NoteStyleId.AURORA_RING, StyleMapping.automatic(listOf("Goals"), false, "a"))
        assertEquals(NoteStyleId.DREAM_JOURNAL, StyleMapping.automatic(listOf("Dreams"), false, "a"))
        assertEquals(NoteStyleId.HABIT_STREAK, StyleMapping.automatic(listOf("Habits"), false, "a"))
        assertEquals(NoteStyleId.TERMINAL, StyleMapping.automatic(listOf("Code"), false, "a"))
        assertEquals(NoteStyleId.LOGCAT, StyleMapping.automatic(listOf("Debug"), false, "a"))
        assertEquals(NoteStyleId.TICKET, StyleMapping.automatic(listOf("Reminders"), false, "a"))
        assertEquals(NoteStyleId.BOARDING_PASS, StyleMapping.automatic(listOf("Flights"), false, "a"))
    }

    @Test
    fun arabicCategoriesPickTheSameStyles() {
        assertEquals(NoteStyleId.FROSTED_GLASS, StyleMapping.automatic(listOf("سفر"), false, "a"))
        assertEquals(NoteStyleId.DREAM_JOURNAL, StyleMapping.automatic(listOf("أحلام"), false, "a"))
        assertEquals(NoteStyleId.TERMINAL, StyleMapping.automatic(listOf("برمجة"), false, "a"))
    }

    @Test
    fun audioClaimsTheVoiceStyleBeforeAnyCategory() {
        assertEquals(NoteStyleId.GLASS_VOICE, StyleMapping.automatic(listOf("Travel"), true, "a"))
    }

    @Test
    fun theFallbackIsStableForTheSameNote() {
        val first = StyleMapping.automatic(emptyList(), false, "note-42")
        repeat(5) { assertEquals(first, StyleMapping.automatic(emptyList(), false, "note-42")) }
    }

    @Test
    fun theFallbackSpreadsOverAllThirteen() {
        val seen = (1..400).map { StyleMapping.fallbackFor("note-$it") }.toSet()
        assertEquals(NoteStyleId.entries.size, seen.size)
    }

    @Test
    fun aStoredStyleAlwaysWins() {
        assertEquals(
            NoteStyleId.LOGCAT,
            StyleMapping.resolve("logcat", listOf("Travel"), false, "a", StyleMode.AUTOMATIC, NoteStyleId.TICKET)
        )
    }

    @Test
    fun singleModeIgnoresTheCategory() {
        assertEquals(
            NoteStyleId.TICKET,
            StyleMapping.resolve(null, listOf("Travel"), false, "a", StyleMode.SINGLE, NoteStyleId.TICKET)
        )
    }

    @Test
    fun anIdFromTheOldBuildIsTreatedAsNull() {
        assertEquals(
            NoteStyleId.FROSTED_GLASS,
            StyleMapping.resolve("bold_pastel", listOf("Travel"), false, "a", StyleMode.AUTOMATIC, NoteStyleId.TICKET)
        )
    }

    @Test
    fun everyStoredIdResolvesToItself() {
        NoteStyleId.entries.forEach { id ->
            assertEquals(id, StyleMapping.resolve(id.id, emptyList(), false, "a", StyleMode.AUTOMATIC, NoteStyleId.TICKET))
        }
        assertTrue(NoteStyleId.ids.size == 13)
    }
}
