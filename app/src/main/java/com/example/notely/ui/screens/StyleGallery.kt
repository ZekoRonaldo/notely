package com.example.notely.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.notely.domain.CardStyleId
import com.example.notely.ui.cards.AllCardStyles
import com.example.notely.ui.cards.NoteCard
import com.example.notely.ui.cards.NoteCardCallbacks
import com.example.notely.ui.cards.NoteCardData
import com.example.notely.ui.cards.NoteCardStyle
import com.example.notely.ui.cards.NoteCardTokens
import com.example.notely.ui.theme.LocalIsDarkTheme

/**
 * Debug-only. Renders every style against the cases that break a card: a short title, a title that
 * fills two lines, one far too long, an empty body, a long body, Arabic right-to-left text, pinned,
 * locked, selected, and a checklist at both ends.
 */
@Composable
fun StyleGallery(styles: List<NoteCardStyle> = AllCardStyles.styles) {
    val dark = LocalIsDarkTheme.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(if (dark) NoteCardTokens.Chrome.darkBackground else NoteCardTokens.Chrome.lightBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(styles, key = { it.id }) { style ->
            Column(Modifier.fillMaxWidth()) {
                Text(
                    text = style.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                gallerySamples(style.id).forEach { sample ->
                    val rtl = sample.id.contains("rtl")
                    CompositionLocalProvider(
                        LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                    ) {
                        NoteCard(
                            data = sample,
                            callbacks = NoteCardCallbacks(onClick = {}, onLongClick = {})
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
        }
    }
}

/** The awkward cases, in the order the spec lists them, for one style. */
fun gallerySamples(styleId: String): List<NoteCardData> {
    fun sample(
        id: String,
        title: String,
        body: String,
        category: String? = "Ideas",
        pinned: Boolean = false,
        locked: Boolean = false,
        selected: Boolean = false,
        done: Int = 0,
        total: Int = 0,
        position: Int = 0
    ) = NoteCardData(
        id = id,
        title = title,
        body = body,
        category = category,
        tags = listOfNotNull(category, if (total > 0) "Tasks" else null),
        updatedAt = 1_767_000_000_000,
        pinned = pinned,
        locked = locked,
        checklistDone = done,
        checklistTotal = total,
        hasAttachment = false,
        wordCount = body.split(" ").size,
        dayOfMonth = 14,
        position = position,
        styleId = styleId,
        selected = selected,
        color = 1
    )
    return listOf(
        sample("$styleId-1", "Groceries", "Oats, milk, lemons, coffee beans.", position = 0),
        sample(
            "$styleId-2",
            "A title that runs onto a second line and keeps going",
            "The quick brown fox jumps over the lazy dog while the kettle boils.",
            pinned = true,
            done = 3,
            total = 5,
            position = 1
        ),
        sample(
            "$styleId-3",
            "An extremely long title that has to be cut off after two lines because there is no room for any more of it at all",
            "",
            category = "Work",
            position = 2
        ),
        sample(
            "$styleId-4",
            "Long body",
            "First line of a long note. Second line keeps going for a while to fill the preview. " +
                "Third line carries on so the card has to clamp it. Fourth line should never be seen.",
            category = "Journal",
            done = 5,
            total = 5,
            position = 3
        ),
        sample(
            "$styleId-rtl",
            "قائمة المشتريات",
            "حليب وبيض وخبز وقهوة، ثم العودة إلى البيت قبل المساء.",
            category = "قائمة",
            selected = true,
            position = 4
        ),
        sample(
            "$styleId-6",
            "Locked note",
            "This body must never be shown while the note is locked.",
            category = "Private",
            locked = true,
            done = 0,
            total = 5,
            position = 5
        )
    )
}

/** One page of the gallery, so a screenshot holds a readable number of cards. */
@Composable
fun StyleGalleryPage(ids: List<CardStyleId>) {
    StyleGallery(styles = ids.map { id -> AllCardStyles.styles.first { it.id == id.id } })
}

/** The full-screen style browser that Settings opens. Not a navigation route: a surface on top. */
@Composable
fun CardStyleScreen(onClose: () -> Unit) {
    androidx.compose.material3.Scaffold(
        topBar = {
            androidx.compose.material3.TopAppBar(
                title = { Text("Card styles", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    androidx.compose.material3.TextButton(onClick = onClose) {
                        Text("Back")
                    }
                }
            )
        }
    ) { padding ->
        Box(Modifier.padding(padding)) { StyleGallery() }
    }
}
