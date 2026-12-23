package com.example.notely.domain

/**
 * The editing commands the toolbar and the keyboard shortcuts call. Pure functions over
 * [RichText] and the body, so every one of them is testable without a screen, and every one of them
 * returns formatting that is already normalised for the body it belongs to.
 */
object FormattingActions {

    /** The paragraph (line) that contains [offset], as `[start, end)` without its newline. */
    fun paragraphBounds(body: String, offset: Int): IntRange {
        val at = offset.coerceIn(0, body.length)
        var start = at
        while (start > 0 && body[start - 1] != '\n') start--
        var end = at
        while (end < body.length && body[end] != '\n') end++
        return start until end
    }

    /** Every paragraph the selection touches, in order. */
    fun paragraphsCovered(body: String, start: Int, end: Int): List<IntRange> {
        val result = ArrayList<IntRange>()
        var cursor = start.coerceIn(0, body.length)
        val last = end.coerceIn(0, body.length)
        while (true) {
            val paragraph = paragraphBounds(body, cursor)
            result.add(paragraph)
            if (paragraph.last + 1 >= last || paragraph.last + 1 >= body.length) break
            cursor = paragraph.last + 2
        }
        return result
    }

    /** True when every character of `[start, end)` already carries this inline format. */
    fun isApplied(rich: RichText, start: Int, end: Int, type: InlineType, value: String? = null): Boolean {
        if (end <= start) return false
        var covered = start
        val covering = rich.inline
            .filter { it.type == type && it.value == value && it.end > start && it.start < end }
            .sortedBy { it.start }
        for (span in covering) {
            if (span.start > covered) return false
            covered = maxOf(covered, span.end)
            if (covered >= end) return true
        }
        return covered >= end
    }

    /** True when part of the range carries the format and part does not. */
    fun isMixed(rich: RichText, start: Int, end: Int, type: InlineType, value: String? = null): Boolean {
        if (end <= start) return false
        var covered = start
        var any = false
        val covering = rich.inline
            .filter { it.type == type && it.value == value && it.end > start && it.start < end }
            .sortedBy { it.start }
        for (span in covering) {
            any = true
            if (span.start > covered) return true
            covered = maxOf(covered, span.end)
        }
        return any && covered < end
    }

    /**
     * The toggle every toolbar button performs: off when the whole selection already has the format,
     * on otherwise. A mixed selection becomes fully formatted on the first tap, as the spec asks.
     */
    fun toggleInline(
        rich: RichText,
        bodyLength: Int,
        start: Int,
        end: Int,
        type: InlineType,
        value: String? = null
    ): RichText {
        val from = start.coerceIn(0, bodyLength)
        val to = end.coerceIn(0, bodyLength)
        if (to <= from) return rich
        return if (isApplied(rich, from, to, type, value)) {
            removeInline(rich, from, to, type, value).normalised(bodyLength)
        } else {
            val remaining = removeInline(rich, from, to, type, value)
            RichText(
                inline = remaining.inline + InlineSpan(from, to, type, value),
                blocks = remaining.blocks
            ).normalised(bodyLength)
        }
    }

    /** Applies an inline format without toggling it, for a colour or a size picked from the panel. */
    fun applyInline(
        rich: RichText,
        bodyLength: Int,
        start: Int,
        end: Int,
        type: InlineType,
        value: String? = null
    ): RichText {
        val from = start.coerceIn(0, bodyLength)
        val to = end.coerceIn(0, bodyLength)
        if (to <= from) return rich
        val remaining = removeInline(rich, from, to, type, value)
        return RichText(
            inline = remaining.inline + InlineSpan(from, to, type, value),
            blocks = remaining.blocks
        ).normalised(bodyLength)
    }

    /** Removes one inline format, and every other inline format too when [all] is set. */
    fun removeInline(
        rich: RichText,
        start: Int,
        end: Int,
        type: InlineType? = null,
        value: String? = null,
        all: Boolean = false
    ): RichText {
        val result = ArrayList<InlineSpan>(rich.inline.size + 2)
        for (span in rich.inline) {
            val matches = all || (span.type == type && span.value == value)
            if (!matches || span.end <= start || span.start >= end) {
                result.add(span)
                continue
            }
            // Keep the parts of the span that fall outside the cleared range.
            if (span.start < start) result.add(span.copy(end = start))
            if (span.end > end) result.add(span.copy(start = end))
        }
        return RichText(result, rich.blocks)
    }

