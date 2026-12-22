package com.example.notely

import com.example.notely.domain.FindReplace
import com.example.notely.domain.InlineSpan
import com.example.notely.domain.InlineType
import com.example.notely.domain.RichText
import org.junit.Assert.assertEquals
import org.junit.Test

/** Find and replace over a note body, and the formatting that has to move with the text. */
class FindReplaceTest {

    @Test
    fun matchingIgnoresCaseAndFindsEveryOne() {
        assertEquals(3, FindReplace.count("Roof roof ROOF", "roof"))
    }

    @Test
    fun anEmptyQueryMatchesNothing() {
        assertEquals(0, FindReplace.count("Roof repair", ""))
        assertEquals("Roof repair" to 0, FindReplace.replaceAll("Roof repair", "", "x"))
    }

    @Test
    fun replaceAllReplacesEveryMatchAndCountsThem() {
        val (body, replaced) = FindReplace.replaceAll("Call the roofer, then call again", "call", "ring")
        assertEquals("ring the roofer, then ring again", body)
        assertEquals(2, replaced)
    }

    @Test
    fun theReplacementIsLiteralNotAPattern() {
        val (body, _) = FindReplace.replaceAll("Cost: 5", "5", "$1 \\0")
        assertEquals("Cost: $1 \\0", body)
    }

    @Test
    fun replaceFirstTouchesOnlyTheFirstMatch() {
        val (body, replaced) = FindReplace.replaceFirst("a a a", "a", "b")
        assertEquals("b a a", body)
        assertEquals(1, replaced)
    }

    @Test
    fun replaceFirstFromTheCaretSkipsWhatIsBehindIt() {
        val (body, _) = FindReplace.replaceFirst("a a a", "a", "b", fromIndex = 2)
        assertEquals("a b a", body)
    }

    @Test
    fun formattingAfterAReplacementMovesWithTheText() {
        // "one two" with "two" in bold; replacing "one" with "three" pushes the bold span along.
        val rich = RichText(inline = listOf(InlineSpan(start = 4, end = 7, type = InlineType.BOLD)))
        val found = FindReplace.matches("one two", "one")
        val shifted = FindReplace.shiftForReplacements(rich, found, replacementLength = "three".length)
        assertEquals("three two", FindReplace.replaceAll("one two", "one", "three").first)
        assertEquals(6, shifted.inline.single().start)
        assertEquals(9, shifted.inline.single().end)
    }

    @Test
    fun twoReplacementsShiftFormattingTwice() {
        val rich = RichText(inline = listOf(InlineSpan(start = 6, end = 9, type = InlineType.BOLD)))
        val found = FindReplace.matches("x x tail", "x")
        val shifted = FindReplace.shiftForReplacements(rich, found, replacementLength = 2)
        // Two matches of one character, each replaced by two: everything after shifts by two.
        assertEquals(8, shifted.inline.single().start)
        assertEquals(11, shifted.inline.single().end)
    }
}
