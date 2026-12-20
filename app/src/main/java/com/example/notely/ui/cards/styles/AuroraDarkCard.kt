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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.example.notely.ui.cards.seedOf

/** Deep navy with flat coloured glows, an outline chip, and a checklist progress bar. */
object AuroraDarkCard : NoteCardStyle {
    override val id = CardStyleId.AURORA_DARK.id
    override val label = CardStyleId.AURORA_DARK.label

    @Composable
    override fun Render(data: NoteCardData, callbacks: NoteCardCallbacks, modifier: Modifier) {
        val t = NoteCardTokens.AuroraDark
        val drift = remember(data.id) { Math.floorMod(seedOf(data.id), 20).toFloat() - 10f }
        Box(
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(t.radius))
                .background(t.fill)
                .cardClick(callbacks)
                .padding(t.padding)
        ) {
            Box(
                Modifier
                    .size(190.dp)
                    .offset(x = (-90 + drift).dp, y = (-50).dp)
                    .background(t.glowGreen, CircleShape)
            )
            Box(
                Modifier
                    .size(170.dp)
                    .offset(x = (170 - drift).dp, y = (-60).dp)
                    .background(t.glowViolet, CircleShape)
            )
            Box(
                Modifier
                    .size(120.dp)
                    .offset(x = (150 + drift).dp, y = (90).dp)
                    .background(t.glowOrange, CircleShape)
            )
            Column(Modifier.fillMaxWidth()) {
                data.category?.let { category ->
                    Text(
                        text = category,
                        color = t.chipText,
                        fontSize = t.chipSize,
                        fontFamily = FontFamily.SansSerif,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(RoundedCornerShape(t.chipRadius))
                            .border(1.dp, t.chipBorder, RoundedCornerShape(t.chipRadius))
                            .padding(horizontal = t.chipPaddingH, vertical = t.chipPaddingV)
                    )
                }
                Text(
                    text = data.title.ifBlank { "Untitled" },
                    color = t.ink,
                    fontSize = t.titleSize,
                    lineHeight = t.titleSize * 1.25f,
                    fontWeight = FontWeight.Medium,
                    fontFamily = FontFamily.SansSerif,
                    maxLines = NoteCardTokens.Type.titleMaxLines,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = if (data.category == null) 0.dp else t.titleTop)
                )
                val body = if (data.locked) "Locked note" else data.body
                if (body.isNotBlank()) {
                    Text(
                        text = body,
                        color = t.body,
                        fontSize = t.bodySize,
                        lineHeight = t.bodySize * 1.5f,
                        fontFamily = FontFamily.SansSerif,
                        maxLines = NoteCardTokens.Type.bodyMaxLines,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                if (data.checklistTotal > 0) {
                    val fraction = data.checklistDone.toFloat() / data.checklistTotal
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = t.barTop)
                            .height(t.barHeight)
                            .clip(RoundedCornerShape(t.barHeight))
                            .background(t.track)
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(fraction)
                                .height(t.barHeight)
                                .background(t.progress)
                        )
                    }
                }
            }
        }
    }
}
