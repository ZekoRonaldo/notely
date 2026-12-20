package com.example.notely.ui.styles.cards

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.notely.ui.styles.NoteCardCallbacks
import com.example.notely.ui.styles.NoteCardData
import com.example.notely.ui.styles.StyleCard
import com.example.notely.ui.styles.StyleSurface
import com.example.notely.ui.styles.StyleTokens
import com.example.notely.ui.styles.cardClick
import com.example.notely.ui.styles.cardSemantics
import com.example.notely.ui.styles.logLevelColor
import com.example.notely.ui.styles.parseLogLine
import com.example.notely.ui.styles.reduceMotion

/** The two terminal styles: a window with a title bar, and a log with a level badge per line. */

object TerminalCard : StyleCard {
    override val id = "terminal"

    @Composable
    override fun Render(
        data: NoteCardData,
        tokens: StyleTokens,
        callbacks: NoteCardCallbacks,
        modifier: Modifier
    ) {
        StyleSurface(tokens, modifier = modifier.cardSemantics(data).cardClick(callbacks)) {
            Column {
                WindowBar(tokens, data, dots = true)
                val cursor = blinkingCursor(tokens)
                Column(Modifier.padding(tokens.padH)) {
                    Text(
                        text = terminalBody(data, tokens, cursor),
                        fontFamily = FontFamily.Monospace,
                        fontSize = tokens.bodySize,
                        lineHeight = tokens.bodyLineHeight,
                        color = tokens.text,
                        maxLines = 6,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

object LogcatCard : StyleCard {
    override val id = "logcat"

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
                        .background(tokens.barFill)
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BugGlyph(tokens.barText, Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "logcat · ${data.category ?: "app"}",
                        color = tokens.barText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(Modifier.padding(tokens.padH)) {
                    val lines = data.preview.split("\n").filter { it.isNotBlank() }.take(5)
                    val shown = if (lines.isEmpty()) listOf("No log lines yet") else lines
                    shown.forEach { line ->
                        LogRow(line, tokens)
                    }
                }
            }
        }
    }
}

@Composable
private fun LogRow(line: String, tokens: StyleTokens) {
    val parsed = parseLogLine(line)
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (parsed.parsed) {
            Text(
                text = parsed.time.orEmpty(),
                color = Color(0xFF6E7681),
                fontFamily = FontFamily.Monospace,
                fontSize = tokens.bodySize,
                lineHeight = tokens.bodyLineHeight
            )
            Spacer(Modifier.width(6.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(logLevelColor(parsed.level ?: 'V')))
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = parsed.level.toString(),
                    color = tokens.base,
                    fontFamily = FontFamily.Monospace,
                    fontSize = tokens.bodySize
                )
            }
            Spacer(Modifier.width(6.dp))
            Text(
                text = parsed.tag.orEmpty(),
                color = Color(0xFF79C0FF),
                fontFamily = FontFamily.Monospace,
                fontSize = tokens.bodySize,
                lineHeight = tokens.bodyLineHeight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.width(6.dp))
        }
        // A log message wraps rather than losing its end: the line carries the message, and a
        // truncated message is the one thing a log reader cannot afford.
        Text(
            text = parsed.message,
            color = tokens.text,
            fontFamily = FontFamily.Monospace,
            fontSize = tokens.bodySize,
            lineHeight = tokens.bodyLineHeight,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

/** The window title bar both terminal styles share: three dots, then the file name. */
@Composable
fun WindowBar(tokens: StyleTokens, data: NoteCardData, dots: Boolean) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(tokens.barFill)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (dots) {
            listOf(0xFFF09595, 0xFFFAC775, 0xFF97C459).forEach { color ->
                Box(
                    Modifier
                        .size(9.dp)
                        .background(Color(color), CircleShape)
                )
                Spacer(Modifier.width(6.dp))
            }
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text = slug(data.title) + ".md",
            color = tokens.barText,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (data.pinned) {
            Icon(
                Icons.Filled.Star,
                contentDescription = null,
                tint = tokens.barText,
                modifier = Modifier.size(12.dp)
            )
        }
    }
}

/** Lines that start with a shell prompt print in the accent, and the last one carries the cursor. */
@Composable
private fun terminalBody(data: NoteCardData, tokens: StyleTokens, cursorAlpha: Float): androidx.compose.ui.text.AnnotatedString {
    val lines = data.preview.split("\n").filter { it.isNotBlank() }.ifEmpty { listOf("no notes yet") }
    return buildAnnotatedString {
        lines.forEachIndexed { index, line ->
            if (line.trimStart().startsWith("$") || line.trimStart().startsWith(">")) {
                withStyle(SpanStyle(color = tokens.sub)) { append(line) }
            } else {
                append(line)
            }
            if (index == lines.lastIndex) {
                withStyle(SpanStyle(color = tokens.acc.copy(alpha = cursorAlpha))) { append(" █") }
            } else {
                append("\n")
            }
        }
    }
}

/** The block cursor fades in and out, unless the phone asks for reduced motion. */
@Composable
private fun blinkingCursor(tokens: StyleTokens): Float {
    if (reduceMotion()) return 1f
    val transition = rememberInfiniteTransition(label = "cursor")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.2f,
        animationSpec = infiniteRepeatable(tween(1000), RepeatMode.Reverse),
        label = "cursorAlpha"
    )
    return alpha
}

/** A note title as a file name: lower case, words joined by dashes. */
fun slug(title: String): String {
    val cleaned = title.trim().lowercase().replace(Regex("[^a-z0-9\\u0600-\\u06FF]+"), "-").trim('-')
    return cleaned.ifBlank { "note" }
}

/** The logcat bug mark, drawn from a body and two antennae. */
@Composable
fun BugGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val body = androidx.compose.ui.graphics.Path().apply {
            addOval(androidx.compose.ui.geometry.Rect(w * 0.2f, h * 0.28f, w * 0.8f, h * 0.95f))
        }
        drawPath(body, color)
        drawCircle(color, radius = w * 0.14f, center = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.2f))
        drawLine(
            color,
            androidx.compose.ui.geometry.Offset(w * 0.34f, h * 0.1f),
            androidx.compose.ui.geometry.Offset(w * 0.42f, h * 0.24f),
            strokeWidth = w * 0.07f
        )
        drawLine(
            color,
            androidx.compose.ui.geometry.Offset(w * 0.66f, h * 0.1f),
            androidx.compose.ui.geometry.Offset(w * 0.58f, h * 0.24f),
            strokeWidth = w * 0.07f
        )
    }
}
