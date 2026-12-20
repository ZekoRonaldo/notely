package com.example.notely.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.notely.ui.styles.NoteCardData
import com.example.notely.ui.styles.StyleTokens
import com.example.notely.ui.styles.cards.BugGlyph
import com.example.notely.ui.styles.cards.CategoryChip
import com.example.notely.ui.styles.cards.Flame
import com.example.notely.ui.styles.cards.HabitDot
import com.example.notely.ui.styles.cards.PunchedDivider
import com.example.notely.ui.styles.cards.Ring
import com.example.notely.ui.styles.cards.StarRow
import com.example.notely.ui.styles.cards.Waveform
import com.example.notely.ui.styles.cards.ringPercent
import com.example.notely.ui.styles.cards.slug
import com.example.notely.ui.styles.cards.streak
import com.example.notely.ui.styles.formatCardMonth
import com.example.notely.ui.styles.formatCardDay
import com.example.notely.ui.styles.formatCardTime
import com.example.notely.ui.styles.formatCardWeekday

/**
 * The first block of the editor: the card's own header, continued. Same eyebrow, chip, ring, stub,
 * window bar or route, drawn from the same tokens, at editor size. The editor puts this above the
 * title field, which is why a note opened for editing still looks like the card it came from.
 */
@Composable
fun EditorHeader(
    tokens: StyleTokens,
    data: NoteCardData,
    modifier: Modifier = Modifier
) {
    when (tokens.id) {
        "frosted_glass" -> Row(
            modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = (data.category ?: "Note").uppercase(),
                color = tokens.eyebrowColor,
                fontSize = tokens.eyebrowSize,
                letterSpacing = 0.6.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (data.pinned) {
                Icon(
                    Icons.Filled.Star,
                    contentDescription = null,
                    tint = tokens.text,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        "glass_dawn" -> Row(
            modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = formatCardTime(data.updatedAt),
                color = tokens.text,
                fontSize = 52.sp,
                lineHeight = 52.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = data.meta.period ?: com.example.notely.ui.styles.cards.periodOf(data.updatedAt),
                color = tokens.chipText,
                fontSize = 13.sp,
                modifier = Modifier
                    .background(tokens.chipFill, RoundedCornerShape(20.dp))
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }

        "glass_voice" -> Column {
            Text(
                text = "Voice note · ${data.title.ifBlank { "Untitled note" }}",
                color = Color(0xD9FFFFFF),
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(52.dp)
                        .background(Color.White, androidx.compose.foundation.shape.CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.material3.Icon(
                        androidx.compose.material.icons.Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = tokens.base,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(14.dp))
                Waveform(seed = data.id, played = 0.35f, modifier = Modifier.weight(1f))
            }
        }

        "editorial_magazine" -> Column {
            Row(
                modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = (data.category ?: "Note").uppercase(),
                    color = tokens.eyebrowColor,
                    fontSize = tokens.eyebrowSize,
                    letterSpacing = tokens.eyebrowSpacing,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "No. ${data.indexInCategory + 1}",
                    color = tokens.eyebrowColor,
                    fontSize = tokens.eyebrowSize,
                    letterSpacing = tokens.eyebrowSpacing
                )
            }
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(0.5.dp)
                    .background(tokens.text.copy(alpha = 0.4f))
            )
        }

        "book_review" -> Column {
            Text(
                text = "BOOK NOTES",
                color = tokens.eyebrowColor,
                fontSize = tokens.eyebrowSize,
                letterSpacing = tokens.eyebrowSpacing,
                fontWeight = FontWeight.Medium
            )
            data.meta.author?.let { author ->
                Spacer(Modifier.height(4.dp))
                Text(
                    text = author,
                    color = tokens.sub,
                    fontSize = 15.sp,
                    fontStyle = FontStyle.Italic
                )
            }
            if (data.meta.rating > 0) {
                Spacer(Modifier.height(6.dp))
                StarRow(data.meta.rating, tokens, size = 18)
            }
            Spacer(Modifier.height(10.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(0.5.dp)
                    .background(tokens.text.copy(alpha = 0.4f))
            )
        }

        "aurora_dark" -> Row(
            modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryChip(data.category ?: "Note", tokens)
            if (data.pinned) {
                Icon(
                    Icons.Filled.Star,
                    contentDescription = null,
                    tint = tokens.text,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        "aurora_ring" -> Row(verticalAlignment = Alignment.CenterVertically) {
            Ring(percent = ringPercent(data), size = 120.dp, stroke = 10.dp, tokens = tokens, labelSize = 26.sp)
            Spacer(Modifier.width(18.dp))
            Column {
                Text(
                    text = "GOAL",
                    color = tokens.eyebrowColor,
                    fontSize = tokens.eyebrowSize,
                    letterSpacing = 1.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = data.title.ifBlank { "Untitled note" },
                    color = tokens.text,
                    fontSize = tokens.titleSize,
                    fontWeight = tokens.titleWeight,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        "dream_journal" -> Column {
            Row(
                modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "DREAM JOURNAL",
                    color = tokens.eyebrowColor,
                    fontSize = tokens.eyebrowSize,
                    letterSpacing = 1.sp,
                    fontWeight = FontWeight.Medium
                )
                if (data.pinned) {
                    Icon(
                        Icons.Filled.Star,
                        contentDescription = null,
                        tint = tokens.text,
                        modifier = Modifier.size(14.dp)
                    )
                } else {
                    Spacer(Modifier.size(46.dp))
                }
            }
            data.meta.sleepMinutes?.let { minutes ->
                androidx.compose.foundation.layout.Spacer(Modifier.height(8.dp))
                Text(
                    text = "Slept ${minutes / 60}h ${minutes % 60}m",
                    color = tokens.chipText,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .border(1.dp, tokens.chipBorder, RoundedCornerShape(20.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        "habit_streak" -> Column {
            Row(
                modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = data.title.ifBlank { "Untitled note" },
                    color = tokens.text,
                    fontSize = 24.sp,
                    fontWeight = tokens.titleWeight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Flame(tokens.accent2, Modifier.size(22.dp))
                Spacer(Modifier.width(4.dp))
                Text("${streak(data.meta.days)} days", color = tokens.accent2, fontSize = 15.sp)
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                // The same week the card draws: one calculation, so the two cannot disagree.
                com.example.notely.ui.styles.cards.weekDays(data).forEach { day ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = day.letter,
                            color = if (day.done) tokens.acc else if (day.today) tokens.accent2 else com.example.notely.ui.styles.cards.HabitFutureInk,
                            fontSize = 12.sp
                        )
                        Spacer(Modifier.height(6.dp))
                        HabitDot(day = day, tokens = tokens, size = 40.dp)
                    }
                }
            }
        }

        "terminal" -> Row(
            modifier
                .fillMaxWidth()
                .background(tokens.barFill)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(0xFFF09595, 0xFFFAC775, 0xFF97C459).forEach { color ->
                Box(Modifier.size(9.dp).background(Color(color), androidx.compose.foundation.shape.CircleShape))
                Spacer(Modifier.width(6.dp))
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = slug(data.title) + ".md",
                color = tokens.barText,
                fontSize = 12.sp,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        "logcat" -> Row(
            modifier
                .fillMaxWidth()
                .background(tokens.barFill)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BugGlyph(tokens.barText, Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = "logcat · ${data.category ?: "app"}",
                color = tokens.barText,
                fontSize = 12.sp,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
            )
        }

        "ticket" -> Column {
            Text(
                text = "REMINDER · ${formatCardTime(data.updatedAt)}",
                color = tokens.eyebrowColor,
                fontSize = tokens.eyebrowSize,
                letterSpacing = 0.5.sp,
                fontWeight = FontWeight.Medium
            )
        }

        "boarding_pass" -> Column {
            Text(
                text = "BOARDING PASS",
                color = Color(0xFFE6F1FB),
                fontSize = 12.sp,
                letterSpacing = 1.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

/**
 * The top of an editor, used by the debug gallery so the card and the editor can be judged side by
 * side. It draws the same backdrop, the same header and the same text roles the editor uses.
 */
@Composable
fun EditorPreview(
    tokens: StyleTokens,
    data: NoteCardData,
    modifier: Modifier = Modifier,
    height: androidx.compose.ui.unit.Dp = 380.dp
) {
    val screen = androidx.compose.material3.MaterialTheme.colorScheme.background
    Box(modifier.fillMaxWidth().height(height).background(tokens.base)) {
        com.example.notely.ui.styles.StyleBackdrop(
            tokens = tokens,
            scale = com.example.notely.ui.styles.BackdropScale,
            modifier = Modifier.fillMaxWidth().fillMaxHeight()
        )
        if (tokens.id == "ticket") {
            Row(Modifier.fillMaxWidth().fillMaxHeight()) {
                Column(
                    Modifier
                        .width(96.dp)
                        .fillMaxHeight()
                        .background(tokens.acc)
                        .padding(vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(formatCardMonth(data.updatedAt), color = Color(0xFFE1F5EE), fontSize = 11.sp)
                    Text(
                        formatCardDay(data.updatedAt),
                        color = Color(0xFFE1F5EE),
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(formatCardWeekday(data.updatedAt), color = Color(0xFFE1F5EE), fontSize = 11.sp)
                }
                PunchedDivider(tokens, screen, Modifier.fillMaxHeight())
                Column(Modifier.weight(1f).padding(16.dp)) {
                    EditorHeader(tokens, data)
                    Spacer(Modifier.height(8.dp))
                    PreviewTitle(tokens, data)
                    Spacer(Modifier.height(8.dp))
                    PreviewBody(tokens, data)
                }
            }
        } else {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                if (tokens.id == "boarding_pass") {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(tokens.acc, RoundedCornerShape(8.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "BOARDING PASS",
                            color = Color(0xFFE6F1FB),
                            fontSize = 12.sp,
                            letterSpacing = 1.sp
                        )
                        com.example.notely.ui.styles.cards.Plane(
                            Color(0xFFE6F1FB),
                            Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    RouteRow(tokens, data)
                    Spacer(Modifier.height(12.dp))
                    com.example.notely.ui.styles.cards.DashedLine(
                        color = Color(0xFFB5D4F4),
                        modifier = Modifier.fillMaxWidth().height(2.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = listOfNotNull(
                            data.meta.gate?.let { "Gate $it" },
                            data.meta.date,
                            data.meta.time
                        ).joinToString(" \u00B7 "),
                        color = Color(0xFF185FA5),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(12.dp))
                } else {
                    EditorHeader(tokens, data)
                    Spacer(Modifier.height(12.dp))
                }
                PreviewTitle(tokens, data)
                Spacer(Modifier.height(8.dp))
                PreviewBody(tokens, data)
                Spacer(Modifier.weight(1f))
                Text(
                    text = "Add a label",
                    color = tokens.hint,
                    fontSize = tokens.editorBodySize
                )
            }
        }
    }
}

@Composable
private fun PreviewTitle(tokens: StyleTokens, data: NoteCardData) {
    if (tokens.id == "aurora_ring" || tokens.id == "habit_streak") return
    Text(
        text = data.title.ifBlank { "Untitled note" },
        color = tokens.text,
        fontSize = tokens.editorTitleSize,
        lineHeight = tokens.titleLineHeight,
        fontFamily = tokens.titleFont,
        fontWeight = tokens.titleWeight,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun PreviewBody(tokens: StyleTokens, data: NoteCardData) {
    Text(
        text = data.preview.ifBlank { "Start writing…" },
        color = if (data.preview.isBlank()) tokens.hint else tokens.sub,
        fontSize = tokens.editorBodySize,
        lineHeight = tokens.editorBodyLineHeight,
        fontFamily = tokens.bodyFont,
        maxLines = 5,
        overflow = TextOverflow.Ellipsis
    )
}
