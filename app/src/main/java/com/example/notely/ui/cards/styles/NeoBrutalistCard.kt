package com.example.notely.ui.cards.styles

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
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

/** Hard black border, a solid offset block behind it, and boxy tags. No blur anywhere. */
object NeoBrutalistCard : NoteCardStyle {
    override val id = CardStyleId.NEO_BRUTALIST.id
    override val label = CardStyleId.NEO_BRUTALIST.label

    @Composable
    override fun Render(data: NoteCardData, callbacks: NoteCardCallbacks, modifier: Modifier) {
        val t = NoteCardTokens.NeoBrutalist
        val shape = RoundedCornerShape(t.radius)
        val fill = pick(t.fills, seedOf(data.id))
        Box(modifier.fillMaxWidth().padding(end = t.offset, bottom = t.offset)) {
            Box(
                Modifier
                    .matchParentSize()
                    .offset(x = t.offset, y = t.offset)
                    .background(t.ink, shape)
            )
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(fill)
                    .border(t.border, t.ink, shape)
                    .cardClick(callbacks)
                    .padding(t.padding)
            ) {
                if (data.tags.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        data.tags.take(2).forEachIndexed { index, tag ->
                            Text(
                                text = tag.uppercase(),
                                color = t.ink,
                                fontSize = t.tagSize,
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                modifier = Modifier
                                    .background(if (index == 0) t.tagWhite else t.tagPriority)
                                    .border(t.tagBorder, t.ink)
                                    .padding(horizontal = t.tagPaddingH, vertical = t.tagPaddingV)
                            )
                        }
                    }
                }
                Text(
                    text = data.title.ifBlank { "Untitled" },
                    color = t.ink,
                    fontSize = t.titleSize,
                    lineHeight = t.titleSize * 1.2f,
                    fontWeight = FontWeight.Medium,
                    fontFamily = FontFamily.SansSerif,
                    maxLines = NoteCardTokens.Type.titleMaxLines,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = if (data.tags.isEmpty()) 0.dp else 10.dp)
                )
                val body = if (data.locked) "Locked note" else data.body
                if (body.isNotBlank()) {
                    Text(
                        text = body,
                        color = t.ink,
                        fontSize = t.bodySize,
                        lineHeight = t.bodySize * 1.5f,
                        fontFamily = FontFamily.SansSerif,
                        maxLines = NoteCardTokens.Type.bodyMaxLines,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = isolated(formatCardDate(data.updatedAt)),
                        color = t.ink,
                        fontSize = t.tagSize,
                        fontFamily = FontFamily.SansSerif,
                        modifier = Modifier.weight(1f)
                    )
                    if (data.checklistTotal > 0) {
                        Text(
                            text = isolated(data.checklistDone.toString() + "/" + data.checklistTotal),
                            color = t.ink,
                            fontSize = t.tagSize,
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
