package com.example.notely.domain

/**
 * What arrives when something is pasted, turned into a body and formatting the editor can hold.
 *
 * Rich content from a browser, another note app or Word is reduced to the formats the spec allows:
 * bold, italic, underline, strikethrough, links, headings, lists, quotes and code. Fonts, sizes,
 * colours, backgrounds and every unknown tag are dropped, and so is the content of `style`,
 * `script` and `title`. Plain text never grows a span.
 */
object PasteSanitizer {

    /** Above this, a paste goes in as plain text so a huge document cannot stall the editor. */
    const val MAX_CHARS = 200_000

    /** The text to insert, the formatting that belongs to it, and what had to be given up. */
    data class Pasted(
        val text: String,
        val rich: RichText,
        val tooLarge: Boolean = false,
        val droppedFormatting: Boolean = false
    )

    /** Plain text, with no formatting at all. */
    fun plain(text: String): Pasted {
        val clipped = text.take(MAX_CHARS)
        return Pasted(clipped, RichText(), tooLarge = text.length > MAX_CHARS)
    }

    private val TAG = Regex("<\\s*(/?)\\s*([a-zA-Z0-9]+)([^>]*)>")
    private val HREF = Regex("href\\s*=\\s*(\"([^\"]*)\"|'([^']*)')", RegexOption.IGNORE_CASE)
    private val SKIP_CONTENT = setOf("style", "script", "title", "head")
    private val BLOCK_TAGS = setOf("p", "div", "br", "li", "h1", "h2", "h3", "blockquote", "pre", "tr")

    /** The sanitised form of an HTML fragment. */
    fun fromHtml(html: String): Pasted {
        val builder = StringBuilder()
        val inline = ArrayList<InlineSpan>()
        val blocks = ArrayList<BlockSpan>()
        val open = ArrayList<Pair<InlineType, String?>>()
        val openStarts = ArrayList<Int>()
        val stack = ArrayList<String>()
        val listStack = ArrayList<BlockType>()
        var skipped = 0
        var dropped = false
        var paragraphStart = 0
        var blockType: BlockType = BlockType.PARAGRAPH

        fun closeBlock() {
            if (blockType != BlockType.PARAGRAPH && builder.length > paragraphStart) {
                blocks.add(BlockSpan(paragraphStart, builder.length, blockType))
            }
            blockType = BlockType.PARAGRAPH
        }

        fun newline() {
            if (builder.isNotEmpty() && builder.last() != '\n') builder.append('\n')
            paragraphStart = builder.length
        }

        var index = 0
        while (index < html.length) {
            val match = TAG.find(html, index)
            if (match == null) {
                if (skipped == 0) builder.append(unescape(html.substring(index)))
                break
            }
            if (match.range.first > index && skipped == 0) {
                builder.append(unescape(html.substring(index, match.range.first)))
            }
            val closing = match.groupValues[1] == "/"
            val name = match.groupValues[2].lowercase()
            val attrs = match.groupValues[3]
            index = match.range.last + 1

            if (name in SKIP_CONTENT) {
                skipped = if (closing) (skipped - 1).coerceAtLeast(0) else skipped + 1
                continue
            }
            if (skipped > 0) continue

            if (name == "br") { newline(); continue }
            if (name == "hr") {
                newline()
                blocks.add(BlockSpan(builder.length, builder.length, BlockType.DIVIDER))
                paragraphStart = builder.length
                continue
            }

            if (closing) {
                val openAt = stack.lastIndexOf(name)
                if (openAt >= 0) {
                    while (stack.size > openAt) {
                        val element = stack.removeAt(stack.size - 1)
                        closeInline(element, open, openStarts, inline, builder.length)
                        if (element in BLOCK_TAGS) closeBlock()
                        if (element == "ul" || element == "ol") listStack.removeLastOrNull()
                    }
                }
                if (name in BLOCK_TAGS) newline()
                continue
            }

            when (name) {
                "p", "div" -> newline()
                "h1", "h2", "h3" -> { newline(); blockType = heading(name) }
                "blockquote" -> { newline(); blockType = BlockType.QUOTE }
                "pre" -> { newline(); blockType = BlockType.CODE_BLOCK }
                "ul" -> { newline(); listStack.add(BlockType.BULLET) }
                "ol" -> { newline(); listStack.add(BlockType.NUMBERED) }
                "li" -> { newline(); listStack.lastOrNull()?.let { blockType = it } }
                "b", "strong" -> openInline(InlineType.BOLD, null, open, openStarts, builder.length)
                "i", "em" -> openInline(InlineType.ITALIC, null, open, openStarts, builder.length)
                "u" -> openInline(InlineType.UNDERLINE, null, open, openStarts, builder.length)
                "s", "strike", "del" -> openInline(InlineType.STRIKE, null, open, openStarts, builder.length)
                "code" -> openInline(InlineType.CODE, null, open, openStarts, builder.length)
                "a" -> {
                    val href = HREF.find(attrs)?.let { if (it.groupValues[2].isNotEmpty()) it.groupValues[2] else it.groupValues[3] }
                    val safe = href?.let { Links.normalise(unescape(it)) }
                    if (safe == null) dropped = true
                    openInline(InlineType.LINK, safe, open, openStarts, builder.length)
                }
                "span", "font", "small", "big", "mark", "sub", "sup" -> dropped = true
                "img", "table", "thead", "tbody", "td", "th" -> dropped = true
            }
            stack.add(name)
        }
        while (stack.isNotEmpty()) {
            val element = stack.removeAt(stack.size - 1)
            closeInline(element, open, openStarts, inline, builder.length)
            if (element in BLOCK_TAGS) closeBlock()
        }
        if (blockType != BlockType.PARAGRAPH && builder.length > paragraphStart) {
            blocks.add(BlockSpan(paragraphStart, builder.length, blockType))
        }

        var text = builder.toString()
        if (text.endsWith("\n")) text = text.dropLast(1)
        if (text.length > MAX_CHARS) return Pasted(text.take(MAX_CHARS), RichText(), tooLarge = true)
        return Pasted(
            text = text,
            rich = RichText(inline, blocks).normalised(text.length),
            droppedFormatting = dropped
        )
    }

    private fun heading(name: String): BlockType = when (name) {
        "h1" -> BlockType.HEADING_1
        "h2" -> BlockType.HEADING_2
        else -> BlockType.HEADING_3
    }

    private fun openInline(
        type: InlineType,
        value: String?,
        open: MutableList<Pair<InlineType, String?>>,
        starts: MutableList<Int>,
        at: Int
    ) {
        open.add(type to value)
        starts.add(at)
    }

    private fun closeInline(
        element: String,
        open: MutableList<Pair<InlineType, String?>>,
        starts: MutableList<Int>,
        inline: MutableList<InlineSpan>,
        at: Int
    ) {
        val type = when (element) {
            "b", "strong" -> InlineType.BOLD
            "i", "em" -> InlineType.ITALIC
            "u" -> InlineType.UNDERLINE
            "s", "strike", "del" -> InlineType.STRIKE
            "code" -> InlineType.CODE
            "a" -> InlineType.LINK
            else -> null
        } ?: return
        val position = open.indexOfLast { it.first == type }
        if (position < 0) return
        val value = open[position].second
        val start = starts[position]
        open.removeAt(position)
        starts.removeAt(position)
        // An anchor with no usable address keeps its text, just not as a link.
        if (type == InlineType.LINK && value == null) return
        if (at > start) inline.add(InlineSpan(start, at, type, value))
    }

    private fun unescape(text: String): String = text
        .replace("&nbsp;", " ")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&amp;", "&")
}
