package com.example.notely

import com.example.notely.domain.InlineSpan
import com.example.notely.domain.InlineType
import com.example.notely.domain.RichText
import com.example.notely.domain.RichTextHtml
import org.junit.Assert.assertEquals
import org.junit.Test

/** The HTML a copy puts on the clipboard's rich channel. */
class RichTextHtmlTest {

    @Test
    fun boldAndItalicBecomeTags() {
        val text = "a bold word"
        val rich = RichText(inline = listOf(InlineSpan(2, 6, InlineType.BOLD)))
        assertEquals("a <b>bold</b> word", RichTextHtml.toHtml(text, rich))
    }

    @Test
    fun aLinkCarriesItsAddress() {
        val text = "the flat"
        val rich = RichText(inline = listOf(InlineSpan(0, 8, InlineType.LINK, "https://example.com/roof")))
        assertEquals("<a href=\"https://example.com/roof\">the flat</a>", RichTextHtml.toHtml(text, rich))
    }

    @Test
    fun theTextIsEscaped() {
        assertEquals("fish &amp; chips &lt;3", RichTextHtml.toHtml("fish & chips <3", RichText()))
    }

    @Test
    fun onlyTheSliceIsWritten() {
        val text = "roof repair"
        val rich = RichText(inline = listOf(InlineSpan(0, 4, InlineType.BOLD)))
        // The slice starts at 5, so the bold over "roof" is outside it.
        assertEquals("repair", RichTextHtml.toHtml("repair", rich, offset = 5))
    }

    @Test
    fun aLineBreakBecomesABreak() {
        assertEquals("one<br>two", RichTextHtml.toHtml("one\ntwo", RichText()))
    }
}
