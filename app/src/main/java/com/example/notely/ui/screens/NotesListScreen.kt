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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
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
import com.example.notely.domain.Note
import com.example.notely.ui.theme.LocalIsDarkTheme
import com.example.notely.domain.NoteAppearance
import com.example.notely.domain.NoteSort
import com.example.notely.domain.NoteStyle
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
                    IconButton(onClick = { viewModel.toggleGridView() }) {
                        Icon(
                            Icons.Filled.List,
                            contentDescription = if (settings.gridView) "Switch to list" else "Switch to grid"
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
            } else if (settings.gridView) {
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(2),
                    // Room at the bottom so the floating button never sits on top of a note.
                    contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalItemSpacing = 12.dp,
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(
                        items = notes,
                        key = { it.id },
                        span = { note ->
                            // Paper reads as a sheet of paper, so it takes the whole width.
                            if (note.style == NoteStyle.PAPER) StaggeredGridItemSpan.FullLine
                            else StaggeredGridItemSpan.SingleLane
                        }
                    ) { note ->
                        NoteCard(
                            note = note,
                            onOpen = { onOpenNote(note.id) },
                            onPin = { viewModel.togglePin(note) },
                            onArchive = { viewModel.archive(note) },
                            onTrash = { viewModel.trash(note) }
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(notes, key = { it.id }) { note ->
                        NoteCard(
                            note = note,
                            onOpen = { onOpenNote(note.id) },
                            onPin = { viewModel.togglePin(note) },
                            onArchive = { viewModel.archive(note) },
                            onTrash = { viewModel.trash(note) }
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

@Composable
private fun NoteCard(
    note: Note,
    onOpen: () -> Unit,
    onPin: () -> Unit,
    onArchive: () -> Unit,
    onTrash: () -> Unit
) {
    val dark = LocalIsDarkTheme.current
    val look = NoteAppearance.surface(note.style, note.color, dark)
    var menuOpen by remember { mutableStateOf(false) }

    val body: @Composable () -> Unit = {
        // Paper keeps its text clear of the ruled margin line; Minimal needs almost no inset.
        val inset = when (note.style) {
            NoteStyle.MINIMAL -> 6.dp
            NoteStyle.PAPER -> 16.dp
            else -> 16.dp
        }
        val startInset = if (note.style == NoteStyle.PAPER) 34.dp else inset
        Column(
            Modifier.padding(start = startInset, top = inset, end = inset, bottom = inset),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    text = note.title.ifBlank { "Untitled" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(look.title),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (note.pinned) {
                    Icon(
                        Icons.Filled.Star,
                        contentDescription = "Pinned",
                        tint = Color(look.meta),
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
            }
            val preview = note.preview()
            if (preview.isNotBlank()) {
                Text(
                    text = preview,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(look.body),
                    maxLines = 8,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = formatDate(note.updatedAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(look.meta),
                    modifier = Modifier.weight(1f)
                )
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Note actions", tint = Color(look.meta))
                    }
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
        }
    }

    when (note.style) {
        // No card at all: the text sits on the page, with a small dot carrying the colour.
        NoteStyle.MINIMAL -> Box(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpen)
        ) {
            Row(Modifier.padding(vertical = 6.dp)) {
                ColourDot(
                    colour = Color(
                        NoteAppearance.blend(
                            if (dark) note.color.dark else note.color.light,
                            look.title,
                            0.2
                        )
                    ),
                    dark = dark
                )
                Box(Modifier.weight(1f)) { body() }
            }
        }

        // Border only, in the note's own colour, on tight corners.
        NoteStyle.OUTLINE -> Surface(
            onClick = onOpen,
            shape = RoundedCornerShape(8.dp),
            color = Color.Transparent,
            border = BorderStroke(2.dp, Color(look.border ?: look.body)),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) { body() }

        // Square, flat, full width, with a margin line down the left like a ruled page.
        NoteStyle.PAPER -> Surface(
            onClick = onOpen,
            shape = RoundedCornerShape(0.dp),
            color = Color(look.fill ?: NoteAppearance.page(dark)),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                Modifier
                    .paperGrain(Color(look.title))
                    .paperMarginLine(Color(look.meta))
            ) { body() }
        }

        // The colour takes the whole tile and the text has flipped for contrast.
        NoteStyle.FILLED -> Surface(
            onClick = onOpen,
            shape = RoundedCornerShape(28.dp),
            color = Color(look.fill ?: NoteAppearance.page(dark)),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) { body() }

        // The original raised card: a pale tint, medium corners and a real shadow.
        NoteStyle.CLASSIC -> Surface(
            onClick = onOpen,
            shape = RoundedCornerShape(16.dp),
            color = Color(look.fill ?: NoteAppearance.page(dark)),
            tonalElevation = 2.dp,
            shadowElevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) { body() }
    }
}

/** The colour marker Minimal uses instead of a card. */
@Composable
private fun ColourDot(colour: Color, dark: Boolean) {
    Box(
        Modifier
            .padding(start = 4.dp, end = 10.dp, top = 6.dp)
            .size(16.dp)
            .background(colour, CircleShape)
            .border(1.dp, if (dark) Color(0x33FFFFFF) else Color(0x22000000), CircleShape)
    )
}

/** The ruled margin of Paper: one thin vertical line, inset from the left edge. */
private fun Modifier.paperMarginLine(ink: Color): Modifier = drawBehind {
    val x = 22.dp.toPx()
    drawLine(
        color = ink.copy(alpha = 0.35f),
        start = Offset(x, 0f),
        end = Offset(x, size.height),
        strokeWidth = 1.dp.toPx()
    )
}

/**
 * A faint, evenly spaced dot grid, drawn rather than shipped as an image so Paper costs nothing in
 * the APK. The dots are deterministic, so the card looks the same every time it is drawn.
 */
private fun Modifier.paperGrain(tint: Color): Modifier = drawBehind {
    val step = 7.dp.toPx()
    val radius = 0.55.dp.toPx()
    val dot = tint.copy(alpha = 0.05f)
    var y = step / 2f
    var row = 0
    while (y < size.height) {
        var x = if (row % 2 == 0) step / 2f else step
        while (x < size.width) {
            drawCircle(color = dot, radius = radius, center = Offset(x, y))
            x += step
        }
        y += step
        row++
    }
}

private fun formatDate(millis: Long): String =
    SimpleDateFormat("d MMM, HH:mm", Locale.getDefault()).format(Date(millis))
