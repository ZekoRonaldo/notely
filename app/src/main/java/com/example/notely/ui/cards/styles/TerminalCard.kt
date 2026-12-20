package com.example.notely.ui.cards.styles

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.notely.domain.CardStyleId
import com.example.notely.ui.cards.NoteCardCallbacks
import com.example.notely.ui.cards.NoteCardData
import com.example.notely.ui.cards.NoteCardStyle
import com.example.notely.ui.cards.NoteCardTokens
import com.example.notely.ui.cards.cardClick
import com.example.notely.ui.cards.reduceMotion

/** A terminal window: title bar with traffic lights, a filename, and monospace body with a cursor. */
object TerminalCard : NoteCardStyle {
    override val id = CardStyleId.TERMINAL.id
    override val label = CardStyleId.TERMINAL.label

    @Composable
    override fun Render(data: NoteCardData, callbacks: NoteCardCallbacks, modifier: Modifier) {
        val t = NoteCardTokens.Terminal
        val calm = reduceMotion()
        val blink = if (calm) {
            1f
        } else {
            val transition = rememberInfiniteTransition(label = "cursor")
            val alpha by transition.animateFloat(
                initialValue = 1f,
                targetValue = 0f,
                animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse),
                label = "cursorAlpha"
            )
            alpha
        }
        Column(
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(t.radius))
                .background(t.fill)
                .cardClick(callbacks)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(t.barFill)
                    .padding(horizontal = t.barPaddingH, vertical = t.barPaddingV),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(t.dotGap)) {
                    Dot(t.dotRed, t.dotSize)
                    Dot(t.dotAmber, t.dotSize)
                    Dot(t.dotGreen, t.dotSize)
                }
                Text(
                    text = fileNameFor(data.title),
                    color = t.filename,
                    fontSize = t.filenameSize,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 10.dp)
                )
            }
            val body = if (data.locked) "Locked note" else data.body
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(t.bodyPadding),
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = terminalBody(body, t.command, t.body),
                    color = t.body,
                    fontSize = t.bodySize,
                    lineHeight = t.bodySize * 1.7f,
                    fontFamily = FontFamily.Monospace,
                    maxLines = NoteCardTokens.Type.bodyMaxLines,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    Modifier
                        .padding(start = 2.dp, bottom = 3.dp)
                        .size(width = 7.dp, height = 14.dp)
                        .alpha(blink)
                        .background(t.cursor)
                )
            }
        }
    }

    private fun fileNameFor(title: String): String {
        val slug = title.trim().lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
        val safe = if (slug.isBlank()) "note" else slug.take(24)
        return safe + ".md"
    }

    /** Lines that start with a dollar are commands, so they get the brighter colour. */
    private fun terminalBody(body: String, command: Color, plain: Color): AnnotatedString = buildAnnotatedString {
        val lines = body.lines()
        lines.forEachIndexed { index, line ->
            if (index > 0) append("\n")
            if (line.trimStart().startsWith("$")) {
                withStyle(SpanStyle(color = command)) { append(line) }
            } else {
                withStyle(SpanStyle(color = plain)) { append(line) }
            }
        }
    }
}

@Composable
private fun Dot(color: Color, size: androidx.compose.ui.unit.Dp) {
    Box(Modifier.size(size).background(color, CircleShape))
}
