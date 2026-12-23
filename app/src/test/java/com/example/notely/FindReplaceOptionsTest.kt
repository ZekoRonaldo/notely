package com.example.notely

import com.example.notely.domain.FindReplace
import org.junit.Assert.assertEquals
import org.junit.Test

/** The two switches the find dialog offers: match case, and whole words only. */
class FindReplaceOptionsTest {

    private val body = "Roof roof ROOF roofing roof."

    @Test
    fun ignoringCaseFindsEverySpelling() {
        assertEquals(5, FindReplace.count(body, "roof"))
    }

    @Test
    fun matchingCaseFindsOnlyTheSameLetters() {
        assertEquals(1, FindReplace.count(body, "Roof", caseSensitive = true))
        // "roofing" contains the same letters, so it counts too.
        assertEquals(3, FindReplace.count(body, "roof", caseSensitive = true))
    }

    @Test
    fun wholeWordsSkipTheLongerWord() {
        assertEquals(4, FindReplace.count(body, "roof", wholeWord = true))
        assertEquals(0, FindReplace.count(body, "roo", wholeWord = true))
    }

    @Test
    fun replacingAllWithMatchCaseLeavesTheOthersAlone() {
        val (next, replaced) = FindReplace.replaceAll(body, "Roof", "Ceiling", caseSensitive = true)
        assertEquals(1, replaced)
        assertEquals("Ceiling roof ROOF roofing roof.", next)
    }

    @Test
    fun replacingWholeWordsDoesNotTouchTheLongerWord() {
        val (next, replaced) = FindReplace.replaceAll(body, "roof", "ceiling", wholeWord = true)
        assertEquals(4, replaced)
        assertEquals("ceiling ceiling ceiling roofing ceiling.", next)
    }

    @Test
    fun replacingTheFirstWholeWordFromTheCaretFindsTheOneAfterIt() {
        val (next, replaced) = FindReplace.replaceFirst(body, "roof", "ceiling", fromIndex = 6, wholeWord = true)
        assertEquals(1, replaced)
        assertEquals("Roof roof ceiling roofing roof.", next)
    }
}
