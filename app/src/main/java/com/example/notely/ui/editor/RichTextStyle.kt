package com.example.notely.ui.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.example.notely.domain.BlockType
import com.example.notely.domain.InlineType
import com.example.notely.domain.RichText
import com.example.notely.ui.styles.Ink
import com.example.notely.ui.styles.StyleTokens

/**
 * The formatting layer as the editor draws it: the note's plain body, plus the spans, turned into an
 * AnnotatedString. Every colour comes from the style — either its own tokens or a palette key mapped
 * against its page — so a style never needs a second palette and a colour change re-maps with it.
 */
object RichTextStyle {

    /** The concrete colours one style gives the semantic palette keys. */
    data class Palette(
        val text: Map<String, Color>,
        val highlight: Map<String, Color>
    )

    /** A dark page gets lighter tints; a light page gets deeper shades. */
    fun paletteFor(tokens: StyleTokens): Palette {
        val dark = isDark(tokens.base)
        val text = TEXT_KEYS.associateWith { key ->
            val base = Color(if (dark) DARK_TEXT[key] ?: DARK_TEXT.getValue("gray") else LIGHT_TEXT[key] ?: LIGHT_TEXT.getValue("gray"))
            // Nothing on a page is allowed below the spec's 4.5:1 for text.
            Ink.readableInk(base, tokens.base, minimum = 4.5)
        }
        val highlight = HIGHLIGHT_KEYS.associateWith { key ->
            val rgb = HIGHLIGHT_RGB[key] ?: HIGHLIGHT_RGB.getValue("yellow")
            // Dark pages get a translucent wash; light pages a soft solid.
            if (dark) Color(rgb.toInt()).copy(alpha = 0.35f) else Color(mixWithWhite(rgb.toInt(), 0.55f))
        }
        return Palette(text, highlight)
    }

    /**
     * The body as the editor should draw it. [baseSize] and [baseLineHeight] are the style's body
     * metrics; heading sizes are multiples of them, as the spec sets out.
     */
    fun annotated(
        body: String,
        rich: RichText,
        tokens: StyleTokens,
        baseSize: TextUnit,
        baseLineHeight: TextUnit,
        searchMatches: List<IntRange> = emptyList()
    ): AnnotatedString {
        val clean = rich.normalised(body.length)
        val palette = paletteFor(tokens)
        val builder = AnnotatedString.Builder(body)

        for (span in clean.inline) {
            val style = when (span.type) {
                InlineType.BOLD -> SpanStyle(fontWeight = FontWeight.SemiBold)
                InlineType.ITALIC -> SpanStyle(fontStyle = FontStyle.Italic)
                InlineType.UNDERLINE -> SpanStyle(textDecoration = TextDecoration.Underline)
                InlineType.STRIKE -> SpanStyle(textDecoration = TextDecoration.LineThrough)
                InlineType.CODE -> SpanStyle(
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    background = tokens.chipFill
                )
                InlineType.SUPERSCRIPT -> SpanStyle(baselineShift = BaselineShift.Superscript)
                InlineType.SUBSCRIPT -> SpanStyle(baselineShift = BaselineShift.Subscript)
                InlineType.HIGHLIGHT -> SpanStyle(
                    background = palette.highlight[span.value] ?: palette.highlight.getValue("yellow")
                )
                InlineType.FOREGROUND -> SpanStyle(
                    color = palette.text[span.value] ?: palette.text.getValue("gray")
                )
                InlineType.SIZE -> SpanStyle(fontSize = sizeFor(span.value, baseSize))
                InlineType.LINK -> SpanStyle(
                    color = tokens.acc,
                    textDecoration = TextDecoration.Underline
                )
            }
            builder.addStyle(style, span.start, span.end)
        }

        for (block in clean.blocks) {
            val style = when (block.type) {
                BlockType.HEADING_1 -> SpanStyle(fontSize = baseSize * 1.6f, fontWeight = FontWeight.SemiBold)
                BlockType.HEADING_2 -> SpanStyle(fontSize = baseSize * 1.35f, fontWeight = FontWeight.SemiBold)
                BlockType.HEADING_3 -> SpanStyle(
                    fontSize = if (baseSize < 18.sp) 18.sp else baseSize * 1.15f,
                    fontWeight = FontWeight.SemiBold
                )
                BlockType.CODE_BLOCK -> SpanStyle(
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    background = tokens.chipFill,
                    color = tokens.text
                )
                BlockType.QUOTE -> SpanStyle(color = tokens.sub, fontStyle = FontStyle.Italic)
                BlockType.DIVIDER -> SpanStyle(color = tokens.chipBorder)
                BlockType.BULLET, BlockType.NUMBERED -> SpanStyle(color = tokens.text)
                BlockType.PARAGRAPH -> SpanStyle(color = tokens.text)
            }
            builder.addStyle(style, block.start, block.end)
            val paragraph = androidx.compose.ui.text.ParagraphStyle(
                textAlign = alignFor(block.align),
                lineHeight = when (block.lineSpacing) {
                    1.0f, 1.3f, 1.6f -> baseLineHeight * block.lineSpacing!!
                    else -> baseLineHeight
                }
            )
            builder.addStyle(paragraph, block.start, block.end)
        }

        // Find and replace marks its matches on the page, in the style's own accent at 35%.
        for (match in searchMatches) {
            val start = match.first.coerceIn(0, body.length)
            val end = (match.last + 1).coerceIn(0, body.length)
            if (end > start) {
                builder.addStyle(
                    SpanStyle(background = tokens.acc.copy(alpha = 0.35f)),
                    start,
                    end
                )
            }
        }

        return builder.toAnnotatedString()
    }

