package com.example.notely

import com.example.notely.domain.AutoLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** A URL becomes a link when it is finished, and only when it is really a URL. */
class AutoLinkTest {

    private fun atEnd(text: String) = AutoLink.linkEndingAt(text, text.length)

    @Test
    fun aFinishedUrlBecomesALink() {
        val found = atEnd("https://example.com ")
        assertEquals(0..18, found!!.first)
        assertEquals("https://example.com", found.second)
    }

    @Test
    fun aWwwAddressGetsAScheme() {
        val found = atEnd("see www.example.com ")
        assertEquals(4..18, found!!.first)
        assertEquals("https://www.example.com", found.second)
    }

    @Test
    fun aNewLineFinishesAUrlToo() {
        val found = atEnd("https://example.com\n")
        assertEquals("https://example.com", found!!.second)
    }

    @Test
    fun aBareDomainIsNotALink() {
        assertNull(atEnd("example.com "))
    }

    @Test
    fun anUnfinishedUrlIsNotALinkYet() {
        assertNull(atEnd("https://example.com"))
    }

    @Test
    fun ordinaryWordsAreNotLinks() {
        assertNull(atEnd("Call the roofer "))
    }
}
