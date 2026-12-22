package com.example.notely

import com.example.notely.domain.BlockType
import com.example.notely.domain.InlineType
import com.example.notely.domain.MarkdownShortcuts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** Markdown-style shortcuts while typing, as rules on text, before any of it reaches the editor. */
class MarkdownShortcutsTest {

    private fun typed(before: String, after: String) =
        MarkdownShortcuts.onTyped(before, after, after.length)

    @Test
    fun hashAndSpaceMakesAHeading() {
        val applied = typed("#", "# ")
        assertNotNull(applied)
        assertEquals("the marker is consumed", "", applied!!.text)
        assertEquals(BlockType.HEADING_1, applied.block)
        assertEquals(0, applied.cursor)
    }

    @Test
    fun twoAndThreeHashesMakeTheSmallerHeadings() {
        assertEquals(BlockType.HEADING_2, typed("##", "## ")!!.block)
        assertEquals(BlockType.HEADING_3, typed("###", "### ")!!.block)
    }

    @Test
    fun dashAndStarMakeABullet() {
        assertEquals(BlockType.BULLET, typed("-", "- ")!!.block)
        assertEquals(BlockType.BULLET, typed("*", "* ")!!.block)
    }

    @Test
    fun aNumberAndDotMakesANumberedList() {
        assertEquals(BlockType.NUMBERED, typed("1.", "1. ")!!.block)
    }

    @Test
    fun angleBracketMakesAQuote() {
        assertEquals(BlockType.QUOTE, typed(">", "> ")!!.block)
    }

    @Test
    fun threeBackticksOpenACodeBlock() {
        val applied = typed("``", "```")
        assertEquals(BlockType.CODE_BLOCK, applied!!.block)
        assertEquals("", applied.text)
    }

    @Test
    fun threeDashesAndEnterMakeADivider() {
        val applied = typed("---", "---\n")
        assertEquals(BlockType.DIVIDER, applied!!.block)
        assertEquals("the dashes stay as the rule", "---\n", applied.text)
        assertEquals(0 until 3, applied.blockRange)
    }

    @Test
    fun closingAsterisksMakeBoldAndConsumeThem() {
        val applied = typed("**bold*", "**bold**")
        assertEquals(InlineType.BOLD, applied!!.inline)
        assertEquals("bold", applied.text)
        assertEquals(4, applied.cursor)
        assertEquals(0 until 4, applied.inlineRange)
    }

    @Test
    fun underscoresMakeItalic() {
        val applied = typed("_quiet", "_quiet_")
        assertEquals(InlineType.ITALIC, applied!!.inline)
        assertEquals("quiet", applied.text)
        assertEquals(0 until 5, applied.inlineRange)
    }

    @Test
    fun doubleTildesMakeStrikethrough() {
        val applied = typed("~~gone~", "~~gone~~")
        assertEquals(InlineType.STRIKE, applied!!.inline)
        assertEquals("gone", applied.text)
    }

    @Test
    fun aSingleBacktickMakesInlineCode() {
        val applied = typed("`x", "`x`")
        assertEquals(InlineType.CODE, applied!!.inline)
        assertEquals("x", applied.text)
    }

    @Test
    fun ordinaryTypingChangesNothing() {
        assertNull(typed("Hello", "Hello world"))
        assertNull(typed("", "a"))
        assertNull(typed("word ", "word t"))
    }

    @Test
    fun deletingChangesNothing() {
        assertNull(MarkdownShortcuts.onTyped("Hello world", "Hello worl", 11))
    }

    @Test
    fun aMarkerInTheMiddleOfALineIsNotAShortcut() {
        // The prefix only counts at the start of a line.
        assertNull(typed("see # ", "see # #"))
    }

    @Test
    fun aPrefixOnASecondLineStillWorks() {
        val applied = typed("first\n-", "first\n- ")
        assertNotNull(applied)
        assertEquals(BlockType.BULLET, applied!!.block)
        assertEquals("first\n", applied.text)
    }
}