    private fun sizeFor(key: String?, base: TextUnit): TextUnit = when (key) {
        "small" -> base * 0.85f
        "large" -> base * 1.25f
        "huge" -> base * 1.5f
        else -> base
    }

    private fun alignFor(key: String?): androidx.compose.ui.text.style.TextAlign =
        when (key) {
            "center" -> androidx.compose.ui.text.style.TextAlign.Center
            "end" -> androidx.compose.ui.text.style.TextAlign.End
            "justify" -> androidx.compose.ui.text.style.TextAlign.Justify
            else -> androidx.compose.ui.text.style.TextAlign.Start
        }

    fun isDark(page: Color): Boolean = Ink.luminance(Ink.argb(page)) < 0.5

    private fun mixWithWhite(rgb: Int, amount: Float): Int {
        val r = ((rgb shr 16) and 0xFF)
        val g = ((rgb shr 8) and 0xFF)
        val b = (rgb and 0xFF)
        fun mix(c: Int) = (c + ((255 - c) * amount)).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (mix(r) shl 16) or (mix(g) shl 8) or mix(b)
    }

    val TEXT_KEYS = listOf("red", "orange", "yellow", "green", "teal", "blue", "purple", "pink", "gray")
    val HIGHLIGHT_KEYS = listOf("yellow", "green", "blue", "pink", "orange", "purple")

    /** Deeper shades for a light page. */
    private val LIGHT_TEXT = mapOf(
        "red" to 0xFFA32D2D,
        "orange" to 0xFF9A4B12,
        "yellow" to 0xFF7A5A00,
        "green" to 0xFF2F6B2F,
        "teal" to 0xFF0F6B62,
        "blue" to 0xFF1F5FA8,
        "purple" to 0xFF5B3FA8,
        "pink" to 0xFFA3306E,
        "gray" to 0xFF5A5A5A
    )

    /** Lighter tints for a dark page. */
    private val DARK_TEXT = mapOf(
        "red" to 0xFFF09595,
        "orange" to 0xFFF5B27A,
        "yellow" to 0xFFF2D06B,
        "green" to 0xFF97C459,
        "teal" to 0xFF5DCAA5,
        "blue" to 0xFF85B7EB,
        "purple" to 0xFFB5A9EC,
        "pink" to 0xFFED93B1,
        "gray" to 0xFFB4B4B4
    )

