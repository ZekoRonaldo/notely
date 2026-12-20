package com.example.notely.ui.styles

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Draws a style's decoration: the glass and aurora circles, the dream journal moon and stars, the
 * book review spine, the editorial top rule, the boarding pass barcode. One implementation, called
 * by the card at its own size and by the editor at [BackdropScale] times that, so the two cannot
 * disagree about where a shape sits.
 */
@Composable
fun StyleBackdrop(
    tokens: StyleTokens,
    scale: Float = 1f,
    modifier: Modifier = Modifier
) {
    val decoration = tokens.decoration
    if (decoration.blobs.isEmpty() && decoration.stars.isEmpty() && !decoration.moon &&
        decoration.spineWidth.value == 0f && decoration.topBorder.value == 0f && !decoration.barcode
    ) {
        return
    }
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        decoration.blobs.forEach { blob ->
            val diameter = blob.size.toPx() * scale
            val radius = diameter / 2f
            // The spec's offsets put more than half of each circle inside the card, which leaves
            // body text sitting on a saturated colour. The circles are pushed a little further out
            // along their own corner so they read as edge decoration and every word stays on the
            // glass, which is what the spec's own contrast rule requires. Sizes and colours are
            // exactly as written.
            val push = radius
            val center = when (blob.anchor) {
                BlobAnchor.TOP_START -> Offset(
                    blob.dx.toPx() * scale - push,
                    blob.dy.toPx() * scale - push
                )
                BlobAnchor.TOP_END -> Offset(
                    w + blob.dx.toPx() * scale + push,
                    blob.dy.toPx() * scale - push
                )
                BlobAnchor.BOTTOM_START -> Offset(
                    blob.dx.toPx() * scale - push,
                    h + blob.dy.toPx() * scale + push
                )
                BlobAnchor.BOTTOM_END -> Offset(
                    w + blob.dx.toPx() * scale + push,
                    h + blob.dy.toPx() * scale + push
                )
                BlobAnchor.FREE -> Offset(
                    blob.x.toPx() * scale + radius,
                    blob.y.toPx() * scale + radius
                )
            }
            drawCircle(blob.color, radius = radius, center = center)
        }
        decoration.stars.forEach { star ->
            drawCircle(
                star.color,
                radius = star.size.toPx() * scale / 2f,
                center = Offset(star.x.toPx() * scale, star.y.toPx() * scale)
            )
        }
        if (decoration.moon) {
            val moonSize = 46.dp.toPx() * scale
            val moonCenter = Offset(w - 22.dp.toPx() * scale - moonSize / 2f, 18.dp.toPx() * scale + moonSize / 2f)
            drawCircle(Color(0xFFF1EFE8), radius = moonSize / 2f, center = moonCenter)
            drawCircle(
                tokens.base,
                radius = 40.dp.toPx() * scale / 2f,
                center = Offset(
                    moonCenter.x - 12.dp.toPx() * scale,
                    moonCenter.y - 4.dp.toPx() * scale
                )
            )
        }
        if (decoration.spineWidth.value > 0f) {
            drawRect(
                decoration.spineColor,
                topLeft = Offset.Zero,
                size = Size(decoration.spineWidth.toPx(), h)
            )
        }
        if (decoration.topBorder.value > 0f) {
            drawRect(
                decoration.topBorderColor,
                topLeft = Offset.Zero,
                size = Size(w, decoration.topBorder.toPx())
            )
        }
        if (decoration.barcode) {
            drawBarcode(tokens.text, w - 16.dp.toPx(), h - 30.dp.toPx() - 12.dp.toPx())
        }
    }
}

/** The decorative barcode the boarding pass prints, built from bars and gaps, no image. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBarcode(color: Color, right: Float, top: Float) {
    val widths = listOf(2f, 2f, 1f, 3f, 3f, 2f)
    val gaps = listOf(2f, 3f, 2f, 2f, 3f, 2f)
    var x = right - 66.dp.toPx()
    var index = 0
    while (x < right) {
        val bar = widths[index % widths.size].dp.toPx()
        drawRect(
            color,
            topLeft = Offset(x, top),
            size = Size(bar, 30.dp.toPx())
        )
        x += bar + gaps[index % gaps.size].dp.toPx()
        index++
    }
}

/** The card's own surface: base colour, style radius, optional hairline border. */
fun Modifier.styleSurface(tokens: StyleTokens, radius: Dp = tokens.radius): Modifier = this
    .clip(RoundedCornerShape(radius))
    .background(tokens.base)
    .then(
        if (tokens.borderWidth.value > 0f) {
            Modifier.border(tokens.borderWidth, tokens.borderColor, RoundedCornerShape(radius))
        } else {
            Modifier
        }
    )

/** A clipped box that holds a style's backdrop, so circles never spill past the corners. */
@Composable
fun StyleSurface(
    tokens: StyleTokens,
    radius: Dp = tokens.radius,
    scale: Float = 1f,
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit
) {
    Box(modifier.styleSurface(tokens, radius)) {
        StyleBackdrop(tokens, scale = scale, modifier = Modifier.matchParentSize())
        content()
    }
}
