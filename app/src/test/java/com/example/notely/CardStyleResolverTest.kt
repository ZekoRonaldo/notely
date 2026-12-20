package com.example.notely

import com.example.notely.domain.CardStyleId
import com.example.notely.domain.CardStyleMode
import com.example.notely.ui.cards.CardStyleResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The assignment rules from the spec, as ordinary code: no Compose, no Android, no database. */
class CardStyleResolverTest {

    private fun automatic(id: String = "note-1", labels: List<String> = emptyList(), locked: Boolean = false, colour: Boolean = false) =
        CardStyleResolver.automatic(id = id, labels = labels, locked = locked, hasColour = colour)

    @Test
    fun eachCategoryWordPicksItsStyle() {
        assertEquals(CardStyleId.BOLD_PASTEL, automatic(labels = listOf("Ideas")))
        assertEquals(CardStyleId.DARK_LUXE, automatic(labels = listOf("Private")))
        assertEquals(CardStyleId.NEO_BRUTALIST, automatic(labels = listOf("Work")))
        assertEquals(CardStyleId.PAPER_NOTE, automatic(labels = listOf("Quick notes")))
        assertEquals(CardStyleId.TICKET, automatic(labels = listOf("Reminders")))
        assertEquals(CardStyleId.TERMINAL, automatic(labels = listOf("Code")))
        assertEquals(CardStyleId.FROSTED_GLASS, automatic(labels = listOf("Travel")))
        assertEquals(CardStyleId.EDITORIAL, automatic(labels = listOf("Writing")))
        assertEquals(CardStyleId.AURORA_DARK, automatic(labels = listOf("Focus")))
        assertEquals(CardStyleId.SWISS_MINIMAL, automatic(labels = listOf("Deadline")))
        assertEquals(CardStyleId.COVER_CARD, automatic(labels = listOf("Collections")))
    }

    @Test
    fun aLabelIsMatchedWhateverItsCase() {
        assertEquals(CardStyleId.TERMINAL, automatic(labels = listOf("CODE")))
        assertEquals(CardStyleId.EDITORIAL, automatic(labels = listOf("  journal ")))
    }

    @Test
    fun aLabelThatSaysNothingFallsBackToTheNoteItself() {
        val first = automatic(id = "abc", labels = listOf("misc"))
        val second = automatic(id = "abc", labels = listOf("misc"))
        assertEquals("the same note must never change style", first, second)
    }

    @Test
    fun aLockedNoteIsDarkLuxe() {
        assertEquals(CardStyleId.DARK_LUXE, automatic(labels = listOf("Work"), locked = true))
    }

    @Test
    fun aNoteWithItsOwnColourGetsAJewelTone() {
        assertEquals(CardStyleId.JEWEL_TONE, automatic(colour = true))
    }

    @Test
    fun aCategoryBeatsTheColour() {
        assertEquals(CardStyleId.TERMINAL, automatic(labels = listOf("Code"), colour = true))
    }

    @Test
    fun theFallbackSpreadsNotesAcrossTheStyles() {
        val styles = (1..60).map { automatic(id = "note-$it") }.toSet()
        assertTrue("a list of notes should not all look the same", styles.size > 6)
    }

    @Test
    fun aStyleChosenByHandWinsInAutomaticMode() {
        val picked = CardStyleResolver.resolve(
            id = "note-1",
            labels = listOf("Work"),
            locked = false,
            hasColour = false,
            manual = CardStyleId.EDITORIAL,
            mode = CardStyleMode.AUTOMATIC,
            single = CardStyleId.BOLD_PASTEL
        )
        assertEquals(CardStyleId.EDITORIAL, picked)
    }

    @Test
    fun singleStyleModeIgnoresEverythingElse() {
        val picked = CardStyleResolver.resolve(
            id = "note-1",
            labels = listOf("Code"),
            locked = true,
            hasColour = true,
            manual = CardStyleId.EDITORIAL,
            mode = CardStyleMode.SINGLE,
            single = CardStyleId.SWISS_MINIMAL
        )
        assertEquals(CardStyleId.SWISS_MINIMAL, picked)
    }

    @Test
    fun manualModeWithoutAPickBehavesLikeAutomatic() {
        val picked = CardStyleResolver.resolve(
            id = "note-1",
            labels = listOf("Travel"),
            locked = false,
            hasColour = false,
            manual = null,
            mode = CardStyleMode.MANUAL,
            single = CardStyleId.BOLD_PASTEL
        )
        assertEquals(CardStyleId.FROSTED_GLASS, picked)
    }

    @Test
    fun everyStoredIdStillResolves() {
        CardStyleId.entries.forEach { id ->
            assertNotNull("a stored id must keep working forever", CardStyleId.fromId(id.id))
        }
        assertNull(CardStyleId.fromId("not_a_style"))
    }
}
