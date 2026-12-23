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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import com.example.notely.domain.FindReplace
import com.example.notely.domain.Links
import com.example.notely.domain.PasteSanitizer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.notely.ai.AiAction
import com.example.notely.ai.PromptTemplates
import com.example.notely.domain.BlockType
import com.example.notely.domain.FormattingActions
import com.example.notely.domain.InlineType
import com.example.notely.domain.Note
import com.example.notely.domain.RichSpansJson
import com.example.notely.domain.RichText
import com.example.notely.ui.editor.FormatCommand
import com.example.notely.ui.editor.FormatState
import com.example.notely.ui.editor.FormattingBar
import com.example.notely.ui.editor.FormattingPanel
import com.example.notely.ui.editor.RichTextStyle
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.example.notely.ui.editor.editorFrame
import com.example.notely.ui.editor.readableInk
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
    val tokens = com.example.notely.ui.styles.StyleCatalog.require(state.cardStyle)
    val skin = com.example.notely.ui.editor.editorSkinFor(tokens)
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    // The note style sets its own body size; the editor setting scales it from there.
    val bodySize = skin.bodySize * settings.editorTextSize.multiplier
    val bodyLineHeight = skin.bodyLineHeight * settings.editorTextSize.multiplier
    var bodyValue by remember(state.id) { mutableStateOf(TextFieldValue(state.body)) }
    var findQuery by remember { mutableStateOf("") }
    var findCase by remember { mutableStateOf(false) }
    var findWholeWord by remember { mutableStateOf(false) }
    val rich = remember(state.richSpans, state.body.length) {
        RichSpansJson.decode(state.richSpans, state.body.length)
    }
    val searchMatches = remember(state.body, findQuery, findCase, findWholeWord) {
        FindReplace.matches(state.body, findQuery, findCase, findWholeWord)
    }
    val richTransformation = remember(rich, tokens.id, bodySize, bodyLineHeight, searchMatches) {
        VisualTransformation { text ->
            TransformedText(
                RichTextStyle.annotated(text.text, rich, tokens, bodySize, bodyLineHeight, searchMatches),
                OffsetMapping.Identity
            )
        }
    }
    var panelOpen by remember { mutableStateOf(false) }
    var findOpen by remember { mutableStateOf(false) }
    var typingFormats by remember { mutableStateOf(setOf<InlineType>()) }
    var linkDialog by remember { mutableStateOf<LinkRequest?>(null) }
    var linkMenu by remember { mutableStateOf<com.example.notely.domain.InlineSpan?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var focusChecklist by remember { mutableStateOf(0) }
    val checklistFocus = remember { FocusRequester() }
    val checklistView = remember { BringIntoViewRequester() }
    val bodyFocus = remember { FocusRequester() }
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val systemClipboard = remember(context) {
        context.getSystemService(android.content.ClipboardManager::class.java)
    }
    val selection = bodyValue.selection
    val selStart = minOf(selection.start, selection.end).coerceIn(0, state.body.length)
    val selEnd = maxOf(selection.start, selection.end).coerceIn(0, state.body.length)
    val caretBlock = rich.blocks.firstOrNull { it.start <= selStart && selStart < it.end }
    val formatState = FormatState(
        bold = FormattingActions.isApplied(rich, selStart, selEnd, InlineType.BOLD),
        italic = FormattingActions.isApplied(rich, selStart, selEnd, InlineType.ITALIC),
        underline = FormattingActions.isApplied(rich, selStart, selEnd, InlineType.UNDERLINE),
        strike = FormattingActions.isApplied(rich, selStart, selEnd, InlineType.STRIKE),
        mixed = FormattingActions.isMixed(rich, selStart, selEnd, InlineType.BOLD),
        canUndo = state.canUndo,
        canRedo = state.canRedo,
        block = caretBlock?.type ?: BlockType.PARAGRAPH,
        align = caretBlock?.align,
        direction = caretBlock?.direction,
        lineSpacing = caretBlock?.lineSpacing,
        wordCount = state.wordCount,
        hasSelection = selEnd > selStart
    )
    fun commit(next: RichText, nextBody: String = state.body) {
        viewModel.setRichSpansOnly(RichSpansJson.encode(next, nextBody.length))
    }

    /** Puts [inserted] in place of the selection, carrying [addRich] with it when there is any. */
    fun replaceSelection(inserted: String, addRich: RichText? = null) {
        val nextBody = state.body.substring(0, selStart) + inserted + state.body.substring(selEnd)
        var shifted = rich.shifted(selStart, selEnd - selStart, inserted.length)
        if (addRich != null) {
            shifted = RichText(
                shifted.inline + addRich.inline.map { it.copy(start = it.start + selStart, end = it.end + selStart) },
                shifted.blocks + addRich.blocks.map { it.copy(start = it.start + selStart, end = it.end + selStart) }
            )
        }
        bodyValue = TextFieldValue(nextBody, TextRange(selStart + inserted.length))
        viewModel.setBodyWithFormatting(nextBody, RichSpansJson.encode(shifted, nextBody.length))
    }

    fun copySelection() {
        val text = state.body.substring(selStart, selEnd)
        if (text.isEmpty()) return
        // Plain text always goes on the clipboard; the rich channel carries the formatting when the
        // platform takes it, so a paste into another app keeps the bold and the links.
        val html = com.example.notely.domain.RichTextHtml.toHtml(text, rich, selStart)
        runCatching {
            systemClipboard?.setPrimaryClip(
                android.content.ClipData.newHtmlText("Note", text, html)
            )
        }.onFailure { clipboard.setText(AnnotatedString(text)) }
    }

    /** What the clipboard holds, sanitised: rich content keeps only the formats the spec allows. */
    fun paste(keepFormatting: Boolean) {
        val item = systemClipboard?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)
        val html = if (keepFormatting) item?.htmlText else null
        val plainText = item?.coerceToText(context)?.toString().orEmpty()
        val pasted = if (keepFormatting && !html.isNullOrBlank()) {
            PasteSanitizer.fromHtml(html)
        } else {
            PasteSanitizer.plain(plainText)
        }
        if (pasted.text.isEmpty()) return
        if (pasted.tooLarge) message = "That paste was very long, so it went in as plain text."
        replaceSelection(pasted.text, if (keepFormatting) pasted.rich else null)
    }

    fun runCommand(command: FormatCommand) {
        when (command) {
            is FormatCommand.Toggle -> {
                if (selEnd > selStart) {
                    commit(FormattingActions.toggleInline(rich, state.body.length, selStart, selEnd, command.type, command.value))
                } else {
                    typingFormats = if (command.type in typingFormats) typingFormats - command.type else typingFormats + command.type
                }
            }
            is FormatCommand.Apply -> {
                if (selEnd > selStart) {
                    commit(FormattingActions.applyInline(rich, state.body.length, selStart, selEnd, command.type, command.value))
                } else {
                    typingFormats = typingFormats + command.type
                }
            }
            is FormatCommand.Block -> commit(
                FormattingActions.setBlock(rich, state.body, selStart, selEnd, command.type)
            )
            is FormatCommand.Align -> commit(
                FormattingActions.setParagraph(
                    rich, state.body, selStart, selEnd,
                    align = command.value,
                    direction = caretBlock?.direction,
                    lineSpacing = caretBlock?.lineSpacing
                )
            )
            is FormatCommand.Direction -> commit(
                FormattingActions.setParagraph(
                    rich, state.body, selStart, selEnd,
                    align = caretBlock?.align,
                    direction = command.value,
                    lineSpacing = caretBlock?.lineSpacing
                )
            )
            is FormatCommand.LineSpacing -> commit(
                FormattingActions.setParagraph(
                    rich, state.body, selStart, selEnd,
                    align = caretBlock?.align,
                    direction = caretBlock?.direction,
                    lineSpacing = command.value
                )
            )
            FormatCommand.Indent -> {
                val level = caretBlock?.level ?: 0
                commit(FormattingActions.setBlock(rich, state.body, selStart, selEnd, BlockType.BULLET, level + 1))
            }
            FormatCommand.Outdent -> {
                val level = caretBlock?.level ?: 0
                commit(FormattingActions.setBlock(rich, state.body, selStart, selEnd, BlockType.BULLET, (level - 1).coerceAtLeast(0)))
            }
            FormatCommand.ClearFormatting -> commit(
                FormattingActions.clearInline(rich, state.body.length, selStart, selEnd)
            )
            FormatCommand.Undo -> viewModel.undo()
            FormatCommand.Redo -> viewModel.redo()
            FormatCommand.OpenPanel -> panelOpen = true
            FormatCommand.ClosePanel -> panelOpen = false
            FormatCommand.InsertDivider -> {
                val insert = if (state.body.isEmpty() || state.body.endsWith("\n")) "\n" else "\n\n"
                val nextBody = state.body.substring(0, selStart) + insert + state.body.substring(selStart)
                val shifted = rich.shifted(selStart, 0, insert.length)
                val blockStart = selStart + insert.length - 1
                val withRule = FormattingActions.setBlock(shifted, nextBody, blockStart, blockStart + 1, BlockType.DIVIDER)
                bodyValue = TextFieldValue(nextBody, androidx.compose.ui.text.TextRange(blockStart + 1))
                viewModel.setBodyWithFormatting(nextBody, RichSpansJson.encode(withRule, nextBody.length))
            }
            FormatCommand.Find -> findOpen = true
            FormatCommand.Link -> {
                val existing = linkAt(rich, selStart)
                if (existing != null) {
                    // The caret is on a link, so the button offers to open, edit or remove it.
                    linkMenu = existing
                } else {
                    linkDialog = LinkRequest(
                        text = state.body.substring(selStart, selEnd),
                        url = ""
                    )
                }
            }
            FormatCommand.InsertDateTime -> replaceSelection(dateTimeNow())
            FormatCommand.Checklist -> focusChecklist++
            FormatCommand.SelectAll -> {
                bodyValue = bodyValue.copy(selection = TextRange(0, state.body.length))
                bodyFocus.requestFocus()
            }
            FormatCommand.Copy -> copySelection()
            FormatCommand.Cut -> {
                copySelection()
                replaceSelection("")
            }
            FormatCommand.Paste -> paste(keepFormatting = !settings.pastePlainText)
            FormatCommand.PastePlain -> paste(keepFormatting = false)
            FormatCommand.OpenSettings -> onOpenSettings()
        }
    }

    /** The keyboard a hardware one offers: the spec's shortcuts, and nothing else taken away. */
    fun handleShortcut(event: androidx.compose.ui.input.key.KeyEvent): Boolean {
        if (event.type != KeyEventType.KeyDown) return false
        val ctrl = event.isCtrlPressed || event.isMetaPressed
        if (!ctrl) {
            return when (event.key) {
                Key.Tab -> {
                    runCommand(if (event.isShiftPressed) FormatCommand.Outdent else FormatCommand.Indent)
                    true
                }
                else -> false
            }
        }
        return when (event.key) {
            Key.B -> { runCommand(FormatCommand.Toggle(InlineType.BOLD)); true }
            Key.I -> { runCommand(FormatCommand.Toggle(InlineType.ITALIC)); true }
            Key.U -> { runCommand(FormatCommand.Toggle(InlineType.UNDERLINE)); true }
            Key.K -> { runCommand(FormatCommand.Link); true }
            Key.X -> {
                if (event.isShiftPressed) { runCommand(FormatCommand.Toggle(InlineType.STRIKE)); true } else false
            }
            Key.Z -> {
                if (event.isShiftPressed) runCommand(FormatCommand.Redo) else runCommand(FormatCommand.Undo)
                true
            }
            Key.Y -> { runCommand(FormatCommand.Redo); true }
            Key.F -> { runCommand(FormatCommand.Find); true }
            Key.A -> { runCommand(FormatCommand.SelectAll); true }
            else -> false
        }
    }

    /** Moves the selection to the next or previous match, so Find can be walked through a note. */
    fun goToMatch(forward: Boolean) {
        if (searchMatches.isEmpty()) return
        val target = if (forward) {
            searchMatches.firstOrNull { it.first >= selEnd } ?: searchMatches.first()
        } else {
            searchMatches.lastOrNull { it.last < selStart } ?: searchMatches.last()
        }
        bodyValue = bodyValue.copy(selection = TextRange(target.first, target.last + 1))
        runCatching { bodyFocus.requestFocus() }
    }

    androidx.compose.runtime.LaunchedEffect(focusChecklist) {
        if (focusChecklist > 0) {
            runCatching { checklistView.bringIntoView() }
            runCatching { checklistFocus.requestFocus() }
        }
    }

    androidx.compose.runtime.LaunchedEffect(state.body) {
        if (state.body != bodyValue.text) {
            bodyValue = bodyValue.copy(text = state.body, selection = TextRange(state.body.length))
        }
    }
    var styleSheet by remember { mutableStateOf(false) }
    var newItem by remember { mutableStateOf("") }
    var newLabel by remember { mutableStateOf("") }
    // The editor wears the note's style: same paper, same ink, same typeface, same header.
    val metaFields = com.example.notely.domain.StyleMetaJson.decode(state.styleMeta)
    val meta = com.example.notely.ui.styles.StyleMeta(
        author = metaFields.author,
        rating = metaFields.rating,
        page = metaFields.page,
        percent = metaFields.percent,
        days = metaFields.days,
        period = metaFields.period
    )
    val editorUpdatedAt = if (state.updatedAt > 0L) state.updatedAt else System.currentTimeMillis()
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
                    IconButton(onClick = { styleSheet = true }) {
                        Icon(Icons.Filled.Create, contentDescription = "Note style")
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
        // One shell for every style: backdrop, the card's header and its furniture, then the fields.
        com.example.notely.ui.editor.EditorShell(
            tokens = tokens,
            // The screen has its own title field, so the header does not print the title again.
            showTitle = false,
            data = com.example.notely.ui.styles.NoteCardData(
                id = state.id,
                title = state.title,
                body = state.body,
                category = state.labels.firstOrNull(),
                tags = state.labels,
                updatedAt = editorUpdatedAt,
                pinned = state.pinned,
                locked = false,
                checklistDone = state.checklist.count { it.checked },
                checklistTotal = state.checklist.size,
                hasAttachment = false,
                wordCount = state.wordCount,
                dayOfMonth = 1,
                position = 0,
                styleId = tokens.id,
                meta = meta
            ),
            modifier = Modifier.padding(padding)
        ) {
            Column(Modifier.fillMaxSize()) {
            // The formatting bar is pinned here, under the app bar and outside the scrolling
            // content, so it stays put while the note scrolls.
            if (settings.formattingBarMode == com.example.notely.domain.FormattingBarMode.ALWAYS ||
                selEnd > selStart
            ) {
                FormattingBar(tokens = tokens, state = formatState, onCommand = ::runCommand)
            }
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scroll)
            ) {
            if (findOpen) {
                FindReplaceDialog(
                    body = state.body,
                    query = findQuery,
                    onQueryChange = { findQuery = it },
                    caseSensitive = findCase,
                    onCaseChange = { findCase = it },
                    wholeWord = findWholeWord,
                    onWholeWordChange = { findWholeWord = it },
                    matchCount = searchMatches.size,
                    onNext = { goToMatch(forward = true) },
                    onPrevious = { goToMatch(forward = false) },
                    onReplaceFirst = { replacement ->
                        viewModel.replaceFirst(findQuery, replacement, selStart, findCase, findWholeWord)
                    },
                    onReplaceAll = { replacement ->
                        viewModel.replaceAll(findQuery, replacement, findCase, findWholeWord)
                    },
                    onDismiss = {
                        findOpen = false
                        findQuery = ""
                    }
                )
            }
            linkDialog?.let { request ->
                LinkDialog(
                    initialText = request.text,
                    initialUrl = request.url,
                    onApply = { text, url ->
                        linkDialog = null
                        val safe = Links.normalise(url)
                        if (safe == null) {
                            message = "That address cannot be a link: only http, https, mailto and tel."
                        } else {
                            val shown = text.ifBlank { safe }
                            val nextBody = state.body.substring(0, selStart) + shown + state.body.substring(selEnd)
                            var shifted = rich.shifted(selStart, selEnd - selStart, shown.length)
                            shifted = FormattingActions.applyInline(
                                shifted, nextBody.length, selStart, selStart + shown.length, InlineType.LINK, safe
                            )
                            bodyValue = TextFieldValue(nextBody, TextRange(selStart + shown.length))
                            viewModel.setBodyWithFormatting(nextBody, RichSpansJson.encode(shifted, nextBody.length))
                        }
                    },
                    onDismiss = { linkDialog = null }
                )
            }
            linkMenu?.let { span ->
                LinkActionsDialog(
                    url = span.value.orEmpty(),
                    onOpen = {
                        linkMenu = null
                        openLink(context, span.value)
                    },
                    onEdit = {
                        linkMenu = null
                        linkDialog = LinkRequest(
                            text = state.body.substring(span.start, span.end),
                            url = span.value.orEmpty()
                        )
                    },
                    onRemove = {
                        linkMenu = null
                        commit(FormattingActions.removeInline(rich, span.start, span.end, InlineType.LINK))
                    },
                    onDismiss = { linkMenu = null }
                )
            }
            message?.let { text ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodySmall,
                        color = readableInk(skin.metaInk, skin.background, minimum = 3.0),
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { message = null }) { Text("Dismiss") }
                }
            }
            if (panelOpen) {
                FormattingSheet(
                    tokens = tokens,
                    state = formatState,
                    onCommand = { command ->
                        panelOpen = false
                        runCommand(command)
                    },
                    onDismiss = { panelOpen = false }
                )
            }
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
                visualTransformation = richTransformation,
                onValueChange = { newValue ->
                    val old = bodyValue.text
                    val new = newValue.text
                    // Markdown shortcuts: heading, list, quote and code markers, a divider, and the
                    // paired inline markers. Applied as one edit, so a single Undo puts the typed
                    // characters back exactly as they were.
                    val shortcut = if (settings.markdownShortcuts) {
                        com.example.notely.domain.MarkdownShortcuts.onTyped(old, new, newValue.selection.end)
                    } else {
                        null
                    }
                    if (shortcut != null) {
                        val sEdit = editBetween(old, shortcut.text)
                        var sRich = rich.shifted(sEdit.first, sEdit.second, sEdit.third)
                        shortcut.blockRange?.let { range ->
                            shortcut.block?.let { type ->
                                sRich = RichText(
                                    sRich.inline,
                                    sRich.blocks + com.example.notely.domain.BlockSpan(range.first, range.last + 1, type)
                                )
                            }
                        }
                        shortcut.inlineRange?.let { range ->
                            shortcut.inline?.let { type ->
                                sRich = RichText(
                                    sRich.inline + com.example.notely.domain.InlineSpan(range.first, range.last + 1, type),
                                    sRich.blocks
                                )
                            }
                        }
                        bodyValue = androidx.compose.ui.text.input.TextFieldValue(
                            shortcut.text,
                            androidx.compose.ui.text.TextRange(shortcut.cursor)
                        )
                        viewModel.setBodyWithFormatting(
                            shortcut.text,
                            RichSpansJson.encode(sRich, shortcut.text.length)
                        )
                        return@TextField
                    }
                    val edit = editBetween(old, new)
                    var shifted = rich.shifted(edit.first, edit.second, edit.third)
                    val isPaste = edit.third > 1
                    if (typingFormats.isNotEmpty() && edit.third > 0 && !(isPaste && settings.pastePlainText)) {
                        typingFormats.forEach { type ->
                            shifted = RichText(
                                shifted.inline + com.example.notely.domain.InlineSpan(
                                    edit.first,
                                    edit.first + edit.third,
                                    type
                                ),
                                shifted.blocks
                            )
                        }
                    }
                    if (settings.autoLinkUrls && edit.third == 1) {
                        com.example.notely.domain.AutoLink.linkEndingAt(new, newValue.selection.end)?.let { found ->
                            shifted = RichText(
                                shifted.inline + com.example.notely.domain.InlineSpan(
                                    found.first.first,
                                    found.first.last + 1,
                                    InlineType.LINK,
                                    found.second
                                ),
                                shifted.blocks
                            )
                        }
                    }
                    bodyValue = newValue
                    viewModel.setBodyWithFormatting(new, RichSpansJson.encode(shifted, new.length))
                    val sel = newValue.selection
                    viewModel.setSelection(if (sel.collapsed) null else minOf(sel.start, sel.end)..(maxOf(sel.start, sel.end) - 1))
                },
                placeholder = {
                    Text(
                        "Start writing…",
                        fontFamily = skin.bodyFont,
                        fontSize = bodySize,
                        color = skin.hintInk
                    )
                },
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = skin.bodyFont,
                    fontSize = bodySize,
                    lineHeight = bodyLineHeight,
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
                    .focusRequester(bodyFocus)
                    .heightIn(min = 160.dp)
                    .onPreviewKeyEvent { event -> handleShortcut(event) }
            )

            // Checklist
            Text(
                text = "Checklist",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = skin.bodyInk,
                modifier = Modifier
                    .bringIntoViewRequester(checklistView)
                    .padding(top = 16.dp, bottom = 4.dp)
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
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(checklistFocus)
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
                        label = { Text(label, color = tokens.chipText) },
                        colors = androidx.compose.material3.InputChipDefaults.inputChipColors(
                            containerColor = tokens.chipFill,
                            labelColor = tokens.chipText
                        ),
                        trailingIcon = {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = "Remove label",
                                tint = tokens.chipText
                            )
                        }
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

        }
    }

    if (styleSheet) {
        ModalBottomSheet(
            onDismissRequest = { styleSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            com.example.notely.ui.screens.CardStylePickerSheet(
                note = com.example.notely.ui.styles.NoteCardData(
                    id = state.id,
                    title = state.title,
                    body = state.body.ifBlank { state.checklist.joinToString(" ") { it.text } },
                    category = state.labels.firstOrNull(),
                    tags = state.labels,
                    updatedAt = System.currentTimeMillis(),
                    pinned = state.pinned,
                    locked = false,
                    checklistDone = state.checklist.count { it.checked },
                    checklistTotal = state.checklist.size,
                    hasAttachment = false,
                    wordCount = state.wordCount,
                    dayOfMonth = 1,
                    position = 0,
                    styleId = tokens.id
                ),
                chosen = state.cardStyle,
                onPick = { picked ->
                    styleSheet = false
                    viewModel.setCardStyle(picked)
                }
            )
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
                onWrite = { instruction -> viewModel.writeFromInstruction(instruction) },
                onSaveKey = { key -> viewModel.saveGeminiKey(key) },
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
internal fun AiSheetContent(
    state: AiUi,
    clipboard: (String) -> Unit,
    onChoose: (AiAction, String?) -> Unit,
    onWrite: (String) -> Unit,
    onSaveKey: (String) -> Unit,
    onAcceptConsent: () -> Unit,
    onDeclineConsent: () -> Unit,
    onReplace: (String) -> Unit,
    onInsert: (String) -> Unit,
    onRetry: () -> Unit,
    onClose: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var translating by remember { mutableStateOf(false) }
    var instruction by remember { mutableStateOf("") }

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
                    AiAction.entries.filter { it.needsNoteText }.forEach { action ->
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
                HorizontalDivider()
                // The other direction: a note written from an instruction, which is what an empty
                // note is for. It does not need any text in the note to work.
                Text("Write a note", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Say what the note should contain. It comes back here first, and nothing is written into the note until you accept it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                androidx.compose.material3.OutlinedTextField(
                    value = instruction,
                    onValueChange = { instruction = it },
                    label = { Text("What should it say?") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { onWrite(instruction) },
                    enabled = instruction.isNotBlank()
                ) { Text("Write") }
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
                    "AI actions send the text you are working on to Google's Gemini API, and that needs your own API key. Paste it here and the action you picked carries on; Settings keeps its own field for changing it later.",
                    style = MaterialTheme.typography.bodyMedium
                )
                var key by remember { mutableStateOf("") }
                androidx.compose.material3.OutlinedTextField(
                    value = key,
                    onValueChange = { key = it },
                    label = { Text("Gemini API key") },
                    singleLine = true,
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "On the free tier Google may use the text you send to improve their products. A paid key stops that.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "The key is stored encrypted on this phone and is never shown again after it is saved.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                // FlowRow, not Row: three controls on one line squeezed "Not now" into a column of
                // single letters on a narrow phone.
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onSaveKey(key) },
                        enabled = key.isNotBlank()
                    ) { Text("Save key and continue") }
                    TextButton(onClick = onOpenSettings) { Text("Open Settings") }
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
                Text(state.action.shortLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                // Side by side: what he has on the left, what the model wrote on the right, so a
                // change of tone is something he can see rather than something he has to remember.
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Original",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = state.original.ifBlank { "This note is empty." },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .heightIn(max = 220.dp)
                                .verticalScroll(rememberScrollState())
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Result",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = state.result,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier
                                .heightIn(max = 220.dp)
                                .verticalScroll(rememberScrollState())
                        )
                    }
                }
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

/**
 * Find and replace, opened from the bar's Find button. It matches as you type, counts what it found,
 * walks through the matches with Next and Previous, and can insist on case or on whole words. The
 * matches themselves are marked on the page in the style's accent.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun FindReplaceDialog(
    body: String,
    query: String,
    onQueryChange: (String) -> Unit,
    caseSensitive: Boolean,
    onCaseChange: (Boolean) -> Unit,
    wholeWord: Boolean,
    onWholeWordChange: (Boolean) -> Unit,
    matchCount: Int,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onReplaceFirst: (String) -> Int,
    onReplaceAll: (String) -> Int,
    onDismiss: () -> Unit
) {
    var replacement by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        androidx.compose.material3.Surface(shape = MaterialTheme.shapes.large) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Find and replace", style = MaterialTheme.typography.titleMedium)
                androidx.compose.material3.OutlinedTextField(
                    value = query,
                    onValueChange = { onQueryChange(it); message = null },
                    label = { Text("Find") },
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.FilterChip(
                        selected = caseSensitive,
                        onClick = { onCaseChange(!caseSensitive) },
                        label = { Text("Match case") }
                    )
                    androidx.compose.material3.FilterChip(
                        selected = wholeWord,
                        onClick = { onWholeWordChange(!wholeWord) },
                        label = { Text("Whole words") }
                    )
                }
                androidx.compose.material3.OutlinedTextField(
                    value = replacement,
                    onValueChange = { replacement = it; message = null },
                    label = { Text("Replace with") },
                    singleLine = true
                )
                Text(
                    text = when {
                        query.isEmpty() -> "Type what to look for."
                        matchCount == 0 -> "No matches."
                        matchCount == 1 -> "1 match"
                        else -> "$matchCount matches"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.OutlinedButton(
                        onClick = onPrevious,
                        enabled = matchCount > 0
                    ) { Text("Previous") }
                    androidx.compose.material3.OutlinedButton(
                        onClick = onNext,
                        enabled = matchCount > 0
                    ) { Text("Next") }
                    androidx.compose.material3.Button(
                        onClick = {
                            val replaced = onReplaceFirst(replacement)
                            message = if (replaced == 0) "No matches." else "Replaced 1."
                        },
                        enabled = matchCount > 0
                    ) { Text("Replace") }
                    androidx.compose.material3.Button(
                        onClick = {
                            val replaced = onReplaceAll(replacement)
                            message = if (replaced == 0) "No matches." else "Replaced $replaced."
                        },
                        enabled = matchCount > 0
                    ) { Text("Replace all") }
                }
                TextButton(onClick = onDismiss) { Text("Done") }
            }
        }
    }
}

/** What the link dialog was opened with: the words to link, and the address if there was one. */
private data class LinkRequest(val text: String, val url: String)

/**
 * The link sheet. The words are prefilled from the selection, the address is checked before it is
 * stored, and the note says plainly when an address cannot be a link instead of storing it anyway.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun LinkDialog(
    initialText: String,
    initialUrl: String,
    onApply: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember { mutableStateOf(initialText) }
    var url by remember { mutableStateOf(initialUrl) }
    val preview = remember(url) { Links.normalise(url) }

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        androidx.compose.material3.Surface(shape = MaterialTheme.shapes.large) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Link", style = MaterialTheme.typography.titleMedium)
                androidx.compose.material3.OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Text") },
                    singleLine = true
                )
                androidx.compose.material3.OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Address") },
                    singleLine = true
                )
                Text(
                    text = when {
                        url.isBlank() -> "http, https, mailto or tel. A web address without one gets https://."
                        preview == null -> "That is not an address this note can open."
                        else -> "Links to $preview"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.Button(
                        onClick = { onApply(text, url) },
                        enabled = preview != null
                    ) { Text("Link") }
                    androidx.compose.material3.OutlinedButton(onClick = onDismiss) { Text("Cancel") }
                }
            }
        }
    }
}

/** What tapping a link in the editor offers: open it, change its words or address, or remove it. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun LinkActionsDialog(
    url: String,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        androidx.compose.material3.Surface(shape = MaterialTheme.shapes.large) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Link", style = MaterialTheme.typography.titleMedium)
                Text(url, style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.Button(onClick = onOpen, enabled = Links.isOpenable(url)) {
                        Text("Open")
                    }
                    androidx.compose.material3.OutlinedButton(onClick = onEdit) { Text("Edit") }
                    androidx.compose.material3.OutlinedButton(onClick = onRemove) { Text("Remove") }
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                }
            }
        }
    }
}

/** The link whose range holds [offset], for the toolbar and for a tap. */
private fun linkAt(rich: RichText, offset: Int): com.example.notely.domain.InlineSpan? =
    rich.inline.firstOrNull {
        it.type == InlineType.LINK && offset >= it.start && offset < it.end
    }

/** The current date and time in the device's locale, as the spec's insert asks for. */
private fun dateTimeNow(): String = java.text.DateFormat.getDateTimeInstance(
    java.text.DateFormat.MEDIUM,
    java.text.DateFormat.SHORT,
    java.util.Locale.getDefault()
).format(java.util.Date())

/** Hands a link to whatever the device opens it with. A refused or missing app changes nothing. */
private fun openLink(context: android.content.Context, url: String?) {
    if (!Links.isOpenable(url)) return
    runCatching {
        context.startActivity(
            android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

/** The formatting sheet, shown while the bar's Aa button is open. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun FormattingSheet(
    tokens: com.example.notely.ui.styles.StyleTokens,
    state: FormatState,
    onCommand: (FormatCommand) -> Unit,
    onDismiss: () -> Unit
) {
    // The sheet takes the style's own surface and ink. Left on the app theme it was white on
    // white inside a brown note, which is exactly as unreadable as it sounds.
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = tokens.base,
        contentColor = tokens.text
    ) {
        FormattingPanel(tokens = tokens, state = state, onCommand = onCommand)
    }
}

/**
 * The change between two bodies: where it starts, how much was removed and how much was inserted.
 * One place, so every edit shifts the spans the same way.
 */
private fun editBetween(old: String, new: String): Triple<Int, Int, Int> {
    var prefix = 0
    val max = minOf(old.length, new.length)
    while (prefix < max && old[prefix] == new[prefix]) prefix++
    var suffix = 0
    while (suffix < max - prefix &&
        old[old.length - 1 - suffix] == new[new.length - 1 - suffix]
    ) suffix++
    val removed = old.length - prefix - suffix
    val inserted = new.length - prefix - suffix
    return Triple(prefix, removed, inserted)
}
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
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.notely.ai.AiAction
import com.example.notely.ai.PromptTemplates
import com.example.notely.domain.BlockType
import com.example.notely.domain.FormattingActions
import com.example.notely.domain.InlineType
import com.example.notely.domain.Note
import com.example.notely.domain.RichSpansJson
import com.example.notely.domain.RichText
import com.example.notely.ui.editor.FormatCommand
import com.example.notely.ui.editor.FormatState
import com.example.notely.ui.editor.FormattingBar
import com.example.notely.ui.editor.FormattingPanel
import com.example.notely.ui.editor.RichTextStyle
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.example.notely.ui.editor.editorFrame
import com.example.notely.ui.editor.readableInk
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
    val tokens = com.example.notely.ui.styles.StyleCatalog.require(state.cardStyle)
    val skin = com.example.notely.ui.editor.editorSkinFor(tokens)
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    // The note style sets its own body size; the editor setting scales it from there.
    val bodySize = skin.bodySize * settings.editorTextSize.multiplier
    val bodyLineHeight = skin.bodyLineHeight * settings.editorTextSize.multiplier
    var bodyValue by remember(state.id) { mutableStateOf(TextFieldValue(state.body)) }
    val rich = remember(state.richSpans, state.body.length) {
        RichSpansJson.decode(state.richSpans, state.body.length)
    }
    val richTransformation = remember(rich, tokens.id, bodySize, bodyLineHeight) {
        VisualTransformation { text ->
            TransformedText(
                RichTextStyle.annotated(text.text, rich, tokens, bodySize, bodyLineHeight),
                OffsetMapping.Identity
            )
        }
    }
    var panelOpen by remember { mutableStateOf(false) }
    var findOpen by remember { mutableStateOf(false) }
    var typingFormats by remember { mutableStateOf(setOf<InlineType>()) }
    val selection = bodyValue.selection
    val selStart = minOf(selection.start, selection.end).coerceIn(0, state.body.length)
    val selEnd = maxOf(selection.start, selection.end).coerceIn(0, state.body.length)
    val formatState = FormatState(
        bold = FormattingActions.isApplied(rich, selStart, selEnd, InlineType.BOLD),
        italic = FormattingActions.isApplied(rich, selStart, selEnd, InlineType.ITALIC),
        underline = FormattingActions.isApplied(rich, selStart, selEnd, InlineType.UNDERLINE),
        strike = FormattingActions.isApplied(rich, selStart, selEnd, InlineType.STRIKE),
        mixed = FormattingActions.isMixed(rich, selStart, selEnd, InlineType.BOLD),
        canUndo = state.canUndo,
        canRedo = state.canRedo,
        block = rich.blocks.firstOrNull { it.start <= selStart && selStart < it.end }?.type ?: BlockType.PARAGRAPH
    )
    fun commit(next: RichText, nextBody: String = state.body) {
        viewModel.setRichSpansOnly(RichSpansJson.encode(next, nextBody.length))
    }
    fun runCommand(command: FormatCommand) {
        when (command) {
            is FormatCommand.Toggle -> {
                if (selEnd > selStart) {
                    commit(FormattingActions.toggleInline(rich, state.body.length, selStart, selEnd, command.type, command.value))
                } else {
                    typingFormats = if (command.type in typingFormats) typingFormats - command.type else typingFormats + command.type
                }
            }
            is FormatCommand.Apply -> {
                if (selEnd > selStart) {
                    commit(FormattingActions.applyInline(rich, state.body.length, selStart, selEnd, command.type, command.value))
                } else {
                    typingFormats = typingFormats + command.type
                }
            }
            is FormatCommand.Block -> commit(
                FormattingActions.setBlock(rich, state.body, selStart, selEnd, command.type)
            )
            FormatCommand.Indent -> {
                val level = rich.blocks.firstOrNull { it.start <= selStart && selStart < it.end }?.level ?: 0
                commit(FormattingActions.setBlock(rich, state.body, selStart, selEnd, BlockType.BULLET, level + 1))
            }
            FormatCommand.Outdent -> {
                val level = rich.blocks.firstOrNull { it.start <= selStart && selStart < it.end }?.level ?: 0
                commit(FormattingActions.setBlock(rich, state.body, selStart, selEnd, BlockType.BULLET, (level - 1).coerceAtLeast(0)))
            }
            FormatCommand.ClearFormatting -> commit(
                FormattingActions.clearInline(rich, state.body.length, selStart, selEnd)
            )
            FormatCommand.Undo -> viewModel.undo()
            FormatCommand.Redo -> viewModel.redo()
            FormatCommand.OpenPanel -> panelOpen = true
            FormatCommand.ClosePanel -> panelOpen = false
            FormatCommand.InsertDivider -> {
                val insert = if (state.body.isEmpty() || state.body.endsWith("\n")) "\n" else "\n\n"
                val nextBody = state.body.substring(0, selStart) + insert + state.body.substring(selStart)
                val shifted = rich.shifted(selStart, 0, insert.length)
                val blockStart = selStart + insert.length - 1
                val withRule = FormattingActions.setBlock(shifted, nextBody, blockStart, blockStart + 1, BlockType.DIVIDER)
                bodyValue = TextFieldValue(nextBody, androidx.compose.ui.text.TextRange(blockStart + 1))
                viewModel.setBodyWithFormatting(nextBody, RichSpansJson.encode(withRule, nextBody.length))
            }
            FormatCommand.Find -> findOpen = true
            FormatCommand.Link, FormatCommand.InsertDateTime -> Unit
        }
    }
    androidx.compose.runtime.LaunchedEffect(state.body) {
        if (state.body != bodyValue.text) {
            bodyValue = bodyValue.copy(text = state.body, selection = TextRange(state.body.length))
        }
    }
    var styleSheet by remember { mutableStateOf(false) }
    var newItem by remember { mutableStateOf("") }
    var newLabel by remember { mutableStateOf("") }
    // The editor wears the note's style: same paper, same ink, same typeface, same header.
    val metaFields = com.example.notely.domain.StyleMetaJson.decode(state.styleMeta)
    val meta = com.example.notely.ui.styles.StyleMeta(
        author = metaFields.author,
        rating = metaFields.rating,
        page = metaFields.page,
        percent = metaFields.percent,
        days = metaFields.days,
        period = metaFields.period
    )
    val editorUpdatedAt = if (state.updatedAt > 0L) state.updatedAt else System.currentTimeMillis()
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
                    IconButton(onClick = { styleSheet = true }) {
                        Icon(Icons.Filled.Create, contentDescription = "Note style")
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
        // One shell for every style: backdrop, the card's header and its furniture, then the fields.
        com.example.notely.ui.editor.EditorShell(
            tokens = tokens,
            data = com.example.notely.ui.styles.NoteCardData(
                id = state.id,
                title = state.title,
                body = state.body,
                category = state.labels.firstOrNull(),
                tags = state.labels,
                updatedAt = editorUpdatedAt,
                pinned = state.pinned,
                locked = false,
                checklistDone = state.checklist.count { it.checked },
                checklistTotal = state.checklist.size,
                hasAttachment = false,
                wordCount = state.wordCount,
                dayOfMonth = 1,
                position = 0,
                styleId = tokens.id,
                meta = meta
            ),
            modifier = Modifier.padding(padding)
        ) {
            Column(Modifier.fillMaxSize()) {
            // The formatting bar is pinned here, under the app bar and outside the scrolling
            // content, so it stays put while the note scrolls.
            if (settings.formattingBarMode == com.example.notely.domain.FormattingBarMode.ALWAYS ||
                selEnd > selStart
            ) {
                FormattingBar(tokens = tokens, state = formatState, onCommand = ::runCommand)
            }
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scroll)
            ) {
            if (findOpen) {
                FindReplaceDialog(
                    body = state.body,
                    onReplaceFirst = { query, replacement -> viewModel.replaceFirst(query, replacement) },
                    onReplaceAll = { query, replacement -> viewModel.replaceAll(query, replacement) },
                    onDismiss = { findOpen = false }
                )
            }
            if (panelOpen) {
                FormattingSheet(
                    tokens = tokens,
                    state = formatState,
                    onCommand = { command ->
                        panelOpen = false
                        runCommand(command)
                    },
                    onDismiss = { panelOpen = false }
                )
            }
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
                visualTransformation = richTransformation,
                onValueChange = { newValue ->
                    val old = bodyValue.text
                    val new = newValue.text
                    // Markdown shortcuts: heading, list, quote and code markers, a divider, and the
                    // paired inline markers. Applied as one edit, so a single Undo puts the typed
                    // characters back exactly as they were.
                    val shortcut = if (settings.markdownShortcuts) {
                        com.example.notely.domain.MarkdownShortcuts.onTyped(old, new, newValue.selection.end)
                    } else {
                        null
                    }
                    if (shortcut != null) {
                        val sEdit = editBetween(old, shortcut.text)
                        var sRich = rich.shifted(sEdit.first, sEdit.second, sEdit.third)
                        shortcut.blockRange?.let { range ->
                            shortcut.block?.let { type ->
                                sRich = RichText(
                                    sRich.inline,
                                    sRich.blocks + com.example.notely.domain.BlockSpan(range.first, range.last + 1, type)
                                )
                            }
                        }
                        shortcut.inlineRange?.let { range ->
                            shortcut.inline?.let { type ->
                                sRich = RichText(
                                    sRich.inline + com.example.notely.domain.InlineSpan(range.first, range.last + 1, type),
                                    sRich.blocks
                                )
                            }
                        }
                        bodyValue = androidx.compose.ui.text.input.TextFieldValue(
                            shortcut.text,
                            androidx.compose.ui.text.TextRange(shortcut.cursor)
                        )
                        viewModel.setBodyWithFormatting(
                            shortcut.text,
                            RichSpansJson.encode(sRich, shortcut.text.length)
                        )
                        return@TextField
                    }
                    val edit = editBetween(old, new)
                    var shifted = rich.shifted(edit.first, edit.second, edit.third)
                    val isPaste = edit.third > 1
                    if (typingFormats.isNotEmpty() && edit.third > 0 && !(isPaste && settings.pastePlainText)) {
                        typingFormats.forEach { type ->
                            shifted = RichText(
                                shifted.inline + com.example.notely.domain.InlineSpan(
                                    edit.first,
                                    edit.first + edit.third,
                                    type
                                ),
                                shifted.blocks
                            )
                        }
                    }
                    if (settings.autoLinkUrls && edit.third == 1) {
                        com.example.notely.domain.AutoLink.linkEndingAt(new, newValue.selection.end)?.let { found ->
                            shifted = RichText(
                                shifted.inline + com.example.notely.domain.InlineSpan(
                                    found.first.first,
                                    found.first.last + 1,
                                    InlineType.LINK,
                                    found.second
                                ),
                                shifted.blocks
                            )
                        }
                    }
                    bodyValue = newValue
                    viewModel.setBodyWithFormatting(new, RichSpansJson.encode(shifted, new.length))
                    val sel = newValue.selection
                    viewModel.setSelection(if (sel.collapsed) null else minOf(sel.start, sel.end)..(maxOf(sel.start, sel.end) - 1))
                },
                placeholder = {
                    Text(
                        "Start writing…",
                        fontFamily = skin.bodyFont,
                        fontSize = bodySize,
                        color = skin.hintInk
                    )
                },
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = skin.bodyFont,
                    fontSize = bodySize,
                    lineHeight = bodyLineHeight,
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
                        label = { Text(label, color = tokens.chipText) },
                        colors = androidx.compose.material3.InputChipDefaults.inputChipColors(
                            containerColor = tokens.chipFill,
                            labelColor = tokens.chipText
                        ),
                        trailingIcon = {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = "Remove label",
                                tint = tokens.chipText
                            )
                        }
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

        }
    }

    if (styleSheet) {
        ModalBottomSheet(
            onDismissRequest = { styleSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            com.example.notely.ui.screens.CardStylePickerSheet(
                note = com.example.notely.ui.styles.NoteCardData(
                    id = state.id,
                    title = state.title,
                    body = state.body.ifBlank { state.checklist.joinToString(" ") { it.text } },
                    category = state.labels.firstOrNull(),
                    tags = state.labels,
                    updatedAt = System.currentTimeMillis(),
                    pinned = state.pinned,
                    locked = false,
                    checklistDone = state.checklist.count { it.checked },
                    checklistTotal = state.checklist.size,
                    hasAttachment = false,
                    wordCount = state.wordCount,
                    dayOfMonth = 1,
                    position = 0,
                    styleId = tokens.id
                ),
                chosen = state.cardStyle,
                onPick = { picked ->
                    styleSheet = false
                    viewModel.setCardStyle(picked)
                }
            )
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

/** Find and replace, opened from the bar's Find button. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun FindReplaceDialog(
    body: String,
    onReplaceFirst: (String, String) -> Int,
    onReplaceAll: (String, String) -> Int,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var replacement by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    val count = remember(query, body) { com.example.notely.domain.FindReplace.count(body, query) }

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        androidx.compose.material3.Surface(shape = MaterialTheme.shapes.large) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Find and replace", style = MaterialTheme.typography.titleMedium)
                androidx.compose.material3.OutlinedTextField(
                    value = query,
                    onValueChange = { query = it; message = null },
                    label = { Text("Find") },
                    singleLine = true
                )
                androidx.compose.material3.OutlinedTextField(
                    value = replacement,
                    onValueChange = { replacement = it },
                    label = { Text("Replace with") },
                    singleLine = true
                )
                Text(
                    text = when {
                        query.isEmpty() -> "Type what to look for."
                        count == 0 -> "No matches."
                        count == 1 -> "1 match"
                        else -> "$count matches"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.Button(
                        onClick = {
                            val replaced = onReplaceFirst(query, replacement)
                            message = if (replaced == 0) "No matches." else "Replaced 1."
                        },
                        enabled = count > 0
                    ) { Text("Replace") }
                    androidx.compose.material3.Button(
                        onClick = {
                            val replaced = onReplaceAll(query, replacement)
                            message = if (replaced == 0) "No matches." else "Replaced $replaced."
                        },
                        enabled = count > 0
                    ) { Text("Replace all") }
                    androidx.compose.material3.OutlinedButton(onClick = onDismiss) { Text("Done") }
                }
            }
        }
    }
}

/** The formatting sheet, shown while the bar's Aa button is open. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun FormattingSheet(
    tokens: com.example.notely.ui.styles.StyleTokens,
    state: FormatState,
    onCommand: (FormatCommand) -> Unit,
    onDismiss: () -> Unit
) {
    // The sheet takes the style's own surface and ink. Left on the app theme it was white on
    // white inside a brown note, which is exactly as unreadable as it sounds.
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = tokens.base,
        contentColor = tokens.text
    ) {
        FormattingPanel(tokens = tokens, state = state, onCommand = onCommand)
    }
}

/**
 * The change between two bodies: where it starts, how much was removed and how much was inserted.
 * One place, so every edit shifts the spans the same way.
 */
private fun editBetween(old: String, new: String): Triple<Int, Int, Int> {
    var prefix = 0
    val max = minOf(old.length, new.length)
    while (prefix < max && old[prefix] == new[prefix]) prefix++
    var suffix = 0
    while (suffix < max - prefix &&
        old[old.length - 1 - suffix] == new[new.length - 1 - suffix]
    ) suffix++
    val removed = old.length - prefix - suffix
    val inserted = new.length - prefix - suffix
    return Triple(prefix, removed, inserted)
}
