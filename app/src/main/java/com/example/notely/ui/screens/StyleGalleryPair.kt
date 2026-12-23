package com.example.notely.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.notely.ui.editor.EditorPeek
import com.example.notely.ui.styles.Ink
import com.example.notely.ui.styles.NoteCardCallbacks
import com.example.notely.ui.styles.NoteCardData
import com.example.notely.ui.styles.StyleCatalog
import com.example.notely.ui.styles.StyleMeta
import com.example.notely.ui.styles.StyleTokens
import com.example.notely.ui.styles.NoteCard

/**
 * A caption for a gallery picture. The gallery is looked at on a phone, so the label has to be
 * readable on whatever page the theme puts behind it: it starts from the theme's own subdued ink
 * and is pushed to a real contrast ratio against that page when the theme is too soft.
 */
@Composable
fun GalleryCaption(text: String, emphasis: Boolean = false) {
    val page = MaterialTheme.colorScheme.background
    Text(
        text = text,
        style = if (emphasis) MaterialTheme.typography.titleLarge else MaterialTheme.typography.labelMedium,
        color = Ink.readableInk(MaterialTheme.colorScheme.onSurfaceVariant, page, minimum = 7.0),
        fontWeight = if (emphasis) FontWeight.SemiBold else FontWeight.Medium
    )
}

/**
 * The debug gallery the spec asks for: one style at a time, the card the list draws and the top of
 * the editor the note opens into, stacked so they can be compared directly. Debug builds only; the
 * release build never sees this screen.
 */
@Composable
fun StyleGalleryPair(styleId: String, modifier: Modifier = Modifier) {
    val tokens = StyleCatalog.require(styleId)
    val data = sampleFor(tokens)
    Column(
        modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        GalleryCaption("${tokens.label}  ·  card")
        NoteCard(data = data, callbacks = NoteCardCallbacks(onClick = {}, onLongClick = {}))
        GalleryCaption("${tokens.label}  ·  editor")
        EditorPeek(tokens = tokens, data = data)
        GalleryCaption("selected")
        NoteCard(
            data = data.copy(selected = true),
            callbacks = NoteCardCallbacks(onClick = {}, onLongClick = {})
        )
    }
}

/** One synthetic note per style, carrying the fields that style prints. Never a real note. */
fun sampleFor(tokens: StyleTokens): NoteCardData {
    val meta = when (tokens.id) {
        "book_review" -> StyleMeta(author = "A. Writer", rating = 4, page = "142")
        "aurora_ring" -> StyleMeta(percent = 64)
        "habit_streak" -> StyleMeta(
            days = (0..2).map {
                java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                    .format(java.util.Date(System.currentTimeMillis() - it * 86_400_000L))
            }
        )
        else -> StyleMeta()
    }
    val category = when (tokens.id) {
        "frosted_glass" -> "Travel"
        "glass_dawn" -> "Daily plan"
        "glass_voice" -> "Voice"
        "editorial_magazine" -> "Essay"
        "book_review" -> "Reading"
        "aurora_dark" -> "Focus"
        "aurora_ring" -> "Goals"
        "habit_streak" -> "Habits"
        "terminal" -> "Code"
        "logcat" -> "Debug"
        else -> "Reminder"
    }
    val body = when (tokens.id) {
        "terminal" -> "\$ ./build.sh --release\nCompiling 42 sources\nDone in 3.1s\n\$ open app.apk"
        "logcat" -> "09:14:02 I Notes sync started\n09:14:03 D Cache warm 128 rows\n09:14:05 W Retry scheduled\n09:14:07 E Upload failed 401"
        else -> "A short sample line that runs to two or three lines so the body roles and the line height can be judged at a glance."
    }
    return NoteCardData(
        id = "sample-${tokens.id}",
        title = "Sample note",
        body = body,
        category = category,
        tags = listOf(category),
        updatedAt = 1766000000000L,
        pinned = true,
        locked = false,
        checklistDone = 2,
        checklistTotal = 5,
        hasAttachment = tokens.id == "glass_voice",
        wordCount = 68,
        dayOfMonth = 20,
        position = 3,
        indexInCategory = 13,
        styleId = tokens.id,
        meta = meta
    )
}

/** Every one of the thirteen, card and editor top, for the settings screen's style browser. */
@Composable
fun StyleGalleryAll(modifier: Modifier = Modifier) {
    androidx.compose.foundation.lazy.LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        items(StyleCatalog.all, key = { it.id }) { tokens ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = tokens.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                NoteCard(
                    data = sampleFor(tokens),
                    callbacks = NoteCardCallbacks(onClick = {}, onLongClick = {})
                )
                EditorPeek(tokens = tokens, data = sampleFor(tokens), height = 220.dp)
            }
        }
    }
}

/** The full-screen style browser Settings opens. Not a navigation route: a surface on top. */
@Composable
fun CardStyleScreen(onClose: () -> Unit) {
    androidx.compose.material3.Scaffold(
        topBar = {
            androidx.compose.material3.TopAppBar(
                title = { Text("Note styles", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    androidx.compose.material3.TextButton(onClick = onClose) {
                        Text("Back")
                    }
                }
            )
        }
    ) { padding ->
        androidx.compose.foundation.layout.Box(Modifier.padding(padding)) { StyleGalleryAll() }
    }
}
