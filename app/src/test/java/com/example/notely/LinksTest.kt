package com.example.notely

import com.example.notely.domain.Links
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The address rules: what a typed address becomes, and what is refused outright. */
class LinksTest {

    @Test
    fun aWebAddressWithoutASchemeGetsHttps() {
        assertEquals("https://example.com", Links.normalise("example.com"))
        assertEquals("https://www.example.com/a/b", Links.normalise("www.example.com/a/b"))
    }

    @Test
    fun theFourAllowedSchemesAreKeptAsTyped() {
        assertEquals("http://example.com", Links.normalise("http://example.com"))
        assertEquals("https://example.com", Links.normalise("https://example.com"))
        assertEquals("mailto:zeko@example.com", Links.normalise("mailto:zeko@example.com"))
        assertEquals("tel:+201113501954", Links.normalise("tel:+201113501954"))
    }

    @Test
    fun aScriptAddressIsRefused() {
        assertNull(Links.normalise("javascript:alert(1)"))
        assertNull(Links.normalise("JavaScript:alert(1)"))
        assertNull(Links.normalise("data:text/html,<b>x</b>"))
        assertNull(Links.normalise("file:///etc/passwd"))
        assertFalse(Links.isOpenable("javascript:alert(1)"))
    }

    @Test
    fun aBareWordIsNotAnAddress() {
        assertNull(Links.normalise("roofer"))
        assertNull(Links.normalise("call the roofer"))
        assertNull(Links.normalise(""))
        assertNull(Links.normalise("   "))
    }

    @Test
    fun aHostWithAPortIsNotAScheme() {
        assertEquals("https://example.com:8080/x", Links.normalise("example.com:8080/x"))
        assertNull(Links.schemeOf("localhost"))
    }

    @Test
    fun anAddressWithNothingToOpenIsRefused() {
        assertNull(Links.normalise("https://"))
        assertNull(Links.normalise("mailto:"))
        assertNull(Links.normalise("tel:"))
    }

    @Test
    fun aStoredLinkIsOpenableOnlyWhenItsSchemeIsAllowed() {
        assertTrue(Links.isOpenable("https://example.com"))
        assertTrue(Links.isOpenable("mailto:zeko@example.com"))
        assertFalse(Links.isOpenable(null))
        assertFalse(Links.isOpenable(""))
        assertFalse(Links.isOpenable("example.com"))
    }
}
