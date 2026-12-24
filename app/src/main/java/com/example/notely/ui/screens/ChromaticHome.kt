package com.example.notely.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.notely.domain.ListLayout
import com.example.notely.domain.Note
import com.example.notely.domain.NoteSort
import com.example.notely.domain.NoteTemplate
import com.example.notely.ui.styles.NoteCardCallbacks
import com.example.notely.ui.styles.chromatic.ChromaticNoteCard
import com.example.notely.ui.styles.chromatic.chromaticSpansFullWidth
import com.example.notely.ui.theme.Chromatic
import com.example.notely.ui.theme.ChromaticPage
import com.example.notely.ui.theme.ChromaticSkin
import com.example.notely.ui.theme.LocalIsDarkTheme
import com.example.notely.ui.theme.Poppins
import com.example.notely.ui.theme.accentBrush
import com.example.notely.ui.theme.chromaticSkin
import com.example.notely.vm.NotesViewModel

/**
 * The notes screen in Chromatic Studio: a branded header, a pill search field, the existing
 * destinations as chips, the notes as tiles with the four card personalities, and the floating
 * button. Every control here calls exactly what the previous screen called; only the drawing
 * changed.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChromaticNotesListScreen(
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
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val query by viewModel.queryText.collectAsStateWithLifecycle()
    val dark = LocalIsDarkTheme.current
    val skin = chromaticSkin(dark)
    var sortOpen by remember { mutableStateOf(false) }
    var newNoteSheet by remember { mutableStateOf(false) }

    ChromaticPage(skin) {
        Column(Modifier.fillMaxSize()) {
            ChromaticHeader(
                skin = skin,
                currentSort = settings.sort,
                sortOpen = sortOpen,
                onSortOpen = { sortOpen = true },
                onDismissSort = { sortOpen = false },
                onPickSort = { sort ->
                    viewModel.setSort(sort)
                    sortOpen = false
                },
                layoutTwoColumns = settings.layout == ListLayout.TWO_COLUMN,
                onToggleLayout = { viewModel.toggleLayout() },
                onOpenSettings = onOpenSettings,
                onOpenMenu = onOpenMenu
            )

            ChromaticSearch(
                skin = skin,
                query = query,
                onQuery = { viewModel.setQuery(it) }
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
            ) {
                item {
                    NavChip(
                        skin = skin,
                        label = "All notes",
                        icon = Icons.Filled.Edit,
                        count = notes.size,
                        selected = true,
                        onClick = {}
                    )
                }
                item {
                    NavChip(skin = skin, label = "Labels", icon = Icons.Filled.List, count = labelsCount, selected = false, onClick = onOpenLabels)
                }
                item {
                    NavChip(skin = skin, label = "Archive", icon = Icons.Filled.Star, count = archivedCount, selected = false, onClick = onOpenArchive)
                }
                item {
                    NavChip(skin = skin, label = "Trash", icon = Icons.Filled.Delete, count = trashCount, selected = false, onClick = onOpenTrash)
                }
            }

            Box(Modifier.fillMaxSize()) {
                if (notes.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = if (query.isBlank()) "No notes yet. Tap + to write one."
                            else "Nothing matches \"$query\".",
                            style = MaterialTheme.typography.bodyLarge,
                            fontFamily = Poppins,
                            color = skin.inkSoft
                        )
                    }
                } else if (settings.layout == ListLayout.TWO_COLUMN) {
                    LazyVerticalStaggeredGrid(
                        columns = StaggeredGridCells.Fixed(2),
                        contentPadding = PaddingValues(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 120.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalItemSpacing = 12.dp,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(
                            count = notes.size,
                            key = { index -> notes[index].id },
                            span = { index ->
                                if (chromaticSpansFullWidth(notes[index].toCardData(index, settings))) {
                                    StaggeredGridItemSpan.FullLine
                                } else {
                                    StaggeredGridItemSpan.SingleLane
                                }
                            }
                        ) { index ->
                            val note = notes[index]
                            ChromaticNoteItem(
                                note = note,
                                index = index,
                                settings = settings,
                                skin = skin,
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
                        contentPadding = PaddingValues(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 120.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(notes, key = { _, note -> note.id }) { index, note ->
                            ChromaticNoteItem(
                                note = note,
                                index = index,
                                settings = settings,
                                skin = skin,
                                onOpen = { onOpenNote(note.id) },
                                onPin = { viewModel.togglePin(note) },
                                onArchive = { viewModel.archive(note) },
                                onTrash = { viewModel.trash(note) },
                                onCardStyle = { picked -> viewModel.setCardStyle(note, picked) }
                            )
                        }
                    }
                }

                // The floating button: violet gradient, white plus, its own soft glow.
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 22.dp, bottom = 26.dp)
                        .size(62.dp)
                        .shadow(
                            elevation = 18.dp,
                            shape = CircleShape,
                            ambientColor = Chromatic.ElectricViolet.copy(alpha = 0.55f),
                            spotColor = Chromatic.ElectricViolet.copy(alpha = 0.55f)
                        )
                        .clip(CircleShape)
                        .background(skin.accentBrush())
                        .clickable { newNoteSheet = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Add,
                        contentDescription = "New note",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        }
    }

    if (newNoteSheet) {
        ModalBottomSheet(
            onDismissRequest = { newNoteSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = skin.glassStrong
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "New note",
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = Poppins,
                    fontWeight = FontWeight.Bold,
                    color = skin.ink
                )
                Text(
                    text = "Start blank, or from a template that already has the headings in it.",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = Poppins,
                    color = skin.inkSoft
                )
                NoteTemplate.entries.forEach { template ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(skin.chip.copy(alpha = if (dark) 0.55f else 1f))
                            .clickable {
                                newNoteSheet = false
                                onNewNote(template)
                            }
                            .padding(14.dp)
                    ) {
                        Column {
                            Text(
                                template.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = Poppins,
                                fontWeight = FontWeight.SemiBold,
                                color = skin.ink
                            )
                            Text(
                                template.blurb,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = Poppins,
                                color = skin.inkSoft
                            )
                        }
                    }
                }
            }
        }
    }
}

/* ------------------------------------------------------------------ header */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChromaticHeader(
    skin: ChromaticSkin,
    currentSort: NoteSort,
    sortOpen: Boolean,
    onSortOpen: () -> Unit,
    onDismissSort: () -> Unit,
    onPickSort: (NoteSort) -> Unit,
    layoutTwoColumns: Boolean,
    onToggleLayout: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenMenu: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 16.dp, top = 18.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // The app's mark is also the way into the drawer, which is how the app has always
        // reached Archive, Trash, Labels and Settings beyond the chips.
        Box(
            Modifier
                .size(44.dp)
                .clickable(onClickLabel = "Open menu", onClick = onOpenMenu)
                .semantics { contentDescription = "Open menu" }
                .shadow(12.dp, RoundedCornerShape(15.dp), ambientColor = Chromatic.ElectricViolet.copy(alpha = 0.45f), spotColor = Chromatic.ElectricViolet.copy(alpha = 0.45f))
                .clip(RoundedCornerShape(15.dp))
                .background(skin.accentBrush()),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .size(17.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color.White.copy(alpha = 0.92f))
            )
            Box(
                Modifier
                    .padding(top = 9.dp)
                    .size(width = 8.dp, height = 2.dp)
                    .background(Chromatic.Gold, RoundedCornerShape(2.dp))
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "Notely",
                fontFamily = Poppins,
                fontWeight = FontWeight.Bold,
                fontSize = 23.sp,
                lineHeight = 27.sp,
                color = skin.ink
            )
            Text(
                "Capture • Organize • Remember",
                fontFamily = Poppins,
                fontSize = 9.5.sp,
                lineHeight = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = skin.inkSoft
            )
        }
        // The sort control, as the reference has it: prominent, not a menu item.
        Box {
            Row(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .shadow(10.dp, RoundedCornerShape(50), ambientColor = Chromatic.ElectricViolet.copy(alpha = 0.45f), spotColor = Chromatic.ElectricViolet.copy(alpha = 0.45f))
                    .background(skin.accentBrush())
                    .clickable { onSortOpen() }
                    .padding(start = 13.dp, end = 9.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    currentSort.label,
                    fontFamily = Poppins,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.5.sp,
                    color = Color.White,
                    maxLines = 1
                )
                Icon(
                    Icons.Filled.ArrowDropDown,
                    contentDescription = "Sort",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
            DropdownMenu(expanded = sortOpen, onDismissRequest = onDismissSort) {
                NoteSort.entries.forEach { sort ->
                    DropdownMenuItem(
                        text = { Text(if (sort == currentSort) sort.label + " (current)" else sort.label) },
                        onClick = { onPickSort(sort) }
                    )
                }
            }
        }
        Spacer(Modifier.width(6.dp))
        GlassIconButton(
            skin = skin,
            onClick = onToggleLayout,
            description = if (layoutTwoColumns) "Switch to a single column" else "Switch to two columns"
        ) {
            Icon(
                Icons.Filled.List,
                contentDescription = null,
                tint = skin.ink,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.width(6.dp))
        GlassIconButton(skin = skin, onClick = onOpenSettings, description = "Settings") {
            Icon(Icons.Filled.Settings, contentDescription = null, tint = skin.ink, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun GlassIconButton(
    skin: ChromaticSkin,
    onClick: () -> Unit,
    description: String,
    content: @Composable () -> Unit
) {
    Box(
        Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(skin.glassStrong.copy(alpha = if (skin.dark) 0.9f else 1f))
            .border(1.dp, skin.glassBorder, CircleShape)
            .clickable(onClickLabel = description, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { content() }
}

/* ------------------------------------------------------------------ search */

@Composable
private fun ChromaticSearch(
    skin: ChromaticSkin,
    query: String,
    onQuery: (String) -> Unit
) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .shadow(14.dp, RoundedCornerShape(28.dp), ambientColor = skin.shadow, spotColor = skin.shadow)
            .clip(RoundedCornerShape(28.dp))
            .background(if (skin.dark) skin.glass else Color(0xFFFFFDFF))
            .border(1.dp, if (skin.dark) skin.glassBorder else Color(0xFFE3DAFF), RoundedCornerShape(28.dp))
    ) {
        TextField(
            value = query,
            onValueChange = onQuery,
            singleLine = true,
            placeholder = {
                Text(
                    "Search your notes",
                    fontFamily = Poppins,
                    fontSize = 13.sp,
                    color = skin.inkFaint
                )
            },
            leadingIcon = {
                Icon(Icons.Filled.Search, contentDescription = null, tint = skin.accent, modifier = Modifier.size(19.dp))
            },
            trailingIcon = {
                if (query.isNotBlank()) {
                    Box(
                        Modifier
                            .padding(end = 10.dp)
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(skin.chip)
                            .clickable { onQuery("") },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = skin.chipInk, modifier = Modifier.size(14.dp))
                    }
                }
            },
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                disabledContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                cursorColor = skin.accent,
                focusedTextColor = skin.ink,
                unfocusedTextColor = skin.ink
            ),
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/* ------------------------------------------------------------------ chips */

@Composable
private fun NavChip(
    skin: ChromaticSkin,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(50)
    Row(
        Modifier
            .clip(shape)
            .then(
                if (selected) Modifier
                    .shadow(10.dp, shape, ambientColor = Chromatic.ElectricViolet.copy(alpha = 0.5f), spotColor = Chromatic.ElectricViolet.copy(alpha = 0.5f))
                    .background(skin.accentBrush())
                else Modifier
                    .background(skin.chip.copy(alpha = if (skin.dark) 0.6f else 1f))
                    .border(1.dp, if (skin.dark) skin.glassBorder else Color(0xFFE9E1FF), shape)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (selected) Color.White else skin.chipInk,
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.width(7.dp))
        Text(
            label,
            fontFamily = Poppins,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            fontSize = 11.sp,
            color = if (selected) Color.White else skin.chipInk
        )
        if (count > 0) {
            Spacer(Modifier.width(6.dp))
            Box(
                Modifier
                    .background(
                        if (selected) Color.White.copy(alpha = 0.22f) else skin.accent.copy(alpha = 0.14f),
                        RoundedCornerShape(50)
                    )
                    .padding(horizontal = 6.dp, vertical = 1.dp)
            ) {
                Text(
                    count.toString(),
                    fontFamily = Poppins,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    color = if (selected) Color.White else skin.accent
                )
            }
        }
    }
}

/* ------------------------------------------------------------------ one note */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChromaticNoteItem(
    note: Note,
    index: Int,
    settings: com.example.notely.domain.AppSettings,
    skin: ChromaticSkin,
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
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = skin.glassStrong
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
        ChromaticNoteCard(
            data = data,
            skin = skin,
            onOpen = onOpen,
            onLongClick = { menuOpen = true }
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
