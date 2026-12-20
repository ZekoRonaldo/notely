package com.example.notely.ui.styles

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.notely.ui.styles.cards.AuroraDarkCard
import com.example.notely.ui.styles.cards.AuroraRingCard
import com.example.notely.ui.styles.cards.BoardingPassCard
import com.example.notely.ui.styles.cards.BookReviewCard
import com.example.notely.ui.styles.cards.DreamJournalCard
import com.example.notely.ui.styles.cards.EditorialMagazineCard
import com.example.notely.ui.styles.cards.FrostedGlassCard
import com.example.notely.ui.styles.cards.GlassDawnCard
import com.example.notely.ui.styles.cards.GlassVoiceCard
import com.example.notely.ui.styles.cards.HabitStreakCard
import com.example.notely.ui.styles.cards.LogcatCard
import com.example.notely.ui.styles.cards.TerminalCard
import com.example.notely.ui.styles.cards.TicketCard

/**
 * The thirteen cards, in the spec's order. A fourteenth style is one object here, one entry in
 * [StyleCatalog] and one editor skin; nothing else in the app lists styles.
 */
object StyleCards {
    val all: List<StyleCard> = listOf(
        FrostedGlassCard,
        GlassDawnCard,
        GlassVoiceCard,
        EditorialMagazineCard,
        BookReviewCard,
        AuroraDarkCard,
        AuroraRingCard,
        DreamJournalCard,
        HabitStreakCard,
        TerminalCard,
        LogcatCard,
        TicketCard,
        BoardingPassCard
    )

    fun forId(id: String?): StyleCard =
        all.firstOrNull { it.id == id } ?: FrostedGlassCard
}

/**
 * Draws one note in its resolved style, then adds the selection outline and badge on top, so no
 * style has to know that selection exists. The outline is the style's own accent.
 */
@Composable
fun NoteCard(
    data: NoteCardData,
    callbacks: NoteCardCallbacks,
    modifier: Modifier = Modifier
) {
    val tokens = StyleCatalog.require(data.styleId)
    val card = StyleCards.forId(data.styleId)
    Box(modifier.fillMaxWidth()) {
        card.Render(data = data, tokens = tokens, callbacks = callbacks, modifier = Modifier.fillMaxWidth())
        if (data.selected) {
            Box(
                Modifier
                    .matchParentSize()
                    .border(2.dp, tokens.acc, RoundedCornerShape(tokens.radius))
            )
            Box(
                Modifier
                    .align(if (data.styleId in fullBleedHeader) Alignment.TopEnd else Alignment.TopStart)
                    .padding(8.dp)
                    .size(22.dp)
                    .background(tokens.acc, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Check,
                    contentDescription = null,
                    tint = readableBadgeInk(tokens.acc),
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

/** The styles whose header runs to the very edge, where a badge at the start would sit on text. */
private val fullBleedHeader = setOf("boarding_pass", "terminal", "logcat")

/** The check on the badge reads against the accent, whatever the accent is. */
fun readableBadgeInk(accent: Color): Color = Color(Ink.readableOn(Ink.argb(accent)))
