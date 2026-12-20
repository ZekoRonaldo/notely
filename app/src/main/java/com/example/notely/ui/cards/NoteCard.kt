package com.example.notely.ui.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.notely.ui.cards.styles.AuroraDarkCard
import com.example.notely.ui.cards.styles.BoldPastelCard
import com.example.notely.ui.cards.styles.CoverCardStyle
import com.example.notely.ui.cards.styles.DarkLuxeCard
import com.example.notely.ui.cards.styles.EditorialCard
import com.example.notely.ui.cards.styles.FrostedGlassCard
import com.example.notely.ui.cards.styles.JewelToneCard
import com.example.notely.ui.cards.styles.NeoBrutalistCard
import com.example.notely.ui.cards.styles.PaperNoteCard
import com.example.notely.ui.cards.styles.SwissMinimalCard
import com.example.notely.ui.cards.styles.TerminalCard
import com.example.notely.ui.cards.styles.TicketCard
import com.example.notely.ui.theme.LocalIsDarkTheme

/**
 * The twelve styles in the order the spec lists them. Adding a thirteenth is a new object plus one
 * line here, and nothing else has to change.
 */
object AllCardStyles {
    val styles: List<NoteCardStyle> = listOf(
        BoldPastelCard,
        DarkLuxeCard,
        NeoBrutalistCard,
        PaperNoteCard,
        TicketCard,
        TerminalCard,
        FrostedGlassCard,
        EditorialCard,
        AuroraDarkCard,
        SwissMinimalCard,
        CoverCardStyle,
        JewelToneCard
    )

    fun forId(id: String?): NoteCardStyle =
        styles.firstOrNull { it.id == id } ?: BoldPastelCard
}

/**
 * Draws one note in its resolved style, and adds the selection outline and badge on top of whatever
 * the style drew, so a style never has to know about selection.
 */
@Composable
fun NoteCard(
    data: NoteCardData,
    callbacks: NoteCardCallbacks,
    modifier: Modifier = Modifier
) {
    val style = AllCardStyles.forId(data.styleId)
    val accent = if (LocalIsDarkTheme.current) NoteCardTokens.Chrome.darkAccent else NoteCardTokens.Chrome.lightAccent
    Box(
        modifier
            .fillMaxWidth()
            .cardSemantics(data, callbacks)
    ) {
        style.Render(data = data, callbacks = callbacks, modifier = Modifier.fillMaxWidth())
        if (data.selected) {
            Box(
                Modifier
                    .matchParentSize()
                    .border(2.dp, accent, RoundedCornerShape(16.dp))
            )
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .size(22.dp)
                    .background(accent, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Check,
                    contentDescription = null,
                    tint = NoteCardTokens.Chrome.lightBackground,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
