package com.example.notely.ui.cards.styles

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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

/** Small, dense, jewel-coloured tile. The note's own palette colour picks which jewel. */
object JewelToneCard : NoteCardStyle {
    override val id = CardStyleId.JEWEL_TONE.id
    override val label = CardStyleId.JEWEL_TONE.label

    @Composable
    override fun Render(data: NoteCardData, callbacks: NoteCardCallbacks, modifier: Modifier) {
        val t = NoteCardTokens.JewelTone
        val gem = pick(t.gems, if (data.color != 0) data.color else seedOf(data.id))
        val shape = RoundedCornerShape(t.radius)
        Column(
            modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = t.minHeight)
                .clip(shape)
                .background(gem.fill)
                .border(t.borderWidth, gem.border, shape)
                .cardClick(callbacks)
                .padding(t.padding)
        ) {
            Icon(
                Icons.Filled.List,
                contentDescription = null,
                tint = gem.icon,
                modifier = Modifier.size(t.iconSize)
            )
            Text(
                text = data.title.ifBlank { "Untitled" },
                color = gem.text,
                fontSize = t.titleSize,
                lineHeight = t.titleSize * 1.3f,
                fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.SansSerif,
                maxLines = NoteCardTokens.Type.titleMaxLines,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 8.dp)
            )
            Text(
                text = isolated(data.category ?: formatCardDate(data.updatedAt)),
                color = gem.subtitle,
                fontSize = t.subtitleSize,
                fontFamily = FontFamily.SansSerif,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 3.dp)
            )
        }
    }
}
