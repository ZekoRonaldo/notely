package com.example.notely.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.notely.ai.AiAction
import com.example.notely.ai.PromptTemplates
import com.example.notely.domain.Note
import com.example.notely.domain.NoteAppearance
import com.example.notely.ui.editor.editorFrame
import com.example.notely.ui.editor.readableInk
import com.example.notely.domain.NoteColor
import com.example.notely.domain.NoteStyle
import com.example.notely.ui.theme.LocalIsDarkTheme
import com.example.notely.vm.AiUi
import com.example.notely.vm.EditorViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditorScreen(
    viewModel: EditorViewModel,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val ai by viewModel.ai.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    var bodyValue by remember(state.id) { mutableStateOf(TextFieldValue(state.body)) }
    androidx.compose.runtime.LaunchedEffect(state.body) {
        if (state.body != bodyValue.text) {
            bodyValue = bodyValue.copy(text = state.body, selection = TextRange(state.body.length))
        }
    }
    var colorSheet by remember { mutableStateOf(false) }
    var newItem by remember { mutableStateOf("") }
    var newLabel by remember { mutableStateOf("") }
    val dark = LocalIsDarkTheme.current
    // The editor wears the note's card style: same paper, same ink, same typeface.
    val skin = com.example.notely.ui.editor.editorSkinFor(
        styleId = state.cardStyle,
        color = Color(if (dark) state.color.dark else state.color.light),
        dark = dark,
        noteId = state.id
    )
    val scroll = rememberScrollState()

    DisposableEffect(Unit) {
        onDispose { viewModel.saveNow() }
    }

    Scaffold(
        containerColor = skin.background,
        topBar = {
            TopAppBar(
                title = {},
                colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
                    containerColor = skin.topBar,
                    titleContentColor = skin.onTopBar,
                    navigationIconContentColor = skin.onTopBar,
                    actionIconContentColor = skin.onTopBar
                ),
                navigationIcon = {
                    IconButton(onClick = {
                        viewModel.saveNow()
                        onBack()
                    }) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    val barButton = androidx.compose.material3.ButtonDefaults.textButtonColors(
                        contentColor = skin.onTopBar,
                        disabledContentColor = skin.onTopBar.copy(alpha = 0.38f)
                    )
                    TextButton(onClick = { viewModel.undo() }, enabled = state.canUndo, colors = barButton) {
                        Text("Undo")
                    }
                    TextButton(onClick = { viewModel.redo() }, enabled = state.canRedo, colors = barButton) {
                        Text("Redo")
                    }
                    TextButton(onClick = { viewModel.openAi() }, colors = barButton) {
                        Text("AI")
                    }
                    IconButton(onClick = { colorSheet = true }) {
                        Icon(Icons.Filled.Create, contentDescription = "Note colour")
                    }
                    IconButton(onClick = { viewModel.togglePin() }) {
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = if (state.pinned) "Unpin" else "Pin",
                            tint = if (state.pinned) skin.onTopBar else skin.onTopBar.copy(alpha = 0.55f)
                        )
                    }
                    IconButton(onClick = { viewModel.trash(onBack) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Move to trash")
                    }
                }
            )
        },
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // The status line sits on the page, not on a bar, so its ink is chosen against the
                // page like every other hint: metaInk first, and the contrast rule when that fades.
                val footerInk = readableInk(skin.metaInk, skin.background, minimum = 3.0)
                Text(
                    text = "${state.wordCount} words  ·  ${state.charCount} characters",
                    style = MaterialTheme.typography.labelMedium,
                    color = footerInk
                )
                Text(
                    text = "Saves as you type",
                    style = MaterialTheme.typography.labelSmall,
                    color = footerInk
                )
            }
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .editorFrame(skin)
                .verticalScroll(scroll)
                .padding(horizontal = 16.dp)
        ) {
            TextField(
                value = state.title,
                onValueChange = viewModel::setTitle,
                placeholder = {
                    Text(
                        "Title",
                        fontFamily = skin.titleFont,
                        fontSize = skin.titleSize,
                        color = skin.hintInk
                    )
                },
                textStyle = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = skin.titleFont,
                    fontSize = skin.titleSize,
                    lineHeight = skin.titleSize * 1.2f,
                    fontWeight = FontWeight.Medium,
                    color = skin.titleInk
                ),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedTextColor = skin.titleInk,
                    unfocusedTextColor = skin.titleInk,
                    cursorColor = skin.accent
                ),
                modifier = Modifier.fillMaxWidth()
            )
            TextField(
                value = bodyValue,
                onValueChange = { newValue ->
                    bodyValue = newValue
                    viewModel.setBody(newValue.text)
                    val sel = newValue.selection
                    viewModel.setSelection(if (sel.collapsed) null else minOf(sel.start, sel.end)..(maxOf(sel.start, sel.end) - 1))
                },
                placeholder = {
                    Text(
                        "Start writing…",
                        fontFamily = skin.bodyFont,
                        fontSize = skin.bodySize,
                        color = skin.hintInk
                    )
                },
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = skin.bodyFont,
                    fontSize = skin.bodySize,
                    lineHeight = skin.bodyLineHeight,
                    color = skin.bodyInk
                ),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedTextColor = skin.bodyInk,
                    unfocusedTextColor = skin.bodyInk,
                    cursorColor = skin.accent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 160.dp)
            )

            // Checklist
            Text(
                text = "Checklist",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = skin.bodyInk,
                modifier = Modifier.padding(top = 16.dp, bottom = 4.dp)
            )
            state.checklist.forEach { item ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = item.checked, onCheckedChange = { viewModel.toggleChecklistItem(item.id) })
                    TextField(
                        value = item.text,
                        onValueChange = { viewModel.setChecklistText(item.id, it) },
                        textStyle = MaterialTheme.typography.bodyMedium,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { viewModel.removeChecklistItem(item.id) }) {
                        Icon(Icons.Filled.Close, contentDescription = "Remove item")
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedTextColor = skin.bodyInk,
                        unfocusedTextColor = skin.bodyInk,
                        focusedBorderColor = skin.actionInk,
                        unfocusedBorderColor = skin.metaInk.copy(alpha = 0.6f),
                        focusedPlaceholderColor = skin.hintInk,
                        unfocusedPlaceholderColor = skin.hintInk,
                        cursorColor = skin.actionInk
                    ),
                    value = newItem,
                    onValueChange = { newItem = it },
                    placeholder = { Text("Add an item") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        viewModel.addChecklistItem(newItem)
                        newItem = ""
                    }),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    viewModel.addChecklistItem(newItem)
                    newItem = ""
                }) {
                    Icon(Icons.Filled.Add, contentDescription = "Add checklist item")
                }
            }

            // Labels
            Text(
                text = "Labels",
                color = skin.bodyInk,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 16.dp, bottom = 4.dp)
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.labels.forEach { label ->
                    InputChip(
                        selected = false,
                        onClick = { viewModel.removeLabel(label) },
                        label = { Text(label) },
                        trailingIcon = { Icon(Icons.Filled.Close, contentDescription = "Remove label") }
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedTextColor = skin.bodyInk,
                        unfocusedTextColor = skin.bodyInk,
                        focusedBorderColor = skin.actionInk,
                        unfocusedBorderColor = skin.metaInk.copy(alpha = 0.6f),
                        focusedPlaceholderColor = skin.hintInk,
                        unfocusedPlaceholderColor = skin.hintInk,
                        cursorColor = skin.actionInk
                    ),
                    value = newLabel,
                    onValueChange = { newLabel = it },
                    placeholder = { Text("Add a label") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = {
                        viewModel.addLabel(newLabel)
                        newLabel = ""
                    },
                    colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                        contentColor = skin.actionInk
                    )
                ) { Text("Add") }
            }

            Box(Modifier.size(24.dp))
        }
    }

    if (colorSheet) {
        ModalBottomSheet(
            onDismissRequest = { colorSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "The card style is chosen from the note's own menu on the list, " +
                        "where you can see all twelve drawn with this note's text.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider()
                Text("Colour", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                // A plain wrapping row rather than a lazy grid: a lazy grid inside a bottom sheet has
                // no height to measure against and came out invisible on a real phone.
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    NoteColor.entries.forEach { color ->
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .semantics {
                                    contentDescription = "Colour ${color.label}"
                                    selected = color == state.color
                                }
                                .background(Color(if (dark) color.dark else color.light), CircleShape)
                                .border(
                                    width = if (color == state.color) 3.dp else 1.dp,
                                    color = if (color == state.color) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant,
                                    shape = CircleShape
                                )
                                .clickable { viewModel.setColor(color) }
                        )
                    }
                }
                HorizontalDivider()
                // A live preview, because the note behind the sheet is dimmed by the scrim and a pick
                // there is invisible until the sheet closes.
                Text("Preview", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                val preview = NoteAppearance.surface(state.style, state.color, dark)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(preview.fill ?: NoteAppearance.page(dark)),
                    border = preview.border?.let { BorderStroke(1.5.dp, Color(it)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "This is how the note will look",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(preview.title)
                        )
                        Text(
                            state.style.label + " · " + state.color.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(preview.body)
                        )
                    }
                }
                Text(
                    text = "Text stays readable on every style and colour, in light and dark.",
                    style = MaterialTheme.typography.bodySmall,
                    color = skin.metaInk
                )
                Button(
                    onClick = {
                        viewModel.saveNow()
                        colorSheet = false
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Done")
                }
            }
        }
    }

    if (ai !is AiUi.Hidden) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.closeAi() },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            AiSheetContent(
                state = ai,
                clipboard = { text -> clipboard.setText(AnnotatedString(text)) },
                onChoose = { action, language -> viewModel.chooseAction(action, language) },
                onAcceptConsent = { viewModel.acceptConsentAndRun() },
                onDeclineConsent = { viewModel.declineConsent() },
                onReplace = { result -> viewModel.applyAiReplace(result) },
                onInsert = { result -> viewModel.applyAiInsert(result) },
                onRetry = { viewModel.retryAi() },
                onClose = { viewModel.closeAi() },
                onOpenSettings = {
                    viewModel.closeAi()
                    onOpenSettings()
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiSheetContent(
    state: AiUi,
    clipboard: (String) -> Unit,
    onChoose: (AiAction, String?) -> Unit,
    onAcceptConsent: () -> Unit,
    onDeclineConsent: () -> Unit,
    onReplace: (String) -> Unit,
    onInsert: (String) -> Unit,
    onRetry: () -> Unit,
    onClose: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var translating by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when (state) {
            AiUi.Hidden -> Unit

            AiUi.Actions -> {
                Text("AI actions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    "Applies to the text you selected, or the whole note if nothing is selected.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AiAction.entries.forEach { action ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                if (action == AiAction.TRANSLATE) translating = !translating
                                else onChoose(action, null)
                            },
                            label = { Text(action.shortLabel) }
                        )
                    }
                }
                if (translating) {
                    HorizontalDivider()
                    Text("Translate into", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PromptTemplates.languages.forEach { language ->
                            FilterChip(
                                selected = false,
                                onClick = { onChoose(AiAction.TRANSLATE, language) },
                                label = { Text(language) }
                            )
                        }
                    }
                }
            }

            is AiUi.NeedsKey -> {
                Text("A Gemini key is needed", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    "AI actions send the text you are working on to Google's Gemini API, and that needs your own API key. Add it in Settings and come back.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onOpenSettings) { Text("Open Settings") }
                    TextButton(onClick = onClose) { Text("Not now") }
                }
            }

            is AiUi.Consent -> {
                Text("Before the first AI action", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    "This sends the selected text, or the whole note if nothing is selected, to Google's Gemini API using your own key. Nothing else is sent: no other notes, no account details, no usage data. The answer comes back into this note only when you press Replace or Insert below.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onAcceptConsent) { Text("I understand, continue") }
                    TextButton(onClick = onDeclineConsent) { Text("Cancel") }
                }
            }

            is AiUi.Running -> {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp))
                    Text(state.action.label, style = MaterialTheme.typography.titleSmall)
                }
                Text(
                    text = state.result.ifBlank { "Thinking…" },
                    style = MaterialTheme.typography.bodyMedium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onClose) { Text("Cancel") }
                }
            }

            is AiUi.Done -> {
                Text(state.action.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("Original", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = state.original,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 120.dp)
                )
                Text("Gemini", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text(
                    text = state.result,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 200.dp)
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onReplace(state.result) }) { Text("Replace") }
                    Button(onClick = { onInsert(state.result) }) { Text("Insert below") }
                    TextButton(onClick = { clipboard(state.result) }) { Text("Copy") }
                    TextButton(onClick = onRetry) { Text("Retry") }
                    TextButton(onClick = onClose) { Text("Discard") }
                }
            }

            is AiUi.Failed -> {
                Text("That did not work", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(state.message, style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.needsKey) {
                        Button(onClick = onOpenSettings) { Text("Open Settings") }
                    } else {
                        Button(onClick = onRetry) { Text("Try again") }
                    }
                    TextButton(onClick = onClose) { Text("Close") }
                }
            }
        }
    }
}
