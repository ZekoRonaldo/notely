package com.example.notely.domain

/**
 * Turns a URL the moment it is finished with a space or a newline into a link, the way a notes app
 * is expected to. Only whole words that are really URLs count: `example.com` typed mid-sentence is
 * text, `https://example.com` followed by a space is a link.
 */
object AutoLink {

    private val url = Regex("""^(https?://|www\.)[^\s]+$""", RegexOption.IGNORE_CASE)

    /** The range of the URL that ends just before [cursor], or null when the last thing typed is not one. */
    fun linkEndingAt(text: String, cursor: Int): Pair<IntRange, String>? {
        if (cursor <= 0 || cursor > text.length) return null
        val justTyped = text[cursor - 1]
        if (justTyped != ' ' && justTyped != '\n') return null
        val lineStart = text.lastIndexOf('\n', cursor - 2).let { if (it < 0) 0 else it + 1 }
        val beforeCursor = text.substring(lineStart, cursor - 1)
        val word = beforeCursor.substringAfterLast(' ').substringAfterLast('\t')
        if (word.isEmpty() || !url.matches(word)) return null
        val start = cursor - 1 - word.length
        val href = if (word.startsWith("http", ignoreCase = true)) word else "https://$word"
        return (start until start + word.length) to href
    }
}
