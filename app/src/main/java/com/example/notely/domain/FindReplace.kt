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
