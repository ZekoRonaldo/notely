package com.example.notely.ui.cards.styles

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.notely.domain.CardStyleId
import com.example.notely.ui.cards.NoteCardCallbacks
import com.example.notely.ui.cards.NoteCardData
import com.example.notely.ui.cards.NoteCardStyle
import com.example.notely.ui.cards.NoteCardTokens
import com.example.notely.ui.cards.cardClick
import com.example.notely.ui.cards.isolated
import com.example.notely.ui.cards.formatCardDay
import com.example.notely.ui.cards.formatCardMonth
import com.example.notely.ui.cards.formatCardWeekday
import com.example.notely.ui.theme.LocalIsDarkTheme

/** A stub with the date, a perforated divider, and the note on the tear-off side. */
object TicketCard : NoteCardStyle {
    override val id = CardStyleId.TICKET.id
    override val label = CardStyleId.TICKET.label

    @Composable
    override fun Render(data: NoteCardData, callbacks: NoteCardCallbacks, modifier: Modifier) {
        val t = NoteCardTokens.Ticket
        val dark = LocalIsDarkTheme.current
        val page = if (dark) NoteCardTokens.Chrome.darkBackground else NoteCardTokens.Chrome.lightBackground
        val shape = RoundedCornerShape(t.radius)
        Box(
            modifier
                .fillMaxWidth()
                .clip(shape)
                .background(t.bodyFill)
                .border(t.borderWidth, t.border, shape)
                .cardClick(callbacks)
        ) {
            Row(Modifier.fillMaxWidth()) {
            Column(
                Modifier
                    .width(t.stubWidth)
                    .fillMaxHeight()
                    .background(t.stubFill)
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = isolated(formatCardMonth(data.updatedAt)),
                    color = t.stubText,
                    fontSize = t.monthSize,
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.sp,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = isolated(formatCardDay(data.updatedAt)),
                    color = t.stubText,
                    fontSize = t.daySize,
                    lineHeight = t.daySize,
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = isolated(formatCardWeekday(data.updatedAt)),
                    color = t.stubText,
                    fontSize = t.weekdaySize,
                    fontFamily = FontFamily.SansSerif,
                    textAlign = TextAlign.Center
                )
            }
            // The perforation: a dashed line with a notch cut at each end.
            Box(
                Modifier
                    .width(t.dividerWidth)
                    .fillMaxHeight()
                    .drawBehind {
                        val dash = t.dash.toPx()
                        var y = 0f
                        while (y < size.height) {
                            drawLine(
                                color = t.divider,
                                start = Offset(size.width / 2f, y),
                                end = Offset(size.width / 2f, minOf(y + dash, size.height)),
                                strokeWidth = size.width
                            )
                            y += dash * 2
                        }
                        val r = t.notch.toPx() / 2f
                        drawCircle(page, r, Offset(size.width / 2f, 0f))
                        drawCircle(page, r, Offset(size.width / 2f, size.height))
                    }
            )
            Column(
                Modifier
                    .weight(1f)
                    .background(t.bodyFill)
                    .padding(horizontal = t.bodyPaddingH, vertical = t.bodyPaddingV)
            ) {
                Text(
                    text = isolated((data.category ?: "Note") + " - " + formatCardDate(data.updatedAt)),
                    color = t.eyebrow,
                    fontSize = t.eyebrowSize,
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = data.title.ifBlank { "Untitled" },
                    color = t.title,
                    fontSize = t.titleSize,
                    lineHeight = t.titleSize * 1.25f,
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Medium,
                    maxLines = NoteCardTokens.Type.titleMaxLines,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 6.dp)
                )
                val body = if (data.locked) "Locked note" else data.body
                if (body.isNotBlank()) {
                    Text(
                        text = body,
                        color = t.body,
                        fontSize = t.bodySize,
                        lineHeight = t.bodySize * 1.4f,
                        fontFamily = FontFamily.SansSerif,
                        maxLines = NoteCardTokens.Type.bodyMaxLines,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
            }
            // The perforation is painted last, on top of both halves, so the notches read as cut out.
            Canvas(Modifier.matchParentSize()) {
                val dividerX = if (layoutDirection == LayoutDirection.Ltr) {
                    t.stubWidth.toPx() + t.dividerWidth.toPx() / 2f
                } else {
                    size.width - t.stubWidth.toPx() - t.dividerWidth.toPx() / 2f
                }
                val radius = t.notch.toPx() / 2f
                drawCircle(page, radius, Offset(dividerX, 0f))
                drawCircle(page, radius, Offset(dividerX, size.height))
            }
        }
    }
}

private fun formatCardDate(millis: Long): String = com.example.notely.ui.cards.formatCardDate(millis)
