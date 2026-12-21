package com.example.notely

import com.example.notely.domain.BlockSpan
import com.example.notely.domain.BlockType
import com.example.notely.domain.InlineSpan
import com.example.notely.domain.InlineType
import com.example.notely.domain.RichSpansJson
import com.example.notely.domain.RichText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The formatting layer on its own: what it stores, what it does to a body of a given length, and
 * what it does to offsets when the text is edited. No Android here.
 */
class RichTextTest {

    private val body = "Hello brave new world"

    @Test
    fun aRoundTripKeepsEverySpan() {
        val rich = RichText(
            inline = listOf(
                InlineSpan(0, 5, InlineType.BOLD),
                InlineSpan(6, 11, InlineType.ITALIC),
                InlineSpan(6, 11, InlineType.UNDERLINE),
                InlineSpan(12, 15, InlineType.HIGHLIGHT, "yellow"),
                InlineSpan(12, 15, InlineType.FOREGROUND, "red"),
                InlineSpan(16, 21, InlineType.LINK, "https://example.com")
            ),
            blocks = listOf(
                BlockSpan(0, 5, BlockType.HEADING_1),
                BlockSpan(6, 11, BlockType.BULLET, level = 2),
                BlockSpan(12, 21, BlockType.PARAGRAPH, align = "center", direction = "rtl", lineSpacing = 1.3f)
            )
        )
        val stored = RichSpansJson.encode(rich, body.length)
        val read = RichSpansJson.decode(stored, body.length)
        assertEquals(
            rich.inline.sortedWith(compareBy({ it.start }, { it.end }, { it.type.key })),
            read.inline.sortedWith(compareBy({ it.start }, { it.end }, { it.type.key }))
        )
        assertEquals(rich.blocks.sortedBy { it.start }, read.blocks.sortedBy { it.start })
    }

    @Test
    fun aPlainNoteStoresNothing() {
        assertNull(RichSpansJson.encode(RichText(), body.length))
        assertNull(RichSpansJson.encode(RichText(inline = listOf(InlineSpan(3, 3, InlineType.BOLD))), body.length))
        assertTrue(RichSpansJson.decode(null, body.length).isEmpty)
    }

    @Test
    fun brokenStoredJsonReadsAsPlainText() {
        assertTrue(RichSpansJson.decode("{not json at all", body.length).isEmpty)
        assertTrue(RichSpansJson.decode("""{"v":1,"inline":[{"s":0,"e":4,"t":"nonsense"}]}""", body.length).isEmpty)
    }

    @Test
    fun unknownFieldsAreIgnoredAndRangesAreClamped() {
        val raw = """{"v":1,"future":true,"inline":[{"s":0,"e":900,"t":"b","x":1}],"blocks":[]}"""
        val read = RichSpansJson.decode(raw, body.length)
        assertEquals(listOf(InlineSpan(0, body.length, InlineType.BOLD)), read.inline)
    }

    @Test
    fun adjacentIdenticalSpansMerge() {
        val rich = RichText(
            inline = listOf(
                InlineSpan(0, 5, InlineType.BOLD),
                InlineSpan(5, 11, InlineType.BOLD),
                InlineSpan(0, 5, InlineType.BOLD)
            )
        ).normalised(body.length)
        assertEquals(listOf(InlineSpan(0, 11, InlineType.BOLD)), rich.inline)
    }

    @Test
    fun differentValuesDoNotMerge() {
        val rich = RichText(
            inline = listOf(
                InlineSpan(0, 5, InlineType.FOREGROUND, "red"),
                InlineSpan(5, 10, InlineType.FOREGROUND, "blue")
            )
        ).normalised(body.length)
        assertEquals(2, rich.inline.size)
    }

    @Test
    fun oneBlockFormatPerParagraph() {
        val rich = RichText(
            blocks = listOf(
                BlockSpan(0, 10, BlockType.HEADING_1),
                BlockSpan(0, 10, BlockType.QUOTE)
            )
        ).normalised(body.length)
        assertEquals(listOf(BlockType.QUOTE), rich.blocks.map { it.type })
    }

    @Test
    fun typingBeforeASpanShiftsIt() {
        val rich = RichText(inline = listOf(InlineSpan(6, 11, InlineType.BOLD)))
        val after = rich.shifted(at = 0, removed = 0, inserted = 3)
        assertEquals(listOf(InlineSpan(9, 14, InlineType.BOLD)), after.inline)
    }

    @Test
    fun deletingBeforeASpanShiftsItBack() {
        val rich = RichText(inline = listOf(InlineSpan(6, 11, InlineType.BOLD)))
        val after = rich.shifted(at = 0, removed = 2, inserted = 0)
        assertEquals(listOf(InlineSpan(4, 9, InlineType.BOLD)), after.inline)
    }

    @Test
    fun typingInsideASpanGrowsIt() {
        val rich = RichText(inline = listOf(InlineSpan(0, 5, InlineType.BOLD)))
        val after = rich.shifted(at = 3, removed = 0, inserted = 2)
        assertEquals(listOf(InlineSpan(0, 7, InlineType.BOLD)), after.inline)
    }

    @Test
    fun deletingAcrossASpanBoundaryShrinksIt() {
        val rich = RichText(inline = listOf(InlineSpan(4, 10, InlineType.BOLD)))
        val after = rich.shifted(at = 8, removed = 4, inserted = 0)
        assertEquals(listOf(InlineSpan(4, 8, InlineType.BOLD)), after.inline)
    }

    @Test
    fun deletingASpanEntirelyRemovesIt() {
        val rich = RichText(inline = listOf(InlineSpan(4, 6, InlineType.BOLD)))
        val after = rich.shifted(at = 3, removed = 5, inserted = 0).normalised(body.length - 5)
        assertTrue(after.isEmpty)
    }

    @Test
    fun aStoredSpanPastTheEndIsClampedOnLoad() {
        val raw = """{"v":1,"inline":[{"s":10,"e":40,"t":"u"}]}"""
        val read = RichSpansJson.decode(raw, 20)
        assertEquals(listOf(InlineSpan(10, 20, InlineType.UNDERLINE)), read.inline)
    }
}
