package com.example.notely.domain

/**
 * Markdown-style shortcuts while typing: `# ` becomes a heading, `- ` a bullet, `> ` a quote, and
 * `**text**` becomes bold as soon as the closing pair is typed. The text that was typed is consumed
 * and the formatting is applied in its place, in one edit, so a single Undo puts the characters back.
 *
 * Kept free of Compose and of the database: it takes the text before and after a keystroke and says
 * what to do, or nothing.
 */
object MarkdownShortcuts {

    data class Applied(
        val text: String,
        val cursor: Int,
        val block: BlockType? = null,
        val blockRange: IntRange? = null,
        val inline: InlineType? = null,
        val inlineRange: IntRange? = null
    )

    private val linePrefixes = listOf(
        "# " to BlockType.HEADING_1,
        "## " to BlockType.HEADING_2,
        "### " to BlockType.HEADING_3,
        "- " to BlockType.BULLET,
        "* " to BlockType.BULLET,
        "1. " to BlockType.NUMBERED,
        "> " to BlockType.QUOTE
    )

    private val inlinePairs = listOf(
        "**" to InlineType.BOLD,
        "__" to InlineType.BOLD,
        "~~" to InlineType.STRIKE,
        "`" to InlineType.CODE,
        "_" to InlineType.ITALIC,
        "*" to InlineType.ITALIC
    )

    /** What to do after the keystroke that turned [previous] into [current], or null for plain text. */
    fun onTyped(previous: String, current: String, cursor: Int): Applied? {
        if (current.length <= previous.length) return null
        val at = cursor.coerceIn(0, current.length)
        return blockShortcut(current, at) ?: dividerShortcut(current, at) ?: inlineShortcut(current, at)
    }

    private fun blockShortcut(current: String, at: Int): Applied? {
        val lineStart = current.lastIndexOf('\n', at - 1).let { if (it < 0) 0 else it + 1 }
        val typed = current.substring(lineStart, at)
        // A fenced code block is opened by three backticks on their own.
        if (typed == "```") {
            val text = current.removeRange(lineStart, at)
            return Applied(
                text = text,
                cursor = lineStart,
                block = BlockType.CODE_BLOCK,
                blockRange = lineStart until (lineEnd(text, lineStart))
            )
        }
        for ((prefix, block) in linePrefixes) {
            if (typed == prefix) {
                val text = current.removeRange(lineStart, at)
                val end = lineEnd(text, lineStart)
                return Applied(
                    text = text,
                    cursor = lineStart,
                    block = block,
                    blockRange = lineStart until end
                )
            }
        }
        return null
    }

    /** `---` on its own line becomes a divider once Enter is pressed. */
    private fun dividerShortcut(current: String, at: Int): Applied? {
        if (at == 0 || current[at - 1] != '\n') return null
        val lineStart = current.lastIndexOf('\n', at - 2).let { if (it < 0) 0 else it + 1 }
        if (current.substring(lineStart, at - 1) != "---") return null
        // The rule replaces the three dashes; the new line stays for whatever comes next.
        return Applied(
            text = current,
            cursor = at,
            block = BlockType.DIVIDER,
            blockRange = lineStart until (at - 1)
        )
    }

    private fun inlineShortcut(current: String, at: Int): Applied? {
        for ((pair, inline) in inlinePairs) {
            if (!current.substring(0, at).endsWith(pair)) continue
            val closeStart = at - pair.length
            val lineStart = current.lastIndexOf('\n', closeStart - 1).let { if (it < 0) 0 else it + 1 }
            // Find the opening delimiter earlier on the same line, with something between them.
            var open = current.lastIndexOf(pair, closeStart - 1)
            while (open >= lineStart && open + pair.length > closeStart - 1) {
                open = current.lastIndexOf(pair, open - 1)
            }
            if (open < lineStart) continue
            val inner = current.substring(open + pair.length, closeStart)
            if (inner.isEmpty() || inner.isBlank()) continue
            if (inner.contains('\n')) continue
            val text = current.removeRange(closeStart, at).removeRange(open, open + pair.length)
            val start = open
            val end = closeStart - pair.length
            return Applied(
                text = text,
                cursor = end,
                inline = inline,
                inlineRange = start until end
            )
        }
        return null
    }

    private fun lineEnd(text: String, from: Int): Int {
        val next = text.indexOf('\n', from)
        return if (next < 0) text.length else next
    }
}
