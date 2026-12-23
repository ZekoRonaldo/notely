package com.example.notely

import com.example.notely.domain.BlockType
import com.example.notely.domain.FormattingActions
import com.example.notely.domain.RichText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Alignment, direction and line spacing, which belong to a paragraph rather than to characters. */
class ParagraphFormatTest {

    private val body = "first line\nsecond line"

    @Test
    fun alignmentAppliesToTheParagraphUnderTheCaret() {
        val after = FormattingActions.setParagraph(RichText(), body, 2, 2, align = "center")
        assertEquals(1, after.blocks.size)
        assertEquals(0, after.blocks.first().start)
        assertEquals(10, after.blocks.first().end)
        assertEquals("center", after.blocks.first().align)
    }

    @Test
    fun aSelectionAcrossTwoParagraphsFormatsBoth() {
        val after = FormattingActions.setParagraph(RichText(), body, 4, 15, align = "end")
        assertEquals(2, after.blocks.size)
        assertEquals(listOf("end", "end"), after.blocks.map { it.align })
    }

    @Test
    fun settingOneAttributeKeepsTheOthers() {
        val first = FormattingActions.setParagraph(RichText(), body, 0, 0, align = "center", lineSpacing = 1.3f)
        val second = FormattingActions.setParagraph(first, body, 0, 0, direction = "rtl")
        val block = second.blocks.first()
        assertEquals("rtl", block.direction)
        assertNull(block.align)
        assertNull(block.lineSpacing)
    }

    @Test
    fun alignmentOnAHeadingKeepsTheHeading() {
        val heading = FormattingActions.setBlock(RichText(), body, 0, 0, BlockType.HEADING_2)
        val aligned = FormattingActions.setParagraph(heading, body, 0, 0, align = "center")
        assertEquals(BlockType.HEADING_2, aligned.blocks.first().type)
        assertEquals("center", aligned.blocks.first().align)
    }

    @Test
    fun everyParagraphKeepsItsOwnDirection() {
        val first = FormattingActions.setParagraph(RichText(), body, 0, 0, direction = "ltr")
        val second = FormattingActions.setParagraph(first, body, 12, 12, direction = "rtl")
        assertEquals(listOf("ltr", "rtl"), second.blocks.sortedBy { it.start }.map { it.direction })
    }
}
