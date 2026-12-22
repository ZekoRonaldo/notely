package com.example.notely

import com.example.notely.ui.editor.RichTextStyle
import com.example.notely.ui.styles.Ink
import com.example.notely.ui.styles.StyleCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The palette every style hands to the formatting tools. The spec sets a floor: text colours are at
 * least 4.5:1 against the page they are drawn on, in every style, and highlights keep the text under
 * them readable.
 */
class RichTextPaletteTest {

    @Test
    fun everyStyleHasTheWholePalette() {
        StyleCatalog.all.forEach { tokens ->
            val palette = RichTextStyle.paletteFor(tokens)
            assertEquals(tokens.id, RichTextStyle.TEXT_KEYS.toSet(), palette.text.keys)
            assertEquals(tokens.id, RichTextStyle.HIGHLIGHT_KEYS.toSet(), palette.highlight.keys)
        }
    }

    @Test
    fun everyTextColourClearsTheContrastFloor() {
        val failures = mutableListOf<String>()
        StyleCatalog.all.forEach { tokens ->
            val palette = RichTextStyle.paletteFor(tokens)
            palette.text.forEach { (key, colour) ->
                val ratio = Ink.contrastRatio(Ink.argb(colour), Ink.argb(tokens.base))
                if (ratio < 4.5) failures.add("${tokens.id}/$key = ${"%.2f".format(ratio)}")
            }
        }
        assertTrue("below 4.5:1: $failures", failures.isEmpty())
    }

    @Test
    fun highlightsAreAWashOnDarkPagesAndSoftOnLightOnes() {
        StyleCatalog.all.forEach { tokens ->
            val palette = RichTextStyle.paletteFor(tokens)
            val dark = RichTextStyle.isDark(tokens.base)
            palette.highlight.forEach { (key, colour) ->
                if (dark) {
                    assertEquals("${tokens.id}/$key", 0.35f, colour.alpha, 0.001f)
                } else {
                    assertEquals("${tokens.id}/$key is a solid fill", 1f, colour.alpha, 0.001f)
                }
            }
        }
    }
}
