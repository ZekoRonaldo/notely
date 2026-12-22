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
