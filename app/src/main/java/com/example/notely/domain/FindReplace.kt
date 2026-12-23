package com.example.notely.domain

/**
 * Find and replace over a note body, kept out of the screen so the matching rules can be tested on
 * their own. Matching is plain text, not a pattern: a note is not a place where a stray `*` should
 * turn into a wildcard. Case is ignored by default, which is what a person expects from a search
 * box, and both the case and the whole-word rule can be asked for.
 */
object FindReplace {

    /** Every match of [query] in [body], in order. An empty query matches nothing. */
    fun matches(
        body: String,
        query: String,
        caseSensitive: Boolean = false,
        wholeWord: Boolean = false
    ): List<IntRange> {
        if (query.isEmpty()) return emptyList()
        val found = mutableListOf<IntRange>()
        var from = 0
        while (from <= body.length - query.length) {
            val at = body.indexOf(query, from, ignoreCase = !caseSensitive)
            if (at < 0) break
            val end = at + query.length
            if (!wholeWord || isWholeWord(body, at, end)) found += at until end
            // Overlapping matches are not useful to a person replacing them one by one.
            from = at + query.length
        }
        return found
    }

    /** True when the match at `[start, end)` is not part of a longer word. */
    private fun isWholeWord(body: String, start: Int, end: Int): Boolean {
        val before = if (start > 0) body[start - 1] else ' '
        val after = if (end < body.length) body[end] else ' '
        return !isWordChar(before) && !isWordChar(after)
    }

    private fun isWordChar(c: Char): Boolean = c.isLetterOrDigit() || c == '_'

    /** How many times [query] appears in [body]. */
    fun count(
        body: String,
        query: String,
        caseSensitive: Boolean = false,
        wholeWord: Boolean = false
    ): Int = matches(body, query, caseSensitive, wholeWord).size

    /**
     * Replaces every match and returns the new body with how many were replaced. The replacement is
     * literal: `$` and `\` in it mean themselves.
     */
    fun replaceAll(
        body: String,
        query: String,
        replacement: String,
        caseSensitive: Boolean = false,
        wholeWord: Boolean = false
    ): Pair<String, Int> {
        val found = matches(body, query, caseSensitive, wholeWord)
        if (found.isEmpty()) return body to 0
        val out = StringBuilder(body.length)
        var at = 0
        for (range in found) {
            out.append(body, at, range.first)
            out.append(replacement)
            at = range.last + 1
        }
        out.append(body, at, body.length)
        return out.toString() to found.size
    }

    /** Replaces the first match, or the one at or after [fromIndex] when the caret has moved on. */
    fun replaceFirst(
        body: String,
        query: String,
        replacement: String,
        fromIndex: Int = 0,
        caseSensitive: Boolean = false,
        wholeWord: Boolean = false
    ): Pair<String, Int> {
        val all = matches(body, query, caseSensitive, wholeWord)
        val found = all.firstOrNull { it.first >= fromIndex } ?: all.firstOrNull() ?: return body to 0
        val next = body.substring(0, found.first) + replacement + body.substring(found.last + 1)
        return next to 1
    }