    private val HIGHLIGHT_RGB: Map<String, Long> = mapOf(
        "yellow" to 0xFFFAC775,
        "green" to 0xFF9FE1CB,
        "blue" to 0xFFB5D4F4,
        "pink" to 0xFFF4C0D1,
        "orange" to 0xFFF5C4B3,
        "purple" to 0xFFCECBF6
    )
}
package com.example.notely.ui.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.example.notely.domain.BlockType
import com.example.notely.domain.InlineType
import com.example.notely.domain.RichText
import com.example.notely.ui.styles.Ink
import com.example.notely.ui.styles.StyleTokens

/**
 * The formatting layer as the editor draws it: the note's plain body, plus the spans, turned into an
 * AnnotatedString. Every colour comes from the style — either its own tokens or a palette key mapped
 * against its page — so a style never needs a second palette and a colour change re-maps with it.
 */
object RichTextStyle {

    /** The concrete colours one style gives the semantic palette keys. */
    data class Palette(
        val text: Map<String, Color>,
        val highlight: Map<String, Color>
    )

    /** A dark page gets lighter tints; a light page gets deeper shades. */
    fun paletteFor(tokens: StyleTokens): Palette {
        val dark = isDark(tokens.base)
        val text = TEXT_KEYS.associateWith { key ->
            val base = Color(if (dark) DARK_TEXT[key] ?: DARK_TEXT.getValue("gray") else LIGHT_TEXT[key] ?: LIGHT_TEXT.getValue("gray"))
            // Nothing on a page is allowed below the spec's 4.5:1 for text.
            Ink.readableInk(base, tokens.base, minimum = 4.5)
        }
        val highlight = HIGHLIGHT_KEYS.associateWith { key ->
            val rgb = HIGHLIGHT_RGB[key] ?: HIGHLIGHT_RGB.getValue("yellow")
            // Dark pages get a translucent wash; light pages a soft solid.
            if (dark) Color(rgb.toInt()).copy(alpha = 0.35f) else Color(mixWithWhite(rgb.toInt(), 0.55f))
        }
        return Palette(text, highlight)
    }

    /**
     * The body as the editor should draw it. [baseSize] and [baseLineHeight] are the style's body
     * metrics; heading sizes are multiples of them, as the spec sets out.
     */
    fun annotated(
        body: String,
        rich: RichText,
        tokens: StyleTokens,
        baseSize: TextUnit,
        baseLineHeight: TextUnit,
        searchMatches: List<IntRange> = emptyList()
    ): AnnotatedString {
        val clean = rich.normalised(body.length)
        val palette = paletteFor(tokens)
        val builder = AnnotatedString.Builder(body)

        for (span in clean.inline) {
            val style = when (span.type) {
                InlineType.BOLD -> SpanStyle(fontWeight = FontWeight.SemiBold)
                InlineType.ITALIC -> SpanStyle(fontStyle = FontStyle.Italic)
                InlineType.UNDERLINE -> SpanStyle(textDecoration = TextDecoration.Underline)
                InlineType.STRIKE -> SpanStyle(textDecoration = TextDecoration.LineThrough)
                InlineType.CODE -> SpanStyle(
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    background = tokens.chipFill
                )
                InlineType.SUPERSCRIPT -> SpanStyle(baselineShift = BaselineShift.Superscript)
                InlineType.SUBSCRIPT -> SpanStyle(baselineShift = BaselineShift.Subscript)
                InlineType.HIGHLIGHT -> SpanStyle(
                    background = palette.highlight[span.value] ?: palette.highlight.getValue("yellow")
                )
                InlineType.FOREGROUND -> SpanStyle(
                    color = palette.text[span.value] ?: palette.text.getValue("gray")
                )
                InlineType.SIZE -> SpanStyle(fontSize = sizeFor(span.value, baseSize))
                InlineType.LINK -> SpanStyle(
                    color = tokens.acc,
                    textDecoration = TextDecoration.Underline
                )
            }
            builder.addStyle(style, span.start, span.end)
        }

        for (block in clean.blocks) {
            val style = when (block.type) {
                BlockType.HEADING_1 -> SpanStyle(fontSize = baseSize * 1.6f, fontWeight = FontWeight.SemiBold)
                BlockType.HEADING_2 -> SpanStyle(fontSize = baseSize * 1.35f, fontWeight = FontWeight.SemiBold)
                BlockType.HEADING_3 -> SpanStyle(
                    fontSize = if (baseSize < 18.sp) 18.sp else baseSize * 1.15f,
                    fontWeight = FontWeight.SemiBold
                )
                BlockType.CODE_BLOCK -> SpanStyle(
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    background = tokens.chipFill,
                    color = tokens.text
                )
                BlockType.QUOTE -> SpanStyle(color = tokens.sub, fontStyle = FontStyle.Italic)
                BlockType.DIVIDER -> SpanStyle(color = tokens.chipBorder)
                BlockType.BULLET, BlockType.NUMBERED -> SpanStyle(color = tokens.text)
                BlockType.PARAGRAPH -> SpanStyle(color = tokens.text)
            }
            builder.addStyle(style, block.start, block.end)
            val paragraph = androidx.compose.ui.text.ParagraphStyle(
                textAlign = alignFor(block.align),
                lineHeight = when (block.lineSpacing) {
                    1.0f, 1.3f, 1.6f -> baseLineHeight * block.lineSpacing!!
                    else -> baseLineHeight
                }
            )
            builder.addStyle(paragraph, block.start, block.end)
        }

        // Find and replace marks its matches on the page, in the style's own accent at 35%.
        for (match in searchMatches) {
            val start = match.first.coerceIn(0, body.length)
            val end = (match.last + 1).coerceIn(0, body.length)
            if (end > start) {
                builder.addStyle(
                    SpanStyle(background = tokens.acc.copy(alpha = 0.35f)),
                    start,
                    end
                )
            }
        }

        return builder.toAnnotatedString()
    }

