package com.example.notely.ui.styles

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The five families the thirteen styles come from. The family decides the shape language (glass
 * panels, magazine paper, aurora glow, terminal window, ticket), the style decides the colours and
 * the words it prints. Card and editor both read from the same [StyleTokens], which is what keeps
 * the outside and the inside of a note looking like one design.
 */
enum class StyleFamily { GLASS, EDITORIAL, AURORA, TERMINAL, TICKET, PLAIN }

/** Where a backdrop circle hangs from. Offsets are measured from that corner. */
enum class BlobAnchor { TOP_START, TOP_END, BOTTOM_START, BOTTOM_END, FREE }

/**
 * One translucent or solid shape in a backdrop. The card draws these at their own size; the editor
 * draws the same list scaled up by [BackdropScale], so the decoration keeps its proportions.
 */
data class Blob(
    val color: Color,
    val size: Dp,
    val anchor: BlobAnchor,
    val dx: Dp = 0.dp,
    val dy: Dp = 0.dp,
    /** Free anchors position from the top-left corner instead. */
    val x: Dp = 0.dp,
    val y: Dp = 0.dp
)

/** A single star dot in the dream journal backdrop. */
data class Star(val x: Dp, val y: Dp, val size: Dp, val color: Color)

/**
 * Everything a style is allowed to draw with: colours, radii, paddings, type, decoration and the
 * chrome the editor borrows. No composable holds a hex value; it reads one from here.
 */
data class StyleTokens(
    val id: String,
    val label: String,
    val family: StyleFamily,
    /** True for the styles that keep a dark identity even in the light app theme. */
    val fixedDark: Boolean,
    val base: Color,
    val text: Color,
    val sub: Color,
    val acc: Color,
    val chipFill: Color,
    val chipBorder: Color,
    val chipText: Color,
    val radius: Dp,
    val padH: Dp,
    val padV: Dp,
    val borderColor: Color,
    val borderWidth: Dp,
    val panelFill: Color,
    val panelBorder: Color,
    val panelRadius: Dp,
    val panelPad: Dp,
    val titleFont: FontFamily,
    val bodyFont: FontFamily,
    val titleWeight: FontWeight,
    val titleSize: TextUnit,
    val titleLineHeight: TextUnit,
    val bodySize: TextUnit,
    val bodyLineHeight: TextUnit,
    val metaSize: TextUnit,
    val eyebrowSize: TextUnit,
    val eyebrowSpacing: TextUnit,
    val eyebrowColor: Color,
    val hint: Color,
    val caret: Color,
    val selection: Color,
    val barFill: Color,
    val barText: Color,
    val toolbarFill: Color,
    val toolbarBorder: Color,
    val toolbarRadius: Dp,
    val decoration: Decoration,
    /** Editor sizes, already on the spec's scale (title +4, body 16-17, mono 13-14). */
    val editorTitleSize: TextUnit,
    val editorBodySize: TextUnit,
    val editorBodyLineHeight: TextUnit,
    val authorStyle: FontStyle = FontStyle.Normal,
    val accent2: Color = acc
)

/** The shapes behind a card. Empty for the styles whose surface is the design. */
data class Decoration(
    val blobs: List<Blob> = emptyList(),
    val stars: List<Star> = emptyList(),
    val spineWidth: Dp = 0.dp,
    val spineColor: Color = Color.Transparent,
    val topBorder: Dp = 0.dp,
    val topBorderColor: Color = Color.Transparent,
    val moon: Boolean = false,
    val barcode: Boolean = false
)

/** How much larger the editor draws the card's backdrop. */
const val BackdropScale = 1.35f

/**
 * Builds a token set, so each style below only states what makes it different and everything else
 * comes from one default. Every ink that is not the spec's own text colour is derived here with the
 * contrast rule, never typed by hand.
 */
