package com.example.notely.domain

/**
 * A slice of a formatted note as HTML, for the clipboard's rich channel and for any export that
 * wants the formatting without a second implementation of it. Only the formats a note can carry are
 * written, and only those HTML understands; colours and highlights are the style's business, so they
 * are left out rather than frozen into a hex value.
 */
object RichTextHtml {

    /** The text `[offset, offset + text.length)` of [rich], as an HTML fragment. */
    fun toHtml(text: String, rich: RichText, offset: Int = 0): String {
        if (text.isEmpty()) return ""
        val clean = rich.normalised(offset + text.length)
        val spans = clean.inline.mapNotNull { span ->
            val start = maxOf(span.start, offset) - offset
            val end = minOf(span.end, offset + text.length) - offset
            if (end <= start) null else span.copy(start = start, end = end)
        }
        val open = ArrayList<InlineSpan>()
        val out = StringBuilder(text.length + 32)
        for (at in 0..text.length) {
            val wanted = spans.filter { it.start <= at && at < it.end }
            while (open.isNotEmpty() && open.last() !in wanted) {
                out.append(close(open.removeAt(open.size - 1)))
            }
            for (span in wanted) {
                if (span !in open) {
                    out.append(openTag(span))
                    open.add(span)
                }
            }
            if (at < text.length) {
                when (val c = text[at]) {
                    '&' -> out.append("&amp;")
                    '<' -> out.append("&lt;")
                    '>' -> out.append("&gt;")
                    '"' -> out.append("&quot;")
                    '\n' -> out.append("<br>")
                    else -> out.append(c)
                }
            }
        }
        while (open.isNotEmpty()) out.append(close(open.removeAt(open.size - 1)))
        return out.toString()
    }

    private fun openTag(span: InlineSpan): String = when (span.type) {
        InlineType.BOLD -> "<b>"
        InlineType.ITALIC -> "<i>"
        InlineType.UNDERLINE -> "<u>"
        InlineType.STRIKE -> "<s>"
        InlineType.CODE -> "<code>"
        InlineType.SUPERSCRIPT -> "<sup>"
        InlineType.SUBSCRIPT -> "<sub>"
        InlineType.LINK -> "<a href=\"${escapeAttribute(span.value.orEmpty())}\">"
        InlineType.HIGHLIGHT, InlineType.FOREGROUND, InlineType.SIZE -> ""
    }

    private fun close(span: InlineSpan): String = when (span.type) {
        InlineType.BOLD -> "</b>"
        InlineType.ITALIC -> "</i>"
        InlineType.UNDERLINE -> "</u>"
        InlineType.STRIKE -> "</s>"
        InlineType.CODE -> "</code>"
        InlineType.SUPERSCRIPT -> "</sup>"
        InlineType.SUBSCRIPT -> "</sub>"
        InlineType.LINK -> "</a>"
        InlineType.HIGHLIGHT, InlineType.FOREGROUND, InlineType.SIZE -> ""
    }

    private fun escapeAttribute(value: String): String = value
        .replace("&", "&amp;")
        .replace("\"", "&quot;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
}