    private fun sizeFor(key: String?, base: TextUnit): TextUnit = when (key) {
        "small" -> base * 0.85f
        "large" -> base * 1.25f
        "huge" -> base * 1.5f
        else -> base
    }

    private fun alignFor(key: String?): androidx.compose.ui.text.style.TextAlign =
        when (key) {
            "center" -> androidx.compose.ui.text.style.TextAlign.Center
            "end" -> androidx.compose.ui.text.style.TextAlign.End
            "justify" -> androidx.compose.ui.text.style.TextAlign.Justify
            else -> androidx.compose.ui.text.style.TextAlign.Start
        }

    fun isDark(page: Color): Boolean = Ink.luminance(Ink.argb(page)) < 0.5

    private fun mixWithWhite(rgb: Int, amount: Float): Int {
        val r = ((rgb shr 16) and 0xFF)
        val g = ((rgb shr 8) and 0xFF)
        val b = (rgb and 0xFF)
        fun mix(c: Int) = (c + ((255 - c) * amount)).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (mix(r) shl 16) or (mix(g) shl 8) or mix(b)
    }

    val TEXT_KEYS = listOf("red", "orange", "yellow", "green", "teal", "blue", "purple", "pink", "gray")
    val HIGHLIGHT_KEYS = listOf("yellow", "green", "blue", "pink", "orange", "purple")

    /** Deeper shades for a light page. */
    private val LIGHT_TEXT = mapOf(
        "red" to 0xFFA32D2D,
        "orange" to 0xFF9A4B12,
        "yellow" to 0xFF7A5A00,
        "green" to 0xFF2F6B2F,
        "teal" to 0xFF0F6B62,
        "blue" to 0xFF1F5FA8,
        "purple" to 0xFF5B3FA8,
        "pink" to 0xFFA3306E,
        "gray" to 0xFF5A5A5A
    )

    /** Lighter tints for a dark page. */
    private val DARK_TEXT = mapOf(
        "red" to 0xFFF09595,
        "orange" to 0xFFF5B27A,
        "yellow" to 0xFFF2D06B,
        "green" to 0xFF97C459,
        "teal" to 0xFF5DCAA5,
        "blue" to 0xFF85B7EB,
        "purple" to 0xFFB5A9EC,
        "pink" to 0xFFED93B1,
        "gray" to 0xFFB4B4B4
    )