    /**
     * Moves the note's formatting to match a set of replacements. The ranges are applied from the
     * end backwards so each shift works on offsets the earlier ones have not moved yet.
     */
    fun shiftForReplacements(rich: RichText, replaced: List<IntRange>, replacementLength: Int): RichText {
        var current = rich
        for (range in replaced.sortedByDescending { it.first }) {
            current = current.shifted(range.first, range.last - range.first + 1, replacementLength)
        }
        return current
    }
}
package com.example.notely.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.example.notely.ai.AiAction
import com.example.notely.domain.AppSettings
import com.example.notely.domain.ThemeMode
import com.example.notely.ui.screens.AiSheetContent
import com.example.notely.ui.theme.NotelyTheme
import com.example.notely.vm.AiUi
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The AI sheet as it is drawn, in each state that matters: the action list with the write box, the
 * side-by-side preview before anything is applied, and the honest message when there is no key.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AiSheetRenderTest {

    @get:Rule
    val compose = createComposeRule()

    private fun render(name: String, state: AiUi, assertText: String) {
        compose.setContent {
            NotelyTheme(settings = AppSettings(themeMode = ThemeMode.LIGHT)) {
                Surface(Modifier.fillMaxWidth()) {
                    androidx.compose.foundation.layout.Column(Modifier.padding(0.dp)) {
                        AiSheetContent(
                            state = state,
                            clipboard = {},
                            onChoose = { _, _ -> },
                            onWrite = {},
                            onSaveKey = {},
                            onAcceptConsent = {},
                            onDeclineConsent = {},
                            onReplace = {},
                            onInsert = {},
                            onRetry = {},
                            onClose = {},
                            onOpenSettings = {}
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.waitUntil(5_000) { compose.countWithText(assertText) > 0 }
        compose.saveScreenshot(name)
    }

    @Test
    fun theActionListWithTheWriteBox() = render(
        "ai-actions",
        AiUi.Actions,
        "Write a note"
    )

    @Test
    fun thePreviewBeforeAnythingIsApplied() = render(
        "ai-preview",
        AiUi.Done(
            action = AiAction.OFFICIAL_EMAIL,
            original = "call the roofer back about the leak above the window sometime this week",
            result = "Dear Sir,\n\nI am writing about the leak above the window and would be grateful " +
                "if you could call me back this week.\n\nKind regards,\nZeko"
        ),
        "Original"
    )

    @Test
    fun theMessageWhenThereIsNoKey() = render(
        "ai-no-key",
        AiUi.NeedsKey(AiAction.PROOFREAD),
        "A Gemini key is needed"
    )
}
package com.example.notely.domain

/**
 * Find and replace over a note body, kept out of the screen so the matching rules can be tested on
 * their own. Matching is plain text, not a pattern: a note is not a place where a stray `*` should
 * turn into a wildcard. Case is ignored, which is what a person expects from a search box.
 */
object FindReplace {

    /** Every match of [query] in [body], in order. An empty query matches nothing. */
    fun matches(body: String, query: String): List<IntRange> {
        if (query.isEmpty()) return emptyList()
        val found = mutableListOf<IntRange>()
        var index = body.indexOf(query, ignoreCase = true)
        while (index >= 0) {
            found += index until index + query.length
            // Overlapping matches are not useful to a person replacing them one by one.
            index = body.indexOf(query, startIndex = index + query.length, ignoreCase = true)
        }
        return found
    }

    /** How many times [query] appears in [body]. */
    fun count(body: String, query: String): Int = matches(body, query).size

    /**
     * Replaces every match and returns the new body with how many were replaced. The replacement is
     * literal: `$` and `\` in it mean themselves.
     */
    fun replaceAll(body: String, query: String, replacement: String): Pair<String, Int> {
        val found = matches(body, query)
        if (found.isEmpty()) return body to 0
        val out = StringBuilder(body.length)
        var at = 0
        for (range in found) {
            out.append(body, at, range.first)
            out.append(replacement)
            at = range.last + 1
        }
        out.append(body, at, body.length)
        return out.toString() to found.size
    }

    /** Replaces the first match, or the one at or after [fromIndex] when the caret has moved on. */
    fun replaceFirst(body: String, query: String, replacement: String, fromIndex: Int = 0): Pair<String, Int> {
        val found = matches(body, query).firstOrNull { it.first >= fromIndex }
            ?: matches(body, query).firstOrNull()
            ?: return body to 0
        val next = body.substring(0, found.first) + replacement + body.substring(found.last + 1)
        return next to 1
    }

    /**
     * Moves the note's formatting to match a set of replacements. The ranges are applied from the
     * end backwards so each shift works on offsets the earlier ones have not moved yet.
     */
    fun shiftForReplacements(rich: RichText, replaced: List<IntRange>, replacementLength: Int): RichText {
        var current = rich
        for (range in replaced.sortedByDescending { it.first }) {
            current = current.shifted(range.first, range.last - range.first + 1, replacementLength)
        }
        return current
    }
}
