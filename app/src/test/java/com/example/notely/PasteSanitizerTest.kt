package com.example.notely

import com.example.notely.domain.BlockType
import com.example.notely.domain.InlineType
import com.example.notely.domain.PasteSanitizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pasting from a browser, from Word, and from a plain text field. */
class PasteSanitizerTest {

    @Test
    fun aBrowserParagraphKeepsBoldItalicAndLinks() {
        val html = "<p>Call the <b>roofer</b> about the <i>leak</i> at " +
            """<a href="https://example.com/roof">the flat</a>.</p>"""
        val pasted = PasteSanitizer.fromHtml(html)
        assertEquals("Call the roofer about the leak at the flat.", pasted.text)
        assertTrue(pasted.rich.inline.any { it.type == InlineType.BOLD })
        assertTrue(pasted.rich.inline.any { it.type == InlineType.ITALIC })
        val link = pasted.rich.inline.first { it.type == InlineType.LINK }
        assertEquals("https://example.com/roof", link.value)
        assertEquals("the flat", pasted.text.substring(link.start, link.end))
    }

    @Test
    fun headingsAndListsBecomeBlocks() {
        val html = "<h1>Roof</h1><ul><li>first</li><li>second</li></ul>"
        val pasted = PasteSanitizer.fromHtml(html)
        assertEquals("Roof\nfirst\nsecond", pasted.text)
        assertTrue(pasted.rich.blocks.any { it.type == BlockType.HEADING_1 })
        assertEquals(2, pasted.rich.blocks.count { it.type == BlockType.BULLET })
    }

    @Test
    fun aNumberedListStaysNumbered() {
        val pasted = PasteSanitizer.fromHtml("<ol><li>one</li><li>two</li></ol>")
        assertEquals("one\ntwo", pasted.text)
        assertEquals(2, pasted.rich.blocks.count { it.type == BlockType.NUMBERED })
    }

    @Test
    fun fontsSizesColoursAndBackgroundsAreDropped() {
        val html = """<span style="font-family:Calibri;font-size:22pt;color:#ff0000;background:#00ff00">""" +
            "Word text</span>"
        val pasted = PasteSanitizer.fromHtml(html)
        assertEquals("Word text", pasted.text)
        assertTrue(pasted.rich.inline.isEmpty())
        assertTrue(pasted.droppedFormatting)
    }

    @Test
    fun aScriptAndAStyleBlockContributeNothing() {
        val html = "<style>p{color:red}</style><script>alert(1)</script><p>Only this</p>"
        val pasted = PasteSanitizer.fromHtml(html)
        assertEquals("Only this", pasted.text)
    }

    @Test
    fun anUnsafeAddressIsNotPastedAsALink() {
        val pasted = PasteSanitizer.fromHtml("""<a href="javascript:alert(1)">tap</a>""")
        assertEquals("tap", pasted.text)
        assertTrue(pasted.rich.inline.none { it.type == InlineType.LINK })
        assertTrue(pasted.droppedFormatting)
    }

    @Test
    fun plainTextNeverGrowsASpan() {
        val pasted = PasteSanitizer.plain("Call the roofer back.")
        assertEquals("Call the roofer back.", pasted.text)
        assertTrue(pasted.rich.isEmpty)
        assertFalse(pasted.tooLarge)
    }

    @Test
    fun aPasteOverTheLimitGoesInAsPlainText() {
        val huge = "x".repeat(PasteSanitizer.MAX_CHARS + 10)
        val pasted = PasteSanitizer.plain(huge)
        assertTrue(pasted.tooLarge)
        assertEquals(PasteSanitizer.MAX_CHARS, pasted.text.length)
    }

    @Test
    fun entitiesAreDecoded() {
        val pasted = PasteSanitizer.fromHtml("<p>fish &amp; chips &lt;3</p>")
        assertEquals("fish & chips <3", pasted.text)
    }
}
