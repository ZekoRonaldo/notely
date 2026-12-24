package com.example.notely.ui.screens

import androidx.compose.runtime.Composable
import com.example.notely.domain.AppSettings
import com.example.notely.domain.Note
import com.example.notely.domain.NoteTemplate
import com.example.notely.domain.StyleMapping
import com.example.notely.domain.StyleMetaJson
import com.example.notely.ui.styles.NoteCardData
import com.example.notely.ui.styles.StyleMeta
import com.example.notely.vm.NotesViewModel

/**
 * The notes screen. It draws in Chromatic Studio; the screen itself lives in ChromaticHome.kt.
 * This file keeps the name, the signature and the note-to-card mapping the rest of the app and the
 * tests already use, so the look changed and nothing around it did.
 */
@Composable
fun NotesListScreen(
    viewModel: NotesViewModel,
    onOpenNote: (String) -> Unit,
    onNewNote: (NoteTemplate) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenArchive: () -> Unit = {},
    onOpenTrash: () -> Unit = {},
    onOpenLabels: () -> Unit = {},
    archivedCount: Int = 0,
    trashCount: Int = 0,
    labelsCount: Int = 0
) {
    ChromaticNotesListScreen(
        viewModel = viewModel,
        onOpenNote = onOpenNote,
        onNewNote = onNewNote,
        onOpenSettings = onOpenSettings,
        onOpenMenu = onOpenMenu,
        onOpenArchive = onOpenArchive,
        onOpenTrash = onOpenTrash,
        onOpenLabels = onOpenLabels,
        archivedCount = archivedCount,
        trashCount = trashCount,
        labelsCount = labelsCount
    )
}

/** The styles whose card is horizontal, so two of them cannot sit side by side. */
internal val wideStyles = setOf("ticket", "terminal", "logcat")

/** Turns a note into the data a card is allowed to see, and picks the style for it. */
internal fun Note.toCardData(
    position: Int,
    settings: AppSettings,
    indexInCategory: Int = 0
): NoteCardData {
    val styleId = StyleMapping.resolve(
        stored = cardStyle,
        categories = labels,
        hasAudio = false,
        noteId = id,
        mode = settings.styleMode,
        single = settings.singleStyle
    )
    val fields = StyleMetaJson.decode(styleMeta)
    val calendar = java.util.Calendar.getInstance().apply { timeInMillis = updatedAt }
    return NoteCardData(
        id = id,
        title = title,
        body = preview(),
        category = labels.firstOrNull(),
        tags = labels,
        updatedAt = updatedAt,
        pinned = pinned,
        locked = false,
        checklistDone = checklist.count { it.checked },
        checklistTotal = checklist.size,
        hasAttachment = false,
        wordCount = wordCount(),
        dayOfMonth = calendar.get(java.util.Calendar.DAY_OF_MONTH),
        position = position,
        indexInCategory = indexInCategory,
        styleId = styleId.id,
        styleChosen = cardStyle != null,
        meta = StyleMeta(
            author = fields.author,
            rating = fields.rating,
            page = fields.page,
            percent = fields.percent,
            days = fields.days,
            period = fields.period
        )
    )
}
