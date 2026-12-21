package com.example.notely

import com.example.notely.domain.BlockSpan
import com.example.notely.domain.BlockType
import com.example.notely.domain.FormattingActions
import com.example.notely.domain.InlineSpan
import com.example.notely.domain.InlineType
import com.example.notely.domain.RichText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The toolbar's commands, on their own: toggles, mixed selections, blocks, paragraphs. */
class FormattingActionsTest {

    private val body = "first line\nsecond line\nthird line"

    @Test
    fun paragraphsAreFoundFromAnyOffset() {
        assertEquals(0 until 10, FormattingActions.paragraphBounds(body, 4))
        assertEquals(11 until 22, FormattingActions.paragraphBounds(body, 15))
        assertEquals(23 until 33, FormattingActions.paragraphBounds(body, 33))
    }

    @Test
    fun aSelectionAcrossLinesCoversEveryParagraph() {
        val covered = FormattingActions.paragraphsCovered(body, 5, 20)
        assertEquals(listOf(0 until 10, 11 until 22), covered)
    }

    @Test
    fun togglingBoldOnASelectionAddsIt() {
        val after = FormattingActions.toggleInline(RichText(), body.length, 0, 5, InlineType.BOLD)
        assertEquals(listOf(InlineSpan(0, 5, InlineType.BOLD)), after.inline)
    }

    @Test
    fun togglingBoldTwiceRemovesIt() {
        val once = FormattingActions.toggleInline(RichText(), body.length, 0, 5, InlineType.BOLD)
        val twice = FormattingActions.toggleInline(once, body.length, 0, 5, InlineType.BOLD)
        assertTrue(twice.inline.isEmpty())
    }

    @Test
    fun aMixedSelectionBecomesFullyFormattedOnTheFirstTap() {
        val partial = RichText(listOf(InlineSpan(0, 2, InlineType.BOLD)))
        val after = FormattingActions.toggleInline(partial, body.length, 0, 5, InlineType.BOLD)
        assertEquals(listOf(InlineSpan(0, 5, InlineType.BOLD)), after.inline)
    }

    @Test
    fun togglingOffInsideABiggerSpanSplitsIt() {
        val rich = RichText(listOf(InlineSpan(0, 10, InlineType.BOLD)))
        val after = FormattingActions.toggleInline(rich, body.length, 3, 6, InlineType.BOLD)
        assertEquals(listOf(InlineSpan(0, 3, InlineType.BOLD), InlineSpan(6, 10, InlineType.BOLD)), after.inline)
    }

    @Test
    fun aHighlightCarriesItsPaletteKey() {
        val after = FormattingActions.toggleInline(RichText(), body.length, 2, 8, InlineType.HIGHLIGHT, "yellow")
        assertEquals(listOf(InlineSpan(2, 8, InlineType.HIGHLIGHT, "yellow")), after.inline)
        assertFalse(FormattingActions.isApplied(after, 2, 8, InlineType.HIGHLIGHT, "green"))
        assertTrue(FormattingActions.isApplied(after, 2, 8, InlineType.HIGHLIGHT, "yellow"))
    }

    @Test
    fun aPartlyFormattedRangeReadsAsMixed() {
        val rich = RichText(listOf(InlineSpan(0, 2, InlineType.ITALIC)))
        assertTrue(FormattingActions.isMixed(rich, 0, 5, InlineType.ITALIC))
        assertFalse(FormattingActions.isMixed(rich, 0, 2, InlineType.ITALIC))
        assertTrue(FormattingActions.isApplied(rich, 0, 2, InlineType.ITALIC))
    }

    @Test
    fun clearFormattingKeepsTheParagraphFormat() {
        val rich = RichText(
            inline = listOf(InlineSpan(0, 5, InlineType.BOLD), InlineSpan(0, 5, InlineType.FOREGROUND, "red")),
            blocks = listOf(BlockSpan(0, 10, BlockType.HEADING_1))
        )
        val after = FormattingActions.clearInline(rich, body.length, 0, 5)
        assertTrue(after.inline.isEmpty())
        assertEquals(listOf(BlockType.HEADING_1), after.blocks.map { it.type })
    }

    @Test
    fun aListButtonConvertsEverySelectedParagraph() {
        val after = FormattingActions.setBlock(RichText(), body, 0, 20, BlockType.BULLET)
        assertEquals(
            listOf(BlockSpan(0, 10, BlockType.BULLET), BlockSpan(11, 22, BlockType.BULLET)),
            after.blocks
        )
    }

    @Test
    fun theSameListButtonAgainReturnsToParagraphs() {
        val once = FormattingActions.setBlock(RichText(), body, 0, 10, BlockType.BULLET)
        val twice = FormattingActions.setBlock(once, body, 0, 10, BlockType.BULLET)
        assertEquals(listOf(BlockType.PARAGRAPH), twice.blocks.map { it.type })
    }

    @Test
    fun aHeadingReplacesTheListOnThatParagraph() {
        val list = FormattingActions.setBlock(RichText(), body, 0, 10, BlockType.BULLET)
        val heading = FormattingActions.setBlock(list, body, 0, 10, BlockType.HEADING_2)
        assertEquals(listOf(BlockSpan(0, 10, BlockType.HEADING_2)), heading.blocks)
    }

    @Test
    fun indentingNumbersTheLevel() {
        val after = FormattingActions.setBlock(RichText(), body, 0, 10, BlockType.NUMBERED, level = 2)
        assertEquals(2, after.blocks.single().level)
    }

    @Test
    fun alignmentAppliesToTheTouchedParagraphOnly() {
        val after = FormattingActions.setParagraphAttribute(RichText(), body, 12, 14, align = "center")
        val block = after.blocks.single()
        assertEquals(11, block.start)
        assertEquals("center", block.align)
    }
}