@Suppress("LongParameterList")
internal fun tokens(
    id: String,
    label: String,
    family: StyleFamily,
    base: Color,
    text: Color,
    sub: Color,
    acc: Color,
    fixedDark: Boolean = false,
    chipFill: Color = Color.Transparent,
    chipBorder: Color = Color.Transparent,
    chipText: Color = sub,
    radius: Dp = 18.dp,
    padH: Dp = 18.dp,
    padV: Dp = 16.dp,
    borderColor: Color = Color.Transparent,
    borderWidth: Dp = 0.dp,
    panelFill: Color = Color.Transparent,
    panelBorder: Color = Color.Transparent,
    panelRadius: Dp = 18.dp,
    panelPad: Dp = 16.dp,
    titleFont: FontFamily = FontFamily.SansSerif,
    bodyFont: FontFamily = titleFont,
    titleWeight: FontWeight = FontWeight.Medium,
    titleSize: TextUnit = 22.sp,
    titleLineHeight: TextUnit = 28.sp,
    bodySize: TextUnit = 14.sp,
    bodyLineHeight: TextUnit = 21.sp,
    metaSize: TextUnit = 12.sp,
    eyebrowSize: TextUnit = 11.sp,
    eyebrowSpacing: TextUnit = 1.sp,
    eyebrowColor: Color = acc,
    hint: Color = text.copy(alpha = 0.55f),
    caret: Color = acc,
    selection: Color = acc.copy(alpha = 0.3f),
    barFill: Color = Color.Transparent,
    barText: Color = text,
    toolbarFill: Color = panelFill,
    toolbarBorder: Color = panelBorder,
    toolbarRadius: Dp = 24.dp,
    decoration: Decoration = Decoration(),
    editorTitleSize: TextUnit = (titleSize.value + 4).sp,
    editorBodySize: TextUnit = if (bodyFont == FontFamily.Monospace) 14.sp else 16.sp,
    editorBodyLineHeight: TextUnit = (editorBodySize.value * 1.6f).sp,
    authorStyle: FontStyle = FontStyle.Normal,
    accent2: Color = acc
): StyleTokens = StyleTokens(
    id = id,
    label = label,
    family = family,
    fixedDark = fixedDark,
    base = base,
    text = text,
    sub = sub,
    acc = acc,
    chipFill = chipFill,
    chipBorder = chipBorder,
    chipText = chipText,
    radius = radius,
    padH = padH,
    padV = padV,
    borderColor = borderColor,
    borderWidth = borderWidth,
    panelFill = panelFill,
    panelBorder = panelBorder,
    panelRadius = panelRadius,
    panelPad = panelPad,
    titleFont = titleFont,
    bodyFont = bodyFont,
    titleWeight = titleWeight,
    titleSize = titleSize,
    titleLineHeight = titleLineHeight,
    bodySize = bodySize,
    bodyLineHeight = bodyLineHeight,
    metaSize = metaSize,
    eyebrowSize = eyebrowSize,
    eyebrowSpacing = eyebrowSpacing,
    eyebrowColor = eyebrowColor,
    hint = hint,
    caret = caret,
    selection = selection,
    barFill = barFill,
    barText = barText,
    toolbarFill = toolbarFill,
    toolbarBorder = toolbarBorder,
    toolbarRadius = toolbarRadius,
    decoration = decoration,
    editorTitleSize = editorTitleSize,
    editorBodySize = editorBodySize,
    editorBodyLineHeight = editorBodyLineHeight,
    authorStyle = authorStyle,
    accent2 = accent2
)

/** The ink contrast rules, kept out of the styles so every style is measured the same way. */
object Ink {
    const val PAGE_LIGHT = 0xFFFFFBFE
    const val PAGE_DARK = 0xFF1C1B1F

    fun argb(color: Color): Long = color.toArgb().toLong() and 0xFFFFFFFFL

    fun contrastRatio(a: Long, b: Long): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    fun luminance(argb: Long): Double {
        fun channel(shift: Int): Double {
            val value = ((argb shr shift) and 0xFF).toDouble() / 255.0
            return if (value <= 0.03928) value / 12.92 else Math.pow((value + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }

    fun readableOn(background: Long): Long =
        if (contrastRatio(0xFF1C1B1F, background) >= contrastRatio(0xFFE6E1E5, background)) {
            0xFF1C1B1F
        } else {
            0xFFE6E1E5
        }

    /** [preferred] when it clears [minimum] against [page], otherwise the page's readable ink. */
    fun readableInk(preferred: Color, page: Color, minimum: Double = 3.0): Color {
        val pageArgb = argb(page)
        return if (contrastRatio(argb(preferred), pageArgb) >= minimum) {
            preferred
        } else {
            Color(readableOn(pageArgb))
        }
    }
}