    private val HIGHLIGHT_RGB: Map<String, Long> = mapOf(
        "yellow" to 0xFFFAC775,
        "green" to 0xFF9FE1CB,
        "blue" to 0xFFB5D4F4,
        "pink" to 0xFFF4C0D1,
        "orange" to 0xFFF5C4B3,
        "purple" to 0xFFCECBF6
    )
}
package com.example.notely.ui.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.example.notely.domain.BlockType
import com.example.notely.domain.InlineType
import com.example.notely.domain.RichText
import com.example.notely.ui.styles.Ink
import com.example.notely.ui.styles.StyleTokens

/**
 * The formatting layer as the editor draws it: the note's plain body, plus the spans, turned into an
 * AnnotatedString. Every colour comes from the style — either its own tokens or a palette key mapped
 * against its page — so a style never needs a second palette and a colour change re-maps with it.
 */
object RichTextStyle {

    /** The concrete colours one style gives the semantic palette keys. */
    data class Palette(
        val text: Map<String, Color>,
        val highlight: Map<String, Color>
    )

    /** A dark page gets lighter tints; a light page gets deeper shades. */
    fun paletteFor(tokens: StyleTokens): Palette {
        val dark = isDark(tokens.base)
        val text = TEXT_KEYS.associateWith { key ->
            val base = Color(if (dark) DARK_TEXT[key] ?: DARK_TEXT.getValue("gray") else LIGHT_TEXT[key] ?: LIGHT_TEXT.getValue("gray"))
            // Nothing on a page is allowed below the spec's 4.5:1 for text.
            Ink.readableInk(base, tokens.base, minimum = 4.5)
        }
        val highlight = HIGHLIGHT_KEYS.associateWith { key ->
            val rgb = HIGHLIGHT_RGB[key] ?: HIGHLIGHT_RGB.getValue("yellow")
            // Dark pages get a translucent wash; light pages a soft solid.
            if (dark) Color(rgb.toInt()).copy(alpha = 0.35f) else Color(mixWithWhite(rgb.toInt(), 0.55f))
        }
        return Palette(text, highlight)
    }

    /**
     * The body as the editor should draw it. [baseSize] and [baseLineHeight] are the style's body
     * metrics; heading sizes are multiples of them, as the spec sets out.
     */
    fun annotated(
        body: String,
        rich: RichText,
        tokens: StyleTokens,
        baseSize: TextUnit,
        baseLineHeight: TextUnit
    ): AnnotatedString {
        val clean = rich.normalised(body.length)
        val palette = paletteFor(tokens)
        val builder = AnnotatedString.Builder(body)

        for (span in clean.inline) {
            val style = when (span.type) {
                InlineType.BOLD -> SpanStyle(fontWeight = FontWeight.SemiBold)
                InlineType.ITALIC -> SpanStyle(fontStyle = FontStyle.Italic)
                InlineType.UNDERLINE -> SpanStyle(textDecoration = TextDecoration.Underline)
                InlineType.STRIKE -> SpanStyle(textDecoration = TextDecoration.LineThrough)
                InlineType.CODE -> SpanStyle(
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    background = tokens.chipFill
                )
                InlineType.SUPERSCRIPT -> SpanStyle(baselineShift = BaselineShift.Superscript)
                InlineType.SUBSCRIPT -> SpanStyle(baselineShift = BaselineShift.Subscript)
                InlineType.HIGHLIGHT -> SpanStyle(
                    background = palette.highlight[span.value] ?: palette.highlight.getValue("yellow")
                )
                InlineType.FOREGROUND -> SpanStyle(
                    color = palette.text[span.value] ?: palette.text.getValue("gray")
                )
                InlineType.SIZE -> SpanStyle(fontSize = sizeFor(span.value, baseSize))
                InlineType.LINK -> SpanStyle(
                    color = tokens.acc,
                    textDecoration = TextDecoration.Underline
                )
            }
            builder.addStyle(style, span.start, span.end)
        }

        for (block in clean.blocks) {
            val style = when (block.type) {
                BlockType.HEADING_1 -> SpanStyle(fontSize = baseSize * 1.6f, fontWeight = FontWeight.SemiBold)
                BlockType.HEADING_2 -> SpanStyle(fontSize = baseSize * 1.35f, fontWeight = FontWeight.SemiBold)
                BlockType.HEADING_3 -> SpanStyle(
                    fontSize = if (baseSize < 18.sp) 18.sp else baseSize * 1.15f,
                    fontWeight = FontWeight.SemiBold
                )
                BlockType.CODE_BLOCK -> SpanStyle(
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    background = tokens.chipFill,
                    color = tokens.text
                )
                BlockType.QUOTE -> SpanStyle(color = tokens.sub, fontStyle = FontStyle.Italic)
                BlockType.DIVIDER -> SpanStyle(color = tokens.chipBorder)
                BlockType.BULLET, BlockType.NUMBERED -> SpanStyle(color = tokens.text)
                BlockType.PARAGRAPH -> SpanStyle(color = tokens.text)
            }
            builder.addStyle(style, block.start, block.end)
            val paragraph = androidx.compose.ui.text.ParagraphStyle(
                textAlign = alignFor(block.align),
                lineHeight = when (block.lineSpacing) {
                    1.0f, 1.3f, 1.6f -> baseLineHeight * block.lineSpacing!!
                    else -> baseLineHeight
                }
            )
            builder.addStyle(paragraph, block.start, block.end)
        }

        return builder.toAnnotatedString()
    }

