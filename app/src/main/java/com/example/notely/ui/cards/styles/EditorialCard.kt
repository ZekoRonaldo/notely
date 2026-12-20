package com.example.notely.ui.cards.styles

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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
import com.example.notely.ui.cards.readingMinutes

/** A magazine page: masthead rule, serif headline, hairline, hanging initial, reading time. */
object EditorialCard : NoteCardStyle {
    override val id = CardStyleId.EDITORIAL.id
    override val label = CardStyleId.EDITORIAL.label

    @Composable
    override fun Render(data: NoteCardData, callbacks: NoteCardCallbacks, modifier: Modifier) {
        val t = NoteCardTokens.Editorial
        Column(
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(t.radius))
                .background(t.fill)
                .cardClick(callbacks)
        ) {
            Box(Modifier.fillMaxWidth().height(t.topRule).background(t.accent))
            Column(
                Modifier.padding(
                    start = t.paddingSide,
                    end = t.paddingSide,
                    top = t.paddingTop,
                    bottom = t.paddingBottom
                )
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = (data.category ?: "Note").uppercase(),
                        color = t.accent,
                        fontSize = t.eyebrowSize,
                        letterSpacing = t.eyebrowSpacing,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = isolated("No. " + (data.position + 1)),
                        color = t.accent,
                        fontSize = t.eyebrowSize,
                        fontFamily = FontFamily.SansSerif,
                        maxLines = 1
                    )
                }
                Text(
                    text = data.title.ifBlank { "Untitled" },
                    color = t.ink,
                    fontSize = t.titleSize,
                    lineHeight = t.titleSize * 1.15f,
                    fontFamily = FontFamily.Serif,
                    maxLines = NoteCardTokens.Type.titleMaxLines,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp)
                        .height(t.hairline)
                        .background(t.ink.copy(alpha = 0.4f))
                )
                val body = if (data.locked) "Locked note" else data.body
                if (body.isNotBlank()) DropCapBody(text = body, ink = t.ink, accent = t.accent)
                Text(
                    text = isolated(readingMinutes(data.wordCount).toString() + " min read"),
                    color = t.accent,
                    fontSize = t.metaSize,
                    fontFamily = FontFamily.SansSerif,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
        }
    }
}

/**
 * A real drop cap: the first letter sits in the margin at the size of two body lines, and the text
 * wraps beside it for those two lines before running the full width. The split is measured, not
 * guessed, so it holds up with Arabic and with larger text sizes.
 */
@Composable
private fun DropCapBody(text: String, ink: Color, accent: Color) {
    val t = NoteCardTokens.Editorial
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val bodyStyle = TextStyle(
        fontFamily = FontFamily.Serif,
        fontSize = t.bodySize,
        lineHeight = t.bodySize * 1.6f,
        color = ink
    )
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val capWidth = with(density) { t.dropCapSize.toDp() } + 8.dp
        val availablePx = with(density) { (maxWidth - capWidth).roundToPx() }.coerceAtLeast(1)
        val measured = remember(text, availablePx) {
            measurer.measure(
                text = AnnotatedString(text),
                style = bodyStyle,
                maxLines = Int.MAX_VALUE,
                constraints = Constraints(maxWidth = availablePx)
            )
        }
        val split = if (measured.lineCount >= 2) {
            measured.getLineEnd(1).coerceIn(1, text.length)
        } else {
            text.length
        }
        Row {
            Text(
                text = text.take(1),
                color = accent,
                fontSize = t.dropCapSize,
                lineHeight = t.bodySize * 3.2f,
                fontFamily = FontFamily.Serif,
                modifier = Modifier.width(capWidth)
            )
            Column {
                Text(
                    text = text.substring(0, split).trimStart(),
                    style = bodyStyle,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (split < text.length) {
                    Text(
                        text = text.substring(split).trimStart(),
                        style = bodyStyle,
                        maxLines = NoteCardTokens.Type.bodyMaxLines,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
