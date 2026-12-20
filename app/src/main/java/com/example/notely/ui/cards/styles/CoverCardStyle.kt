package com.example.notely.ui.cards.styles

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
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

/** A cover with a decorated header band and a plain body underneath. */
object CoverCardStyle : NoteCardStyle {
    override val id = CardStyleId.COVER_CARD.id
    override val label = CardStyleId.COVER_CARD.label

    @Composable
    override fun Render(data: NoteCardData, callbacks: NoteCardCallbacks, modifier: Modifier) {
        val t = NoteCardTokens.CoverCard
        val v = pick(t.variants, seedOf(data.id))
        val shape = RoundedCornerShape(t.radius)
        Column(
            modifier
                .fillMaxWidth()
                .clip(shape)
                .background(t.fill)
                .border(t.borderWidth, v.border, shape)
                .cardClick(callbacks)
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(t.headerHeight)
                    .background(v.header)
                    .clipToBounds()
            ) {
                Box(
                    Modifier
                        .size(t.ringSize)
                        .offset(x = 230.dp, y = (-30).dp)
                        .border(t.ringBorder, v.ring, CircleShape)
                )
                Box(
                    Modifier
                        .size(t.circleSize)
                        .offset(x = 60.dp, y = t.headerHeight - 35.dp)
                        .background(v.circle, CircleShape)
                )
                Box(
                    Modifier
                        .padding(start = 16.dp, top = 16.dp)
                        .size(t.tileSize)
                        .clip(RoundedCornerShape(t.tileRadius))
                        .background(v.tile),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.List,
                        contentDescription = null,
                        tint = v.circle,
                        modifier = Modifier.size(t.iconSize)
                    )
                }
            }
            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp)) {
                Text(
                    text = data.title.ifBlank { "Untitled" },
                    color = v.title,
                    fontSize = t.titleSize,
                    lineHeight = t.titleSize * 1.25f,
                    fontWeight = FontWeight.Medium,
                    fontFamily = FontFamily.SansSerif,
                    maxLines = NoteCardTokens.Type.titleMaxLines,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = isolated(metaLine(data)),
                    color = v.meta,
                    fontSize = t.metaSize,
                    fontFamily = FontFamily.SansSerif,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }

    private fun metaLine(data: NoteCardData): String {
        val count = if (data.checklistTotal > 0) {
            data.checklistDone.toString() + " of " + data.checklistTotal + " done"
        } else {
            data.wordCount.toString() + " words"
        }
        return count + " - updated " + formatCardDate(data.updatedAt)
    }
}
