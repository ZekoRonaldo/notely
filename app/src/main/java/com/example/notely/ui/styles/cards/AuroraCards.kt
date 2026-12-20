package com.example.notely.ui.styles.cards

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.notely.ui.styles.NoteCardCallbacks
import com.example.notely.ui.styles.NoteCardData
import com.example.notely.ui.styles.StyleCard
import com.example.notely.ui.styles.StyleSurface
import com.example.notely.ui.styles.StyleTokens
import com.example.notely.ui.styles.cardClick
import com.example.notely.ui.styles.cardSemantics
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** The four aurora styles: a dark sky, flat glows, and one piece of live data on the card. */

object AuroraDarkCard : StyleCard {
    override val id = "aurora_dark"

    @Composable
    override fun Render(
        data: NoteCardData,
        tokens: StyleTokens,
        callbacks: NoteCardCallbacks,
        modifier: Modifier
    ) {
        StyleSurface(tokens, modifier = modifier.cardSemantics(data).cardClick(callbacks)) {
            Column(Modifier.padding(tokens.padH)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryChip(data.category, tokens)
                    if (data.pinned) {
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = null,
                            tint = tokens.text,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Spacer(Modifier.height(36.dp))
                Text(
                    text = data.title.ifBlank { "Untitled note" },
                    color = tokens.text,
                    fontSize = tokens.titleSize,
                    lineHeight = tokens.titleLineHeight,
                    fontWeight = tokens.titleWeight,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(8.dp))
                if (data.locked) {
                    LockedRow(tokens)
                } else {
                    Text(
                        text = data.preview.ifBlank { "No text yet" },
                        color = if (data.preview.isBlank()) tokens.hint else tokens.sub,
                        fontSize = tokens.bodySize,
                        lineHeight = tokens.bodyLineHeight,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (data.checklistTotal > 0) {
                    Spacer(Modifier.height(14.dp))
                    ProgressBar(
                        progress = data.checklistDone.toFloat() / data.checklistTotal,
                        track = Color(0xFF26305A),
                        fill = tokens.acc
                    )
                }
            }
        }
    }
}

object AuroraRingCard : StyleCard {
    override val id = "aurora_ring"

    @Composable
    override fun Render(
        data: NoteCardData,
        tokens: StyleTokens,
        callbacks: NoteCardCallbacks,
        modifier: Modifier
    ) {
        val percent = ringPercent(data)
        StyleSurface(tokens, modifier = modifier.cardSemantics(data).cardClick(callbacks)) {
            Row(
                Modifier.padding(tokens.padH),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Ring(percent = percent, size = 84.dp, stroke = 8.dp, tokens = tokens, labelSize = 18.sp)
                Column(Modifier.weight(1f)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "GOAL",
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
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = data.title.ifBlank { "Untitled note" },
                        color = tokens.text,
                        fontSize = tokens.titleSize,
                        lineHeight = tokens.titleLineHeight,
                        fontWeight = tokens.titleWeight,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (data.locked) "Locked note" else data.preview.ifBlank { "No text yet" },
                        color = tokens.sub,
                        fontSize = tokens.bodySize,
                        lineHeight = tokens.bodyLineHeight,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

object DreamJournalCard : StyleCard {
    override val id = "dream_journal"

    @Composable
    override fun Render(
        data: NoteCardData,
        tokens: StyleTokens,
        callbacks: NoteCardCallbacks,
        modifier: Modifier
    ) {
        StyleSurface(tokens, modifier = modifier.cardSemantics(data).cardClick(callbacks)) {
            Column(Modifier.padding(tokens.padH)) {
                Row(
                    Modifier.fillMaxWidth(),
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
                Spacer(Modifier.height(34.dp))
                Text(
                    text = data.title.ifBlank { "Untitled note" },
                    color = tokens.text,
                    fontSize = tokens.titleSize,
                    lineHeight = tokens.titleLineHeight,
                    fontWeight = tokens.titleWeight,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (data.locked) "Locked note" else data.preview.ifBlank { "No text yet" },
                    color = if (data.preview.isBlank()) tokens.hint else tokens.sub,
                    fontSize = tokens.bodySize,
                    lineHeight = tokens.bodyLineHeight,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                data.meta.sleepMinutes?.let { minutes ->
                    Spacer(Modifier.height(10.dp))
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
        }
    }
}

object HabitStreakCard : StyleCard {
    override val id = "habit_streak"

    @Composable
    override fun Render(
        data: NoteCardData,
        tokens: StyleTokens,
        callbacks: NoteCardCallbacks,
        modifier: Modifier
    ) {
        val days = weekDays(data)
        StyleSurface(tokens, modifier = modifier.cardSemantics(data).cardClick(callbacks)) {
            Column(Modifier.padding(tokens.padH)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = data.title.ifBlank { "Untitled note" },
                        color = tokens.text,
                        fontSize = tokens.titleSize,
                        lineHeight = tokens.titleLineHeight,
                        fontWeight = tokens.titleWeight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Flame(tokens.accent2, Modifier.size(20.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${streak(data.meta.days)} days",
                        color = tokens.accent2,
                        fontSize = 14.sp
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    days.forEach { day ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = day.letter,
                                color = if (day.done) tokens.acc else if (day.today) tokens.accent2 else HabitFutureInk,
                                fontSize = 11.sp
                            )
                            Spacer(Modifier.height(4.dp))
                            HabitDot(day, tokens, 30.dp)
                        }
                    }
                }
            }
        }
    }
}

data class HabitDay(val letter: String, val done: Boolean, val today: Boolean)

/** The spec's future-day letter colour for habit streak. */
val HabitFutureInk = Color(0xFF6F78A8)

fun weekDays(data: NoteCardData): List<HabitDay> {
    val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    // One letter per day, in the same order the week is drawn, so the row cannot overflow.
    val letters = listOf("M", "T", "W", "T", "F", "S", "S")
    val calendar = Calendar.getInstance()
    val todayKey = format.format(calendar.time)
    // Start from Monday of the current week, so the row reads the same every day.
    while (calendar.get(Calendar.DAY_OF_WEEK) != Calendar.MONDAY) {
        calendar.add(Calendar.DAY_OF_MONTH, -1)
    }
    return List(7) { index ->
        val key = format.format(calendar.time)
        val day = HabitDay(
            letter = letters[index],
            done = data.meta.days.contains(key),
            today = key == todayKey
        )
        calendar.add(Calendar.DAY_OF_MONTH, 1)
        day
    }
}

/** Consecutive marked days ending today or yesterday. */
fun streak(days: List<String>): Int {
    if (days.isEmpty()) return 0
    val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val set = days.toSet()
    val calendar = Calendar.getInstance()
    if (!set.contains(format.format(calendar.time))) {
        calendar.add(Calendar.DAY_OF_MONTH, -1)
    }
    var count = 0
    while (set.contains(format.format(calendar.time))) {
        count++
        calendar.add(Calendar.DAY_OF_MONTH, -1)
    }
    return count
}

@Composable
fun HabitDot(day: HabitDay, tokens: StyleTokens, size: Dp) {
    when {
        day.done -> Box(
            Modifier
                .size(size)
                .background(tokens.acc, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.Check,
                contentDescription = null,
                tint = tokens.base,
                modifier = Modifier.size(size * 0.55f)
            )
        }
        day.today -> Box(
            Modifier
                .size(size - 4.dp)
                .border(2.dp, tokens.accent2, CircleShape)
        )
        else -> Box(
            Modifier
                .size(size)
                .background(Color(0xFF1B2342), CircleShape)
        )
    }
}

/** The flame beside the streak count, drawn from two curves so no image is needed. */
@Composable
fun Flame(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.5f, 0f)
            cubicTo(w * 0.85f, h * 0.35f, w * 0.9f, h * 0.6f, w * 0.75f, h * 0.8f)
            cubicTo(w * 0.62f, h * 1.0f, w * 0.38f, h * 1.0f, w * 0.25f, h * 0.8f)
            cubicTo(w * 0.1f, h * 0.6f, w * 0.2f, h * 0.3f, w * 0.5f, 0f)
            close()
        }
        drawPath(path, color)
    }
}

/** The progress bar shared by the aurora cards. */
@Composable
fun ProgressBar(progress: Float, track: Color, fill: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(4.dp)
            .background(track, RoundedCornerShape(2.dp))
    ) {
        Box(
            Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(4.dp)
                .background(fill, RoundedCornerShape(2.dp))
        )
    }
}

/** The ring: a track circle and a progress arc starting at twelve o'clock. */
@Composable
fun Ring(
    percent: Int,
    size: Dp,
    stroke: Dp,
    tokens: StyleTokens,
    labelSize: androidx.compose.ui.unit.TextUnit
) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val strokePx = stroke.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            drawArc(
                color = Color(0xFF26305A),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = tokens.acc,
                startAngle = -90f,
                sweepAngle = 360f * (percent.coerceIn(0, 100) / 100f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Text(
            text = "$percent%",
            color = tokens.text,
            fontSize = labelSize,
            fontWeight = FontWeight.Medium
        )
    }
}

fun ringPercent(data: NoteCardData): Int = when {
    data.checklistTotal > 0 -> Math.round(100f * data.checklistDone / data.checklistTotal)
    data.meta.percent != null -> data.meta.percent.coerceIn(0, 100)
    else -> 0
}

@Composable
fun CategoryChip(category: String?, tokens: StyleTokens) {
    if (category.isNullOrBlank()) return
    Text(
        text = category.uppercase(),
        color = tokens.chipText,
        fontSize = tokens.eyebrowSize,
        modifier = Modifier
            .border(1.dp, tokens.chipBorder, RoundedCornerShape(20.dp))
            .padding(horizontal = 10.dp, vertical = 3.dp)
    )
}

@Composable
private fun LockedRow(tokens: StyleTokens) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Filled.Lock,
            contentDescription = null,
            tint = tokens.sub,
            modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text("Locked note", color = tokens.sub, fontSize = tokens.bodySize)
    }
}
