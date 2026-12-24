package com.example.notely

import com.example.notely.domain.AppSettings
import com.example.notely.domain.NoteStyleId
import com.example.notely.ui.styles.StyleCatalog
import com.example.notely.ui.styles.StyleCards
import com.example.notely.ui.theme.ChromaticDark
import com.example.notely.ui.theme.ChromaticLight
import com.example.notely.ai.AiError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The plain style, the two editor toggles, and the busy answer from the model. */
class PlainStyleTest {

    @Test
    fun thePlainStyleExistsInTheCatalogueAndHasACard() {
        val tokens = StyleCatalog.byId("plain")
        assertNotNull(tokens)
        assertEquals("Plain", tokens!!.label)
        assertNotNull(StyleCards.forId("plain"))
        assertEquals("plain", StyleCards.forId("plain").id)
    }

    @Test
    fun thePlainStyleHasFiveColoursOfItsOwn() {
        assertEquals(5, StyleCatalog.plainTints.size)
        val accents = (0..4).map { StyleCatalog.plainTinted(it).acc }.toSet()
        assertEquals(5, accents.size)
    }

    @Test
    fun everyColourIndexIsSafe() {
        assertEquals(StyleCatalog.plainTinted(0).acc, StyleCatalog.plainTinted(-3).acc)
        assertEquals(StyleCatalog.plainTinted(4).acc, StyleCatalog.plainTinted(99).acc)
    }

    @Test
    fun thePlainStyleIsAKnownNoteStyle() {
        assertNotNull(NoteStyleId.fromId("plain"))
        assertEquals("Plain", NoteStyleId.fromId("plain")!!.label)
    }

    @Test
    fun theEditorSectionsAreOffUntilTurnedOn() {
        val settings = AppSettings()
        assertTrue(!settings.editorChecklist)
        assertTrue(!settings.editorLabels)
    }

    @Test
    fun aBusyModelSaysSoAndAsksForARetry() {
        val message = AiError.Busy().message.orEmpty()
        assertTrue(message.contains("busy"))
        assertTrue(message.contains("untouched"))
        assertTrue(message.contains("Try again"))
    }

    @Test
    fun theTwoThemesAreDistinctAndBothDesigned() {
        // The old candidate looks are gone; the app has one look in two themes, and the dark one is
        // its own design rather than the light one inverted.
        assertTrue(ChromaticLight.pageTop != ChromaticDark.pageTop)
        assertTrue(ChromaticLight.ink != ChromaticDark.ink)
        assertTrue(ChromaticLight.accent != ChromaticDark.accent)
        assertTrue(ChromaticLight.glass != ChromaticDark.glass)
    }
}
