package com.example.notely.ui.cards.styles

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.example.notely.ui.cards.pick
import com.example.notely.ui.cards.seedOf

/**
 * Flat coloured circles under a translucent panel. No blur inside a scrolling list: the translucent
 * fill is the fallback the spec allows, and it costs nothing per frame.
 */
object FrostedGlassCard : NoteCardStyle {
    override val id = CardStyleId.FROSTED_GLASS.id
    override val label = CardStyleId.FROSTED_GLASS.label

    @Composable
    override fun Render(data: NoteCardData, callbacks: NoteCardCallbacks, modifier: Modifier) {
        val t = NoteCardTokens.FrostedGlass
        val backdrop = pick(t.backdrops, seedOf(data.id))
        // Seeded once per note id, never recomputed on a frame.
        val drift = remember(data.id) { Math.floorMod(seedOf(data.id), 24).toFloat() - 12f }
        Box(
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(t.radius))
                .background(backdrop)
                .cardClick(callbacks)
                .padding(start = t.paddingSide, end = t.paddingSide, top = t.paddingTop, bottom = 18.dp)
        ) {
            Box(
                Modifier
                    .size(120.dp)
                    .offset(x = (240 + drift).dp, y = (-64).dp)
                    .background(t.circlePink, CircleShape)
            )
            Box(
                Modifier
                    .offset(x = (-72).dp, y = (84 + drift).dp)
                    .size(100.dp)
                    .background(t.circleBlue, CircleShape)
            )
            Box(
                Modifier
                    .offset(x = (232 - drift).dp, y = (86).dp)
                    .size(70.dp)
                    .background(t.circleAmber, CircleShape)
            )
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(t.glassRadius))
                    .background(t.glassFill)
                    .border(1.dp, t.glassBorder, RoundedCornerShape(t.glassRadius))
                    .padding(t.glassPadding)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = data.category ?: "Note",
                        color = t.textSecondary,
                        fontSize = t.eyebrowSize,
                        fontFamily = FontFamily.SansSerif,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (data.locked || data.pinned) {
                        Icon(
                            imageVector = if (data.locked) Icons.Filled.Lock else Icons.Filled.Star,
                            contentDescription = null,
                            tint = t.textSecondary,
                            modifier = Modifier.size(t.iconSize)
                        )
                    }
                }
                Text(
                    text = data.title.ifBlank { "Untitled" },
                    color = t.textPrimary,
                    fontSize = t.titleSize,
                    lineHeight = t.titleSize * 1.25f,
                    fontWeight = FontWeight.Medium,
                    fontFamily = FontFamily.SansSerif,
                    maxLines = NoteCardTokens.Type.titleMaxLines,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 6.dp)
                )
                val body = if (data.locked) "Locked note" else data.body
                if (body.isNotBlank()) {
                    Text(
                        text = body,
                        color = t.textTertiary,
                        fontSize = t.bodySize,
                        lineHeight = t.bodySize * 1.5f,
                        fontFamily = FontFamily.SansSerif,
                        maxLines = NoteCardTokens.Type.bodyMaxLines,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }
    }
}
