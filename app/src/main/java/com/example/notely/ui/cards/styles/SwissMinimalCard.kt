package com.example.notely.ui.cards.styles

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.notely.domain.CardStyleId
import com.example.notely.ui.cards.NoteCardCallbacks
import com.example.notely.ui.cards.NoteCardData
import com.example.notely.ui.cards.NoteCardStyle
import com.example.notely.ui.cards.NoteCardTokens
import com.example.notely.ui.cards.cardClick
import com.example.notely.ui.cards.formatCardDate
import com.example.notely.ui.cards.isolated
import com.example.notely.ui.cards.pick
import com.example.notely.ui.cards.seedOf

/** White, a huge number, one hairline rule and a strict little column of text. */
object SwissMinimalCard : NoteCardStyle {
    override val id = CardStyleId.SWISS_MINIMAL.id
    override val label = CardStyleId.SWISS_MINIMAL.label

    @Composable
    override fun Render(data: NoteCardData, callbacks: NoteCardCallbacks, modifier: Modifier) {
        val t = NoteCardTokens.SwissMinimal
        val accent = pick(t.accents, seedOf(data.id))
        val shape = RoundedCornerShape(t.radius)
        Row(
            modifier
                .fillMaxWidth()
                .clip(shape)
                .background(t.fill)
                .border(t.borderWidth, t.border, shape)
                .cardClick(callbacks)
                .padding(t.padding),
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = isolated(data.dayOfMonth.toString()),
                color = accent,
                fontSize = t.numberSize,
                lineHeight = t.numberSize * 0.9f,
                fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.SansSerif
            )
            Box(
                Modifier
                    .padding(horizontal = t.rulePadding)
                    .width(t.ruleWidth)
                    .height(56.dp)
                    .background(t.rule)
            )
            Column(Modifier.fillMaxWidth()) {
                Text(
                    text = (data.category ?: "Note").uppercase(),
                    color = t.eyebrow,
                    fontSize = t.eyebrowSize,
                    letterSpacing = t.eyebrowSpacing,
                    fontFamily = FontFamily.SansSerif,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = data.title.ifBlank { "Untitled" },
                    color = t.ink,
                    fontSize = t.titleSize,
                    lineHeight = t.titleSize * 1.25f,
                    fontWeight = FontWeight.Medium,
                    fontFamily = FontFamily.SansSerif,
                    maxLines = NoteCardTokens.Type.titleMaxLines,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp)
                )
                val body = if (data.locked) "Locked note" else data.body
                if (body.isNotBlank()) {
                    Text(
                        text = body,
                        color = t.meta,
                        fontSize = t.metaSize,
                        lineHeight = t.metaSize * 1.45f,
                        fontFamily = FontFamily.SansSerif,
                        maxLines = NoteCardTokens.Type.bodyMaxLinesShort,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                Text(
                    text = isolated(formatCardDate(data.updatedAt)),
                    color = t.meta,
                    fontSize = t.metaSize,
                    fontFamily = FontFamily.SansSerif,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}
