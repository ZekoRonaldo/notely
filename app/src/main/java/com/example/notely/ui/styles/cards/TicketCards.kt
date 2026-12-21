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

private val unusedStroke = Stroke(1f)
