package com.example.notely.domain

/**
 * The formatting layer of a note. [body][Note.body] stays the plain text and the only source of
 * truth for the characters; this holds how those characters are drawn, as ranges over that text.
 *
 * Offsets are UTF-16 code unit indices into the body, ranges are `[start, end)`, and nothing here is
 * ever written into the text itself. A note without formatting carries no [RichText] at all.
 */
data class RichText(
    val inline: List<InlineSpan> = emptyList(),
    val blocks: List<BlockSpan> = emptyList()
) {
    val isEmpty: Boolean get() = inline.isEmpty() && blocks.isEmpty()

    /**
     * The same formatting, made safe for a body of [length] characters: ranges clamped, empty ones
     * dropped, adjacent identical ones merged, blocks ordered and overlapping blocks resolved in
     * favour of the later one. Used on load and after every edit, so nothing invalid is ever stored
     * or drawn.
     */
    fun normalised(length: Int): RichText = RichText(
        inline = normaliseInline(inline, length),
        blocks = normaliseBlocks(blocks, length)
    )

    /**
     * The formatting after an edit that removed [removed] characters at [at] and inserted [inserted]
     * characters there. Ranges before the edit stay, ranges after it shift, and a range containing
     * the edit grows or shrinks the way a text editor's formatting would.
     */
    fun shifted(at: Int, removed: Int, inserted: Int): RichText {
        val delta = inserted - removed
        val editEnd = at + removed
        fun mapStart(s: Int) = if (s <= at) s else if (s >= editEnd) s + delta else at
        fun mapEnd(e: Int) = if (e <= at) e else if (e >= editEnd) e + delta else at + inserted
        return RichText(
            inline = inline.map { span ->
                span.copy(start = mapStart(span.start), end = mapEnd(span.end))
            },
            blocks = blocks.map { block ->
                block.copy(start = mapStart(block.start), end = mapEnd(block.end))
            }
        )
    }
}

/** One inline format over `[start, end)`. [value] carries the palette key, size key or link URL. */
data class InlineSpan(
    val start: Int,
    val end: Int,
    val type: InlineType,
    val value: String? = null
)

/** One paragraph-level format over `[start, end)`. */
data class BlockSpan(
    val start: Int,
    val end: Int,
    val type: BlockType,
    val level: Int = 0,
    val align: String? = null,
    val direction: String? = null,
    val lineSpacing: Float? = null
)

/** The inline formats. The stored key is the spec's short name and must never change. */
enum class InlineType(val key: String) {
    BOLD("b"),
    ITALIC("i"),
    UNDERLINE("u"),
    STRIKE("st"),
    CODE("code"),
    SUPERSCRIPT("sup"),
    SUBSCRIPT("sub"),
    HIGHLIGHT("hl"),
    FOREGROUND("fc"),
    SIZE("sz"),
    LINK("link");

    companion object {
        fun fromKey(key: String): InlineType? = entries.firstOrNull { it.key == key }
    }
}

/** The paragraph formats. The stored key is the spec's short name and must never change. */
enum class BlockType(val key: String) {
    PARAGRAPH("p"),
    HEADING_1("h1"),
    HEADING_2("h2"),
    HEADING_3("h3"),
    BULLET("ul"),
    NUMBERED("ol"),
    QUOTE("quote"),
    CODE_BLOCK("codeblock"),
    DIVIDER("hr");

    companion object {
        fun fromKey(key: String): BlockType? = entries.firstOrNull { it.key == key }
    }
}

/** The semantic text colours. Never a raw hex value, so a style can re-map them with contrast. */
val TextPaletteKeys = listOf("red", "orange", "yellow", "green", "teal", "blue", "purple", "pink", "gray")

/** The semantic highlight colours. */
val HighlightPaletteKeys = listOf("yellow", "green", "blue", "pink", "orange", "purple")

/** The three size keys the spec allows; absent means normal. */
val SizeKeys = listOf("small", "large", "huge")

private fun normaliseInline(spans: List<InlineSpan>, length: Int): List<InlineSpan> {
    val clamped = spans.mapNotNull { span ->
        val start = span.start.coerceIn(0, length)
        val end = span.end.coerceIn(0, length)
        if (end <= start) null else span.copy(start = start, end = end)
    }
    // Merge identical neighbours first, then identical overlaps, until nothing changes.
    var current = clamped.sortedWith(compareBy({ it.start }, { it.end }, { it.type.key }, { it.value ?: "" }))
    var changed = true
    while (changed) {
        changed = false
        val merged = ArrayList<InlineSpan>(current.size)
        for (span in current) {
            val last = merged.lastOrNull()
            if (last != null && last.type == span.type && last.value == span.value && span.start <= last.end) {
                merged[merged.size - 1] = last.copy(end = maxOf(last.end, span.end))
                changed = true
            } else {
                merged.add(span)
            }
        }
        current = merged
    }
    return current
}

private fun normaliseBlocks(blocks: List<BlockSpan>, length: Int): List<BlockSpan> {
    val clamped = blocks.mapNotNull { block ->
        val start = block.start.coerceIn(0, length)
        val end = block.end.coerceIn(0, length)
        if (end < start) null else block.copy(start = start, end = end, level = block.level.coerceIn(0, 4))
    }
    // One block format per paragraph: the last one declared wins where ranges overlap.
    val result = ArrayList<BlockSpan>(clamped.size)
    for (block in clamped.sortedBy { it.start }) {
        result.removeAll { existing -> existing.start < block.end && block.start < existing.end }
        result.add(block)
    }
    return result.sortedBy { it.start }
}
