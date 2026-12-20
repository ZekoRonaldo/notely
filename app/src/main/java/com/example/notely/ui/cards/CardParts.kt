package com.example.notely.ui.cards

import android.provider.Settings
import androidx.compose.foundation.combinedClickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Keeps a whole meta line in one directional run. Without this, "10 words, updated 29 Dec" lays out
 * as "words, updated 29 Dec 10" inside Arabic text, because the number finds its own place.
 */
fun isolated(text: String): String = "\u2068" + text + "\u2069"

/** One date format for every card, so the same note never shows two different dates. */
fun formatCardDate(millis: Long): String =
    SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(millis))

fun formatCardMonth(millis: Long): String =
    SimpleDateFormat("MMM", Locale.getDefault()).format(Date(millis)).uppercase(Locale.getDefault())

fun formatCardWeekday(millis: Long): String =
    SimpleDateFormat("EEE", Locale.getDefault()).format(Date(millis))

fun formatCardDay(millis: Long): String =
    SimpleDateFormat("d", Locale.getDefault()).format(Date(millis))

/** The reading time the Editorial card prints. Never zero minutes. */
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
fun Modifier.cardSemantics(data: NoteCardData, callbacks: NoteCardCallbacks): Modifier = this.semantics(
    mergeDescendants = true
) {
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
