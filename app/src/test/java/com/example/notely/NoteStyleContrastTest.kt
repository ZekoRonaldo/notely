package com.example.notely

import com.example.notely.domain.NoteAppearance
import com.example.notely.domain.NoteColor
import com.example.notely.domain.NoteStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The spec asks for readable text on every card, and a style can now invert the text, so this
 * walks every style against every colour in both light and dark and checks the WCAG contrast of
 * each piece of text against whatever is actually behind it.
 */
class NoteStyleContrastTest {

    private val minimum = 4.5

    @Test
    fun everyStyleAndColourKeepsTextReadable() {
        val failures = mutableListOf<String>()
        for (style in NoteStyle.entries) {
            for (color in NoteColor.entries) {
                for (dark in listOf(false, true)) {
                    val look = NoteAppearance.surface(style, color, dark)
                    val background = look.fill ?: NoteAppearance.page(dark)
                    val where = "$style on $color (dark=$dark)"
                    listOf("title" to look.title, "body" to look.body, "meta" to look.meta).forEach { (part, ink) ->
                        val ratio = NoteAppearance.contrastRatio(ink, background)
                        if (ratio < minimum) {
                            failures += "$where: $part is ${"%.2f".format(ratio)}:1"
                        }
                    }
                }
            }
        }
        assertTrue("Unreadable combinations:\n" + failures.joinToString("\n"), failures.isEmpty())
    }

    @Test
    fun filledStyleFlipsTheInkWithTheColour() {
        val pale = NoteAppearance.surface(NoteStyle.FILLED, NoteColor.LEMON, dark = false)
        assertEquals(NoteAppearance.INK_ON_LIGHT, pale.title)

        val deep = NoteAppearance.surface(NoteStyle.FILLED, NoteColor.LEMON, dark = true)
        assertEquals(NoteAppearance.INK_ON_DARK, deep.title)
    }

    @Test
    fun outlineDrawsABorderAndNoFillAndMinimalDrawsNeither() {
        val outline = NoteAppearance.surface(NoteStyle.OUTLINE, NoteColor.SAGE, dark = false)
        assertNull(outline.fill)
        assertNotNull(outline.border)

        val minimal = NoteAppearance.surface(NoteStyle.MINIMAL, NoteColor.SAGE, dark = false)
        assertNull(minimal.fill)
        assertNull(minimal.border)
    }

    @Test
    fun paperIsSofterThanTheFlatCardButStillItsColoursOwn() {
        val classic = NoteAppearance.surface(NoteStyle.CLASSIC, NoteColor.SKY, dark = false)
        val paper = NoteAppearance.surface(NoteStyle.PAPER, NoteColor.SKY, dark = false)
        assertTrue(classic.fill != null && paper.fill != null)
        assertTrue("paper should differ from the flat card", classic.fill != paper.fill)
    }

    @Test
    fun contrastRatioMatchesKnownValues() {
        assertEquals(21.0, NoteAppearance.contrastRatio(0xFFFFFFFF, 0xFF000000), 0.01)
        assertEquals(1.0, NoteAppearance.contrastRatio(0xFF777777, 0xFF777777), 0.001)
    }

    @Test
    fun blendingKeepsTheColourOpaque() {
        val blended = NoteAppearance.blend(0xFF102030, 0xFFFFFFFF, 0.5)
        assertEquals(0xFF000000L, blended and 0xFF000000L)
    }
}
