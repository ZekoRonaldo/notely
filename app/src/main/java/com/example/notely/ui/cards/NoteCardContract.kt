package com.example.notely.ui.cards

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import com.example.notely.domain.CardStyleId

/**
 * Everything a card is allowed to know about a note. Presentation only: the cards never see the
 * database, the repository or the view model, so a new style is a drawing job and nothing else.
 */
@Immutable
data class NoteCardData(
    val id: String,
    val title: String,
    /** Preview text: the body, or the checklist rendered as text when there is no body. */
    val body: String,
    /** First label, used for the chip and the eyebrow. */
    val category: String?,
    val tags: List<String>,
    val updatedAt: Long,
    val pinned: Boolean,
    /** Notely has no lock feature yet, so this is false everywhere. The cards still honour it. */
    val locked: Boolean,
    val checklistDone: Int,
    val checklistTotal: Int,
    val hasAttachment: Boolean,
    val wordCount: Int,
    val dayOfMonth: Int,
    /** Position in the visible list, used where a style needs a running number. */
    val position: Int,
    /** The style this note resolved to. Set before the card is drawn. */
    val styleId: String = CardStyleId.BOLD_PASTEL.id,
    val selected: Boolean = false,
    /** The note's own palette colour, for the styles that take a colour from the note. */
    val color: Int = 0
)

@Immutable
data class NoteCardCallbacks(
    val onClick: () -> Unit,
    val onLongClick: () -> Unit
)

/**
 * One card style. A style owns its own drawing and nothing else, so adding a thirteenth is a new
 * object plus one line in [AllCardStyles].
 */
interface NoteCardStyle {
    val id: String
    val label: String

    @Composable
    fun Render(data: NoteCardData, callbacks: NoteCardCallbacks, modifier: Modifier)
}
