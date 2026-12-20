package com.example.notely.ui.styles.cards

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.notely.ui.styles.NoteCardCallbacks
import com.example.notely.ui.styles.NoteCardData
import com.example.notely.ui.styles.StyleCard
import com.example.notely.ui.styles.StyleSurface
import com.example.notely.ui.styles.StyleTokens
import com.example.notely.ui.styles.cardClick
import com.example.notely.ui.styles.cardSemantics
import com.example.notely.ui.styles.formatCardDay
import com.example.notely.ui.styles.formatCardMonth
import com.example.notely.ui.styles.formatCardTime
import com.example.notely.ui.styles.formatCardWeekday

/** The two ticket styles: a stub with a punched divider, and a boarding pass with a route. */

object TicketCard : StyleCard {
    override val id = "ticket"

    @Composable
    override fun Render(
        data: NoteCardData,
        tokens: StyleTokens,
        callbacks: NoteCardCallbacks,
        modifier: Modifier
    ) {
        val screen = MaterialTheme.colorScheme.background
        StyleSurface(tokens, modifier = modifier.cardSemantics(data).cardClick(callbacks)) {
            Row(Modifier.height(intrinsicSize = IntrinsicSize.Min)) {
                Column(
                    Modifier
                        .width(84.dp)
                        .fillMaxHeight()
                        .background(tokens.acc)
                        .padding(vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = formatCardMonth(data.updatedAt),
                        color = Color(0xFFE1F5EE),
                        fontSize = 11.sp,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = formatCardDay(data.updatedAt),
                        color = Color(0xFFE1F5EE),
                        fontSize = 32.sp,
                        lineHeight = 34.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = formatCardWeekday(data.updatedAt),
                        color = Color(0xFFE1F5EE),
                        fontSize = 11.sp
                    )
                }
                PunchedDivider(tokens, screen, Modifier.fillMaxHeight())
                Column(
                    Modifier
                        .weight(1f)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "REMINDER · ${formatCardTime(data.updatedAt)}",
                            color = tokens.eyebrowColor,
                            fontSize = tokens.eyebrowSize,
                            letterSpacing = 0.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (data.pinned) {
                            Icon(
                                Icons.Filled.Star,
                                contentDescription = null,
                                tint = tokens.acc,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = data.title.ifBlank { "Untitled note" },
                        color = tokens.text,
                        fontSize = tokens.titleSize,
                        lineHeight = tokens.titleLineHeight,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (data.locked) "Locked note" else data.preview.ifBlank { "No text yet" },
                        color = tokens.sub,
                        fontSize = tokens.bodySize,
                        lineHeight = tokens.bodyLineHeight,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

object BoardingPassCard : StyleCard {
    override val id = "boarding_pass"

    @Composable
    override fun Render(
        data: NoteCardData,
        tokens: StyleTokens,
        callbacks: NoteCardCallbacks,
        modifier: Modifier
    ) {
        StyleSurface(tokens, modifier = modifier.cardSemantics(data).cardClick(callbacks)) {
            Column {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(tokens.acc)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "BOARDING PASS",
                        color = Color(0xFFE6F1FB),
                        fontSize = 12.sp,
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Plane(Color(0xFFE6F1FB), Modifier.size(18.dp))
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Airport(
                        code = data.meta.fromCode ?: "---",
                        city = data.meta.fromCity ?: "City",
                        tokens = tokens,
                        align = TextAlign.Start
                    )
                    Box(Modifier.weight(1f)) {
                        DashedLine(
                            color = Color(0xFF85B7EB),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                        )
                        Box(
                            Modifier
                                .align(Alignment.Center)
                                .background(tokens.base, androidx.compose.foundation.shape.CircleShape)
                                .padding(2.dp)
                        ) {
                            Plane(Color(0xFF185FA5), Modifier.size(20.dp))
                        }
                    }
                    Airport(
                        code = data.meta.toCode ?: "---",
                        city = data.meta.toCity ?: "City",
                        tokens = tokens,
                        align = TextAlign.End
                    )
                }
                DashedLine(
                    color = Color(0xFFB5D4F4),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = listOfNotNull(
                                data.meta.gate?.let { "Gate $it" },
                                data.meta.date ?: formatCardDay(data.updatedAt) + " " + formatCardMonth(data.updatedAt),
                                data.meta.time ?: formatCardTime(data.updatedAt)
                            ).joinToString(" · "),
                            color = tokens.text,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = data.preview.ifBlank { "No text yet" },
                            color = tokens.sub,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Barcode(Color(0xFF042C53), Modifier.size(width = 66.dp, height = 30.dp))
                }
            }
        }
    }
}

@Composable
private fun Airport(code: String, city: String, tokens: StyleTokens, align: TextAlign) {
    Column(horizontalAlignment = if (align == TextAlign.Start) Alignment.Start else Alignment.End) {
        Text(
            text = code,
            color = tokens.text,
            fontSize = tokens.titleSize,
            lineHeight = tokens.titleLineHeight,
            fontWeight = FontWeight.Medium,
            textAlign = align
        )
        Text(text = city, color = Color(0xFF185FA5), fontSize = 11.sp, textAlign = align)
    }
}

@Composable
fun DashedLine(color: Color, modifier: Modifier = Modifier, strokeWidth: Float = 2f) {
    Canvas(modifier) {
        drawLine(
            color = color,
            start = Offset(0f, size.height / 2f),
            end = Offset(size.width, size.height / 2f),
            strokeWidth = strokeWidth.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))
        )
    }
}

/** The dashed divider between stub and body, with a half-circle notch punched at each end. */
@Composable
fun PunchedDivider(tokens: StyleTokens, screen: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.width(14.dp)) {
        val x = size.width / 2f
        drawLine(
            color = tokens.chipBorder,
            start = Offset(x, 0f),
            end = Offset(x, size.height),
            strokeWidth = 2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))
        )
        drawCircle(screen, radius = 7.dp.toPx(), center = Offset(x, 0f))
        drawCircle(screen, radius = 7.dp.toPx(), center = Offset(x, size.height))
    }
}

/** The decorative barcode, bars of fixed widths, no image asset. */
@Composable
fun Barcode(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val widths = listOf(2f, 2f, 1f, 3f, 3f, 2f)
        val gaps = listOf(2f, 3f, 2f, 2f, 3f, 2f)
        var x = 0f
        var index = 0
        while (x < size.width) {
            val bar = widths[index % widths.size].dp.toPx()
            drawRect(
                color,
                topLeft = Offset(x, 0f),
                size = Size(bar, size.height)
            )
            x += bar + gaps[index % gaps.size].dp.toPx()
            index++
        }
    }
}

/** A plane silhouette: fuselage, two wings and a tail, drawn as one path. */
@Composable
fun Plane(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.05f, h * 0.55f)
            lineTo(w * 0.45f, h * 0.42f)
            lineTo(w * 0.62f, h * 0.05f)
            lineTo(w * 0.72f, h * 0.08f)
            lineTo(w * 0.66f, h * 0.44f)
            lineTo(w * 0.95f, h * 0.5f)
            lineTo(w * 0.95f, h * 0.6f)
            lineTo(w * 0.66f, h * 0.62f)
            lineTo(w * 0.7f, h * 0.95f)
            lineTo(w * 0.6f, h * 0.96f)
            lineTo(w * 0.45f, h * 0.63f)
            lineTo(w * 0.05f, h * 0.65f)
            close()
        }
        drawPath(path, color)
    }
}

private val unusedStroke = Stroke(1f)
