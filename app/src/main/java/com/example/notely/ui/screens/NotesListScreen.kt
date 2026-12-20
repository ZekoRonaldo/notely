package com.example.notely.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.notely.domain.AppSettings
import com.example.notely.domain.ListLayout
import com.example.notely.domain.NoteStyleId
import com.example.notely.domain.StyleMapping
import com.example.notely.domain.Note
import com.example.notely.ui.styles.NoteCard
import com.example.notely.ui.styles.NoteCardCallbacks
import com.example.notely.ui.styles.NoteCardData
import com.example.notely.ui.styles.StyleMeta
import com.example.notely.domain.StyleMetaJson
import com.example.notely.domain.NoteSort
import com.example.notely.domain.NoteTemplate
import com.example.notely.vm.NotesViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesListScreen(
    viewModel: NotesViewModel,
    onOpenNote: (String) -> Unit,
    onNewNote: (NoteTemplate) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenMenu: () -> Unit
) {
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val query by viewModel.queryText.collectAsStateWithLifecycle()
    var sortOpen by remember { mutableStateOf(false) }
    var newNoteSheet by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Notely",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onOpenMenu) {
                        Icon(Icons.Filled.Menu, contentDescription = "Open menu")
                    }
                },
                actions = {
                    TextButton(onClick = { sortOpen = true }) {
                        Text("Sort")
                    }
                    DropdownMenu(expanded = sortOpen, onDismissRequest = { sortOpen = false }) {
                        NoteSort.entries.forEach { sort ->
                            DropdownMenuItem(
                                text = { Text(if (sort == settings.sort) sort.label + " (current)" else sort.label) },
                                onClick = {
                                    viewModel.setSort(sort)
                                    sortOpen = false
                                }
                            )
                        }
                    }
                    IconButton(onClick = { viewModel.toggleLayout() }) {
                        Icon(
                            Icons.Filled.List,
                            contentDescription = if (settings.layout == ListLayout.TWO_COLUMN) {
                                "Switch to a single column"
                            } else {
                                "Switch to two columns"
                            }
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { newNoteSheet = true },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Filled.Add, contentDescription = "New note", tint = MaterialTheme.colorScheme.onPrimary)
            }
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { viewModel.setQuery(it) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotBlank()) {
                        IconButton(onClick = { viewModel.setQuery("") }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search")
                        }
                    }
                },
                placeholder = { Text("Search notes") },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )

            if (notes.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (query.isBlank()) "No notes yet. Tap + to write one."
                        else "Nothing matches \"$query\".",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (settings.layout == ListLayout.TWO_COLUMN) {
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(2),
                    // Room at the bottom so the floating button never sits on top of a note.
                    contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalItemSpacing = 12.dp,
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(
                        notes,
                        key = { _, note -> note.id },
                        span = { index, note ->
                            val style = note.toCardData(index, settings, 0).styleId
                            if (style in wideStyles) StaggeredGridItemSpan.FullLine else StaggeredGridItemSpan.SingleLane
                        }
                    ) { index, note ->
                        NoteCardItem(
                            note = note,
                            index = index,
                            settings = settings,
                            onOpen = { onOpenNote(note.id) },
                            onPin = { viewModel.togglePin(note) },
                            onArchive = { viewModel.archive(note) },
                            onTrash = { viewModel.trash(note) },
                            onCardStyle = { picked -> viewModel.setCardStyle(note, picked) }
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(notes, key = { _, note -> note.id }) { index, note ->
                        NoteCardItem(
                            note = note,
                            index = index,
                            settings = settings,
                            onOpen = { onOpenNote(note.id) },
                            onPin = { viewModel.togglePin(note) },
                            onArchive = { viewModel.archive(note) },
                            onTrash = { viewModel.trash(note) },
                            onCardStyle = { picked -> viewModel.setCardStyle(note, picked) }
                        )
                    }
                }
            }
        }
    }

    if (newNoteSheet) {
        ModalBottomSheet(
            onDismissRequest = { newNoteSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("New note", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "Start blank, or from a template that already has the headings in it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                NoteTemplate.entries.forEach { template ->
                    Surface(
                        onClick = {
                            newNoteSheet = false
                            onNewNote(template)
                        },
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Text(template.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                template.blurb,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}


/** The styles whose card is horizontal, so two of them cannot sit side by side. */
internal val wideStyles = setOf("ticket", "boarding_pass", "terminal", "logcat")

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
        meta = StyleMeta(
            author = fields.author,
            rating = fields.rating,
            page = fields.page,
            percent = fields.percent,
            sleepMinutes = fields.sleep,
            days = fields.days,
            period = fields.period,
            fromCode = fields.fromCode,
            fromCity = fields.fromCity,
            toCode = fields.toCode,
            toCity = fields.toCity,
            gate = fields.gate,
            date = fields.date,
            time = fields.time
        )
    )
}

/** One card, plus the note's menu, which opens on a long press. */
@Composable
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
private fun NoteCardItem(
    note: Note,
    index: Int,
    settings: AppSettings,
    onOpen: () -> Unit,
    onPin: () -> Unit,
    onArchive: () -> Unit,
    onTrash: () -> Unit,
    onCardStyle: (String?) -> Unit
) {
    var menuOpen by remember(note.id) { mutableStateOf(false) }
    var styleSheet by remember(note.id) { mutableStateOf(false) }
    val data = note.toCardData(index, settings)
    if (styleSheet) {
        ModalBottomSheet(
            onDismissRequest = { styleSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            CardStylePickerSheet(
                note = data,
                chosen = note.cardStyle,
                onPick = { picked ->
                    styleSheet = false
                    onCardStyle(picked)
                }
            )
        }
    }
    Box {
        NoteCard(
            data = data,
            callbacks = NoteCardCallbacks(
                onClick = onOpen,
                onLongClick = { menuOpen = true }
            )
        )
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text(if (note.pinned) "Unpin" else "Pin") },
                leadingIcon = { Icon(Icons.Filled.Star, contentDescription = null) },
                onClick = {
                    menuOpen = false
                    onPin()
                }
            )
            DropdownMenuItem(
                text = { Text("Archive") },
                leadingIcon = { Icon(Icons.Filled.List, contentDescription = null) },
                onClick = {
                    menuOpen = false
                    onArchive()
                }
            )
            DropdownMenuItem(
                text = { Text("Card style") },
                leadingIcon = { Icon(Icons.Filled.Star, contentDescription = null) },
                onClick = {
                    menuOpen = false
                    styleSheet = true
                }
            )
            DropdownMenuItem(
                text = { Text("Move to trash") },
                leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                onClick = {
                    menuOpen = false
                    onTrash()
                }
            )
        }
    }
}
