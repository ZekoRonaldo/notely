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
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.notely.ui.styles.NoteCardCallbacks
import com.example.notely.ui.styles.NoteCardData
import com.example.notely.ui.styles.StyleCard
import com.example.notely.ui.styles.StyleSurface
import com.example.notely.ui.styles.StyleTokens
import com.example.notely.ui.styles.cardClick
import com.example.notely.ui.styles.cardSemantics
import com.example.notely.ui.styles.formatCardTime

/** The three glass styles: a coloured backdrop with flat circles, and a translucent panel on top. */

object FrostedGlassCard : StyleCard {
    override val id = "frosted_glass"

    @Composable
    override fun Render(
        data: NoteCardData,
        tokens: StyleTokens,
        callbacks: NoteCardCallbacks,
        modifier: Modifier
    ) {
        StyleSurface(tokens, modifier = modifier.cardSemantics(data).cardClick(callbacks)) {
            Box(
                Modifier
                    .padding(horizontal = tokens.padH, vertical = tokens.padV)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(tokens.panelRadius))
                    .background(tokens.panelFill)
                    .border(1.dp, tokens.panelBorder, RoundedCornerShape(tokens.panelRadius))
                    .padding(tokens.panelPad)
            ) {
                Column {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = data.category?.uppercase() ?: "NOTE",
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
                                modifier = Modifier.size(14.dp)
                            )
                        } else {
                            NoteGlyph(tokens.text, Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = data.title.ifBlank { "Untitled note" },
                        color = tokens.text,
                        fontSize = tokens.titleSize,
                        lineHeight = tokens.titleLineHeight,
                        fontWeight = tokens.titleWeight,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(6.dp))
                    PreviewText(data, tokens)
                }
            }
        }
    }
}

object GlassDawnCard : StyleCard {
    override val id = "glass_dawn"

    @Composable
    override fun Render(
        data: NoteCardData,
        tokens: StyleTokens,
        callbacks: NoteCardCallbacks,
        modifier: Modifier
    ) {
        StyleSurface(tokens, modifier = modifier.cardSemantics(data).cardClick(callbacks)) {
            Box(
                Modifier
                    .padding(horizontal = tokens.padH, vertical = tokens.padV)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(tokens.panelRadius))
                    .background(tokens.panelFill)
                    .border(1.dp, tokens.panelBorder, RoundedCornerShape(tokens.panelRadius))
                    .padding(tokens.panelPad)
            ) {
                Column {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = formatCardTime(data.updatedAt),
                            color = tokens.text,
                            fontSize = 40.sp,
                            lineHeight = 40.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (data.pinned) {
                                Icon(
                                    Icons.Filled.Star,
                                    contentDescription = null,
                                    tint = tokens.text,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(
                                text = data.meta.period ?: periodOf(data.updatedAt),
                                color = tokens.chipText,
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(tokens.chipFill)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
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
                        LockedLine(tokens)
                    } else if (data.checklistTotal > 0) {
                        ChecklistPreview(data, tokens)
                    } else {
                        PreviewText(data, tokens)
                    }
                }
            }
        }
    }
}

object GlassVoiceCard : StyleCard {
    override val id = "glass_voice"

    @Composable
    override fun Render(
        data: NoteCardData,
        tokens: StyleTokens,
        callbacks: NoteCardCallbacks,
        modifier: Modifier
    ) {
        StyleSurface(tokens, modifier = modifier.cardSemantics(data).cardClick(callbacks)) {
            Box(
                Modifier
                    .padding(horizontal = tokens.padH, vertical = tokens.padV)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(tokens.panelRadius))
                    .background(tokens.panelFill)
                    .border(1.dp, tokens.panelBorder, RoundedCornerShape(tokens.panelRadius))
                    .padding(tokens.panelPad)
            ) {
                Column {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Voice note · ${data.title.ifBlank { "Untitled note" }}",
                            color = Color(0xD9FFFFFF),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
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
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(44.dp)
                                .background(Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = tokens.base,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Waveform(seed = data.id, played = 0.35f, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("0:00", color = Color(0xCCFFFFFF), fontSize = 12.sp)
                        Text("0:38", color = Color(0xCCFFFFFF), fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

/** Twelve bars whose heights come from the note id, so the same note always draws the same shape. */
@Composable
fun Waveform(seed: String, played: Float, modifier: Modifier = Modifier, color: Color = Color.White) {
    val heights = remember(seed) { waveHeights(seed) }
    Canvas(modifier.height(34.dp)) {
        val bars = heights.size
        val gap = 3.dp.toPx()
        val barWidth = 3.dp.toPx()
        var x = 0f
        heights.forEachIndexed { index, fraction ->
            val barHeight = (10.dp.toPx() + (34.dp.toPx() - 10.dp.toPx()) * fraction)
            val isPlayed = index.toFloat() / bars <= played
            drawRoundRect(
                color = if (isPlayed) color else color.copy(alpha = 0.5f),
                topLeft = Offset(x, (34.dp.toPx() - barHeight) / 2f),
                size = Size(barWidth, barHeight),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
            x += barWidth + gap
        }
    }
}

private fun waveHeights(seed: String): List<Float> {
    var hash = seed.hashCode()
    return List(12) {
        hash = hash * 31 + 7
        val value = (hash and 0xFF) / 255f
        value
    }
}

@Composable
private fun PreviewText(data: NoteCardData, tokens: StyleTokens) {
    if (data.locked) {
        LockedLine(tokens)
        return
    }
    Text(
        text = data.preview.ifBlank { "No text yet" },
        color = if (data.preview.isBlank()) tokens.hint else tokens.sub,
        fontSize = tokens.bodySize,
        lineHeight = tokens.bodyLineHeight,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun LockedLine(tokens: StyleTokens) {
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

@Composable
private fun ChecklistPreview(data: NoteCardData, tokens: StyleTokens) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(minOf(3, data.checklistTotal)) { index ->
            val done = index < data.checklistDone
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(18.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (done) Color.White else Color.Transparent)
                        .border(1.5.dp, Color.White, RoundedCornerShape(6.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (done) {
                        Text("✓", color = tokens.base, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (index == 0) data.title.ifBlank { "Item" } else "Item ${index + 1}",
                    color = if (done) Color(0xBFFFFFFF) else tokens.text,
                    fontSize = tokens.bodySize,
                    textDecoration = if (done) TextDecoration.LineThrough else null,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Morning, afternoon or evening, from the note's own time. */
fun periodOf(millis: Long): String {
    val hour = java.util.Calendar.getInstance().apply { timeInMillis = millis }.get(java.util.Calendar.HOUR_OF_DAY)
    return when {
        hour < 12 -> "Morning"
        hour < 18 -> "Afternoon"
        else -> "Evening"
    }
}

/** A small document mark, drawn rather than imported, for the styles that want a glyph. */
@Composable
fun NoteGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.09f
        drawRoundRect(
            color = color.copy(alpha = 0.9f),
            topLeft = Offset(w * 0.2f, h * 0.1f),
            size = Size(w * 0.6f, h * 0.8f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.1f, w * 0.1f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(stroke)
        )
        repeat(3) { index ->
            val y = h * (0.38f + index * 0.18f)
            drawLine(
                color = color.copy(alpha = 0.9f),
                start = Offset(w * 0.32f, y),
                end = Offset(w * 0.68f, y),
                strokeWidth = stroke
            )
        }
    }
}