    /** Clear formatting: every inline span goes, the paragraph format stays, as the spec says. */
    fun clearInline(rich: RichText, bodyLength: Int, start: Int, end: Int): RichText =
        removeInline(rich, start.coerceIn(0, bodyLength), end.coerceIn(0, bodyLength), all = true)
            .normalised(bodyLength)

    /**
     * Turns every paragraph the selection touches into [type], replacing whatever block format those
     * paragraphs had. Tapping the same type again turns them back into plain paragraphs.
     */
    fun setBlock(
        rich: RichText,
        body: String,
        start: Int,
        end: Int,
        type: BlockType,
        level: Int = 0
    ): RichText {
        val paragraphs = paragraphsCovered(body, start, end)
        if (paragraphs.isEmpty()) return rich
        val allAlready = paragraphs.all { paragraph ->
            rich.blocks.any { it.type == type && it.start == paragraph.first && it.end == paragraph.last + 1 }
        }
        val target = if (allAlready) BlockType.PARAGRAPH else type
        val kept = rich.blocks.filterNot { block ->
            paragraphs.any { paragraph -> block.start < paragraph.last + 1 && paragraph.first < block.end }
        }
        val added = paragraphs
            .filter { it.last + 1 > it.first }
            .map { BlockSpan(it.first, it.last + 1, target, if (target == BlockType.PARAGRAPH) 0 else level.coerceIn(0, 4)) }
        return RichText(rich.inline, kept + added).normalised(body.length)
    }

    /** Alignment or direction for every paragraph the selection touches. */
    fun setParagraphAttribute(
        rich: RichText,
        body: String,
        start: Int,
        end: Int,
        align: String? = null,
        direction: String? = null,
        lineSpacing: Float? = null
    ): RichText {
        val paragraphs = paragraphsCovered(body, start, end)
        if (paragraphs.isEmpty()) return rich
        val updated = rich.blocks.map { block ->
            val touched = paragraphs.any { block.start < it.last + 1 && it.first < block.end }
            if (!touched) block else block.copy(
                align = align ?: block.align,
                direction = direction ?: block.direction,
                lineSpacing = lineSpacing ?: block.lineSpacing
            )
        }
        val missing = paragraphs.filter { paragraph ->
            updated.none { it.start < paragraph.last + 1 && paragraph.first < it.end }
        }.filter { it.last + 1 > it.first }.map { paragraph ->
            BlockSpan(paragraph.first, paragraph.last + 1, BlockType.PARAGRAPH, align = align, direction = direction, lineSpacing = lineSpacing)
        }
        return RichText(rich.inline, updated + missing).normalised(body.length)
    }

/**
 * The paragraph's own settings, set outright rather than merged: alignment, direction and line
 * spacing, each one either a value or null for the style's default. Used by the alignment and
 * direction buttons, which cycle through the values, and by the panel's chips.
 */
    fun setParagraph(
        rich: RichText,
        body: String,
        start: Int,
        end: Int,
        align: String? = null,
        direction: String? = null,
        lineSpacing: Float? = null
    ): RichText {
        val paragraphs = paragraphsCovered(body, start, end)
        if (paragraphs.isEmpty()) return rich
        val updated = rich.blocks.map { block ->
            val touched = paragraphs.any { block.start < it.last + 1 && it.first < block.end }
            if (!touched) block
            else block.copy(align = align, direction = direction, lineSpacing = lineSpacing)
        }
        val missing = paragraphs
            .filter { it.last + 1 > it.first }
            .filter { paragraph -> updated.none { it.start < paragraph.last + 1 && paragraph.first < it.end } }
            .map { BlockSpan(it.first, it.last + 1, BlockType.PARAGRAPH, align = align, direction = direction, lineSpacing = lineSpacing) }
        return RichText(rich.inline, updated + missing).normalised(body.length)
    }
}
