package com.example.notely.ui.styles

import android.provider.Settings
import androidx.compose.foundation.combinedClickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * The small extra fields a few styles print: a book's author and rating, a boarding pass route, a
 * sleep duration, a goal percentage, a habit's marked days. Everything is optional and nothing here
 * ever blocks a save; a style shows a neutral placeholder when its field is absent.
 */
@Immutable
data class StyleMeta(
    val author: String? = null,
    val rating: Int = 0,
    val page: String? = null,
    val percent: Int? = null,
    val sleepMinutes: Int? = null,
    val days: List<String> = emptyList(),
    val period: String? = null,
    val fromCode: String? = null,
    val fromCity: String? = null,
    val toCode: String? = null,
    val toCity: String? = null,
    val gate: String? = null,
    val date: String? = null,
    val time: String? = null
)

/**
 * Everything a card is allowed to know about a note. Presentation only: cards never see the
 * database, the repository or the view model.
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
    val locked: Boolean,
    val checklistDone: Int,
    val checklistTotal: Int,
    val hasAttachment: Boolean,
    val wordCount: Int,
    val dayOfMonth: Int,
    /** Position in the visible list, used where a style needs a running number. */
    val position: Int,
    /** This note's place within its own category, for the magazine's issue number. */
    val indexInCategory: Int = 0,
    /** The style this note resolved to. Set before the card is drawn. */
    val styleId: String = StyleCatalog.fallback.id,
    val selected: Boolean = false,
    val meta: StyleMeta = StyleMeta()
) {
    /** The three lines of preview a card is allowed. */
    val preview: String get() = body.replace("\n", " ").trim()
}

@Immutable
data class NoteCardCallbacks(
    val onClick: () -> Unit,
    val onLongClick: () -> Unit
)

/**
 * One card style. A style owns its drawing and nothing else, so a fourteenth is a new object plus
 * one line in [StyleCards.all].
 */
interface StyleCard {
    val id: String

    @Composable
    fun Render(data: NoteCardData, tokens: StyleTokens, callbacks: NoteCardCallbacks, modifier: Modifier)
}

/**
 * Keeps a whole meta line in one directional run. Without this, "10 words, updated 29 Dec" lays out
 * as "words, updated 29 Dec 10" inside Arabic text, because the number finds its own place.
 */
fun isolated(text: String): String = "\u2068" + text + "\u2069"

fun formatCardDate(millis: Long): String =
    SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(millis))

fun formatCardMonth(millis: Long): String =
    SimpleDateFormat("MMM", Locale.getDefault()).format(Date(millis)).uppercase(Locale.getDefault())

fun formatCardWeekday(millis: Long): String =
    SimpleDateFormat("EEE", Locale.getDefault()).format(Date(millis))

fun formatCardDay(millis: Long): String =
    SimpleDateFormat("d", Locale.getDefault()).format(Date(millis))

fun formatCardTime(millis: Long): String =
    SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(millis))

/** The reading time the editorial card prints. Never zero minutes. */
fun readingMinutes(words: Int): Int = maxOf(1, Math.round(words / 200f))

/** True when the phone asks for animations to be reduced. */
@Composable
fun reduceMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

/**
 * The one accessibility node a card exposes: title, category, date, and its pinned, locked or
 * selected state. Merged, so a screen reader reads the card as one thing.
 */
fun Modifier.cardSemantics(data: NoteCardData): Modifier = this.semantics(mergeDescendants = true) {
    contentDescription = buildString {
        append(data.title.ifBlank { "Untitled note" })
        data.category?.let { append(", ").append(it) }
        append(", ").append(formatCardDate(data.updatedAt))
        if (data.pinned) append(", pinned")
        if (data.locked) append(", locked")
        if (data.selected) append(", selected")
    }
}

/** Every card is clickable the same way: tap opens, long press opens the note's menu. */
fun Modifier.cardClick(callbacks: NoteCardCallbacks): Modifier = this.combinedClickable(
    onClick = callbacks.onClick,
    onLongClick = callbacks.onLongClick
)
