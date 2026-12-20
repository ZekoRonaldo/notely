package com.example.notely.ui.cards.styles

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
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

/** Near-black, thin gold rule, serif title. Reads like a private card. */
object DarkLuxeCard : NoteCardStyle {
    override val id = CardStyleId.DARK_LUXE.id
    override val label = CardStyleId.DARK_LUXE.label

    @Composable
    override fun Render(data: NoteCardData, callbacks: NoteCardCallbacks, modifier: Modifier) {
        val t = NoteCardTokens.DarkLuxe
        Column(
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(t.radius))
                .background(t.fill)
                .border(1.dp, t.border, RoundedCornerShape(t.radius))
                .cardClick(callbacks)
                .padding(start = t.paddingSide, end = t.paddingSide, top = t.paddingTop, bottom = t.paddingBottom)
        ) {
            Text(
                text = ((data.category ?: "Note") + if (data.locked) " - vault" else "").uppercase(),
                color = t.eyebrow,
                fontSize = t.eyebrowSize,
                letterSpacing = t.eyebrowSpacing,
                fontFamily = FontFamily.SansSerif,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box(
                Modifier
                    .padding(top = t.ruleTop, bottom = t.ruleBottom)
                    .width(t.ruleWidth)
                    .height(t.ruleHeight)
                    .background(t.border)
            )
            Text(
                text = data.title.ifBlank { "Untitled" },
                color = t.title,
                fontSize = t.titleSize,
                lineHeight = t.titleSize * 1.25f,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Normal,
                maxLines = NoteCardTokens.Type.titleMaxLines,
                overflow = TextOverflow.Ellipsis
            )
            val body = if (data.locked) "Locked note" else data.body
            if (body.isNotBlank()) {
                Text(
                    text = body,
                    color = t.body,
                    fontSize = t.bodySize,
                    lineHeight = t.bodySize * 1.6f,
                    fontFamily = FontFamily.SansSerif,
                    maxLines = NoteCardTokens.Type.bodyMaxLines,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = isolated(formatCardDate(data.updatedAt)),
                    color = t.footer,
                    fontSize = t.metaSize,
                    fontFamily = FontFamily.SansSerif,
                    modifier = Modifier.weight(1f)
                )
                if (data.locked) {
                    Icon(
                        Icons.Filled.Lock,
                        contentDescription = null,
                        tint = t.footer,
                        modifier = Modifier.size(t.lockSize)
                    )
                }
            }
        }
    }
}