    private fun sizeFor(key: String?, base: TextUnit): TextUnit = when (key) {
        "small" -> base * 0.85f
        "large" -> base * 1.25f
        "huge" -> base * 1.5f
        else -> base
    }

    private fun alignFor(key: String?): androidx.compose.ui.text.style.TextAlign =
        when (key) {
            "center" -> androidx.compose.ui.text.style.TextAlign.Center
            "end" -> androidx.compose.ui.text.style.TextAlign.End
            "justify" -> androidx.compose.ui.text.style.TextAlign.Justify
            else -> androidx.compose.ui.text.style.TextAlign.Start
        }

    fun isDark(page: Color): Boolean = Ink.luminance(Ink.argb(page)) < 0.5

    private fun mixWithWhite(rgb: Int, amount: Float): Int {
        val r = ((rgb shr 16) and 0xFF)
        val g = ((rgb shr 8) and 0xFF)
        val b = (rgb and 0xFF)
        fun mix(c: Int) = (c + ((255 - c) * amount)).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (mix(r) shl 16) or (mix(g) shl 8) or mix(b)
    }

    val TEXT_KEYS = listOf("red", "orange", "yellow", "green", "teal", "blue", "purple", "pink", "gray")
    val HIGHLIGHT_KEYS = listOf("yellow", "green", "blue", "pink", "orange", "purple")

    /** Deeper shades for a light page. */
    private val LIGHT_TEXT = mapOf(
        "red" to 0xFFA32D2D,
        "orange" to 0xFF9A4B12,
        "yellow" to 0xFF7A5A00,
        "green" to 0xFF2F6B2F,
        "teal" to 0xFF0F6B62,
        "blue" to 0xFF1F5FA8,
        "purple" to 0xFF5B3FA8,
        "pink" to 0xFFA3306E,
        "gray" to 0xFF5A5A5A
    )

    /** Lighter tints for a dark page. */
    private val DARK_TEXT = mapOf(
        "red" to 0xFFF09595,
        "orange" to 0xFFF5B27A,
        "yellow" to 0xFFF2D06B,
        "green" to 0xFF97C459,
        "teal" to 0xFF5DCAA5,
        "blue" to 0xFF85B7EB,
        "purple" to 0xFFB5A9EC,
        "pink" to 0xFFED93B1,
        "gray" to 0xFFB4B4B4
    )

    private val HIGHLIGHT_RGB: Map<String, Long> = mapOf(
        "yellow" to 0xFFFAC775,
        "green" to 0xFF9FE1CB,
        "blue" to 0xFFB5D4F4,
        "pink" to 0xFFF4C0D1,
        "orange" to 0xFFF5C4B3,
        "purple" to 0xFFCECBF6
    )
}
