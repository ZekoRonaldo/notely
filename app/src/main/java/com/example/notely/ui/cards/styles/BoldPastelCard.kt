package com.example.notely.ui.cards.styles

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.Icon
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

/** Rounded pastel block, an icon coin, a category chip, and the date under it. */
object BoldPastelCard : NoteCardStyle {
    override val id = CardStyleId.BOLD_PASTEL.id
    override val label = CardStyleId.BOLD_PASTEL.label

    @Composable
    override fun Render(data: NoteCardData, callbacks: NoteCardCallbacks, modifier: Modifier) {
        val t = NoteCardTokens.BoldPastel
        val palette = pick(t.variants, seedOf(data.id))
        Box(
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(t.radius))
                .background(palette.fill)
                .cardClick(callbacks)
                .padding(start = t.paddingSide, end = t.paddingSide, top = t.paddingTop, bottom = t.paddingBottom)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(t.iconCircle)
                            .background(palette.ink, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.List,
                            contentDescription = null,
                            tint = palette.fill,
                            modifier = Modifier.size(t.iconSize)
                        )
                    }
                    Row(
                        Modifier
                            .weight(1f)
                            .padding(start = 10.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        data.category?.let { category ->
                            Text(
                                text = category,
                                color = palette.chipInk,
                                fontSize = t.metaSize,
                                fontFamily = FontFamily.SansSerif,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(t.chipRadius))
                                    .background(palette.chipFill)
                                    .padding(horizontal = t.chipPaddingH, vertical = t.chipPaddingV)
                            )
                        }
                    }
                }
                Text(
                    text = data.title.ifBlank { "Untitled" },
                    color = palette.ink,
                    fontSize = t.titleSize,
                    lineHeight = t.titleSize * 1.25f,
                    fontWeight = FontWeight.Medium,
                    fontFamily = FontFamily.SansSerif,
                    maxLines = NoteCardTokens.Type.titleMaxLines,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = t.titleTop)
                )
                val body = if (data.locked) "Locked note" else data.body
                if (body.isNotBlank()) {
                    Text(
                        text = body,
                        color = palette.secondary,
                        fontSize = t.bodySize,
                        lineHeight = t.bodySize * 1.5f,
                        fontFamily = FontFamily.SansSerif,
                        maxLines = NoteCardTokens.Type.bodyMaxLines,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = t.footerTop),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = isolated(formatCardDate(data.updatedAt)),
                        color = palette.secondary,
                        fontSize = t.metaSize,
                        fontFamily = FontFamily.SansSerif,
                        modifier = Modifier.weight(1f)
                    )
                    if (data.checklistTotal > 0) {
                        Text(
                            text = isolated(data.checklistDone.toString() + " of " + data.checklistTotal + " done"),
                            color = palette.secondary,
                            fontSize = t.metaSize,
                            fontFamily = FontFamily.SansSerif
                        )
                    }
                }
            }
        }
    }
}
