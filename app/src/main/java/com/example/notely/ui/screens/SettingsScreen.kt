package com.example.notely.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.foundation.clickable
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.notely.domain.NoteSort
import com.example.notely.domain.ListLayout
import com.example.notely.domain.NoteStyleId
import com.example.notely.domain.StyleMode
import com.example.notely.sync.SyncManager
import com.example.notely.domain.ThemeMode
import com.example.notely.util.CrashRecorder
import com.example.notely.vm.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onSignIn: () -> Unit = {},
    onSyncNow: () -> Unit = {},
    onSignOut: () -> Unit = {}
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val hasKey by viewModel.hasGeminiKey.collectAsStateWithLifecycle()
    val sync by viewModel.syncState.collectAsStateWithLifecycle()
    val repair by viewModel.repair.collectAsStateWithLifecycle()
    val signInError by viewModel.signInError.collectAsStateWithLifecycle()
    var keyText by remember { mutableStateOf("") }

    var showCardStyles by remember { mutableStateOf(false) }
    if (showCardStyles) {
        Dialog(
            onDismissRequest = { showCardStyles = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(Modifier.fillMaxSize()) {
                CardStyleScreen(onClose = { showCardStyles = false })
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Appearance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text("Mode", style = MaterialTheme.typography.bodyMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.themeMode == mode,
                        onClick = { viewModel.setThemeMode(mode) },
                        label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
            }
            Text("Text size in the editor: ${(settings.textScale * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
            Slider(
                value = settings.textScale,
                onValueChange = { viewModel.setTextScale(it) },
                valueRange = 0.85f..1.4f
            )
            Text("Layout", style = MaterialTheme.typography.bodyMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ListLayout.entries.forEach { layout ->
                    FilterChip(
                        selected = settings.layout == layout,
                        onClick = { viewModel.setLayout(layout) },
                        label = { Text(layout.label) }
                    )
                }
            }
            Text("Sort by", style = MaterialTheme.typography.bodyMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NoteSort.entries.forEach { sort ->
                    FilterChip(
                        selected = settings.sort == sort,
                        onClick = { viewModel.setSort(sort) },
                        label = { Text(sort.label) }
                    )
                }
            }

            HorizontalDivider()

            Text("Note styles", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                text = "Automatic reads the note's first label as its category and picks one of the " +
                    "thirteen styles for it. One style for every note uses the style chosen below. A " +
                    "note can always be set by hand from its own menu.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            StyleMode.entries.forEach { mode ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.setStyleMode(mode) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = settings.styleMode == mode,
                        onClick = { viewModel.setStyleMode(mode) }
                    )
                    Text(mode.label, style = MaterialTheme.typography.bodyLarge)
                }
            }
            if (settings.styleMode == StyleMode.SINGLE) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NoteStyleId.entries.forEach { style ->
                        FilterChip(
                            selected = settings.singleStyle == style,
                            onClick = { viewModel.setSingleStyle(style) },
                            label = { Text(style.label) }
                        )
                    }
                }
            }
            OutlinedButton(onClick = { showCardStyles = true }) {
                Text("See all thirteen styles")
            }
            if (com.example.notely.BuildConfig.DEBUG) {
                // Debug builds only: the style gallery the spec asks for, card and editor top for
                // all thirteen with synthetic notes. It never ships in a release build.
                OutlinedButton(onClick = { showCardStyles = true }) {
                    Text("Style gallery (debug)")
                }
            }
            Text("Gemini AI", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                text = if (hasKey) "A key is saved on this phone." else "No key saved yet. The AI actions will tell you they need one until you add it here.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = keyText,
                onValueChange = { keyText = it },
                label = { Text("Gemini API key") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    viewModel.saveGeminiKey(keyText)
                    keyText = ""
                }) { Text("Save key") }
                if (hasKey) {
                    OutlinedButton(onClick = { viewModel.clearGeminiKey() }) { Text("Remove key") }
                }
            }
            // The model is fixed in the app rather than a field here: it is gemini-helium, checked
            // against Google's model list on 23 Dec 2026, and nothing in the app needs to change it.
            Text(
                text = "The key stays on this phone, encrypted. The note you run an action on is sent to Google's Gemini API; nothing else is.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "The key is stored encrypted with the Android Keystore. It is never written to the code, to a log, or to the repository.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider()
            Text("Editor", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text("Show formatting bar", style = MaterialTheme.typography.bodyMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                com.example.notely.domain.FormattingBarMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.formattingBarMode == mode,
                        onClick = { viewModel.setFormattingBarMode(mode) },
                        label = { Text(mode.label) }
                    )
                }
            }
            Text("Default text size", style = MaterialTheme.typography.bodyMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                com.example.notely.domain.EditorTextSize.entries.forEach { size ->
                    FilterChip(
                        selected = settings.editorTextSize == size,
                        onClick = { viewModel.setEditorTextSize(size) },
                        label = { Text(size.label) }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Markdown shortcuts", style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = settings.markdownShortcuts,
                    onCheckedChange = { viewModel.setMarkdownShortcuts(it) }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Auto-link URLs", style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = settings.autoLinkUrls,
                    onCheckedChange = { viewModel.setAutoLinkUrls(it) }
                )
            }
            Text("Paste", style = MaterialTheme.typography.bodyMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChip(
                    selected = !settings.pastePlainText,
                    onClick = { viewModel.setPastePlainText(false) },
                    label = { Text("Keep formatting") }
                )
                FilterChip(
                    selected = settings.pastePlainText,
                    onClick = { viewModel.setPastePlainText(true) },
                    label = { Text("Plain text") }
                )
            }

            Text("Google Drive sync", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            when {
                !sync.configured -> Text(
                    text = SyncManager.NOT_CONFIGURED_MESSAGE,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                else -> {
                    // One place decides what this section shows, so a state can never be reachable
                    // without the control that leaves it.
                    val section = syncSectionState(
                        configured = sync.configured,
                        signedIn = sync.signedIn,
                        needsSignIn = sync.needsSignIn,
                        email = sync.email,
                        lastSyncAt = sync.lastSyncAt,
                        running = sync.running,
                        notConfiguredMessage = SyncManager.NOT_CONFIGURED_MESSAGE,
                        needsSignInMessage = "Google needs you to sign in again before it will sync. " +
                            "Nothing is lost; your notes stay on this phone until it does."
                    )
                    section.accountLabel?.let {
                        Text(it, style = MaterialTheme.typography.bodyMedium)
                    }
                    Text(
                        text = section.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        when (section.primary) {
                            SyncSectionState.Primary.SIGN_IN -> Button(onClick = onSignIn) {
                                Text("Sign in with Google")
                            }

                            SyncSectionState.Primary.SYNC_NOW -> Button(
                                onClick = onSyncNow,
                                enabled = !sync.running
                            ) {
                                Text(if (sync.running) "Syncing…" else "Sync now")
                            }

                            SyncSectionState.Primary.NONE -> Unit
                        }
                        if (section.showSignOut) {
                            OutlinedButton(onClick = onSignOut) { Text("Sign out") }
                        }
                        if (section.primary != SyncSectionState.Primary.NONE) {
                            OutlinedButton(onClick = { viewModel.checkForRepair() }) { Text("Repair") }
                        }
                    }
                }
            }
            sync.message?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            signInError?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            Text(
                text = "Only the app's own folder is used: the drive.appdata scope cannot see anything else in Drive.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            // Everything about the last run in plain words, so a failure can be read back exactly.
            Text(
                "Sync details",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = buildString {
                    append("Account: ").append(sync.email ?: "not signed in").append('\n')
                    append("Scope requested: drive.appdata\n")
                    append("Last run: ").append(sync.lastPushed).append(" sent, ")
                        .append(sync.lastPulled).append(" received\n")
                    append("Last synced: ")
                        .append(if (sync.lastSyncAt > 0L) formatSyncTime(sync.lastSyncAt) else "never")
                        .append('\n')
                    append("App folder: ").append(sync.lastListed).append(" file")
                    if (sync.lastListed != 1) append('s')
                    append(" listed\n")
                    if (sync.lastSkipped > 0) {
                        append("Skipped: ").append(sync.lastSkipped).append(" unreadable file")
                        if (sync.lastSkipped != 1) append('s')
                        append('\n')
                    }
                    append("Result: ").append(sync.lastFailure ?: "no failure recorded")
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Repair: what the app folder holds that cannot be read, and removing just those files.
            if (repair.open) {
                Dialog(onDismissRequest = { viewModel.dismissRepair() }) {
                    Surface(shape = MaterialTheme.shapes.large) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Repair the app folder", style = MaterialTheme.typography.titleMedium)
                            when {
                                repair.checking -> Text("Checking the app folder…")
                                repair.message != null -> Text(repair.message!!)
                                repair.ids.isEmpty() -> Text("Nothing to repair: every file in the app folder is readable and there are no older copies.")
                                else -> {
                                    Text(
                                        text = "Found " + repair.ids.size + " file" +
                                            (if (repair.ids.size == 1) "" else "s") +
                                            " in the app folder that cannot be read as a note, or that is an older copy of a note. " +
                                            "Removing them tidies the folder. Your notes on this phone are not touched, " +
                                            "and a file that could not be read holds nothing that can be recovered."
                                    )
                                    Text(
                                        text = repair.ids.joinToString("\n") { it.label },
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (!repair.checking && repair.message == null && repair.ids.isNotEmpty()) {
                                    Button(onClick = { viewModel.confirmRepair() }) {
                                        Text("Remove " + repair.ids.size + " file" + (if (repair.ids.size == 1) "" else "s"))
                                    }
                                }
                                OutlinedButton(onClick = { viewModel.dismissRepair() }) { Text("Close") }
                            }
                        }
                    }
                }
            }
            // The last crash, kept on disk by CrashRecorder, so a crash on his phone can be read
            // and copied out instead of vanishing with the process.
            val context = LocalContext.current
            var crashLog by remember { mutableStateOf<String?>(null) }
            var showCrash by remember { mutableStateOf(false) }
            var copied by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { crashLog = CrashRecorder.last(context) }
            HorizontalDivider()
            Text(
                "Crash log",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = crashLog?.let { CrashRecorder.summary(context) ?: "A crash was recorded." }
                    ?: "No crash recorded since this build was installed.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (crashLog != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showCrash = true; copied = false }) { Text("Show last crash") }
                    OutlinedButton(onClick = { CrashRecorder.clear(context); crashLog = null }) { Text("Clear") }
                }
            }
            if (showCrash) {
                Dialog(onDismissRequest = { showCrash = false }) {
                    Surface(shape = MaterialTheme.shapes.large) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Last crash", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = crashLog.orEmpty(),
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = {
                                    val clipboard = context.getSystemService(android.content.ClipboardManager::class.java)
                                    clipboard?.setPrimaryClip(
                                        android.content.ClipData.newPlainText("Notely crash log", crashLog.orEmpty())
                                    )
                                    copied = true
                                }) { Text(if (copied) "Copied" else "Copy") }
                                OutlinedButton(onClick = { showCrash = false }) { Text("Close") }
                            }
                        }
                    }
                }
            }

            HorizontalDivider()
            Text(
                "Notely " + com.example.notely.BuildConfig.VERSION_NAME + ". Offline notes. No analytics, no tracking.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

internal fun formatSyncTime(millis: Long): String =
    java.text.SimpleDateFormat("d MMM, HH:mm", java.util.Locale.getDefault()).format(java.util.Date(millis))
package com.example.notely.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.foundation.clickable
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.notely.domain.NoteSort
import com.example.notely.domain.ListLayout
import com.example.notely.domain.NoteStyleId
import com.example.notely.domain.StyleMode
import com.example.notely.sync.SyncManager
import com.example.notely.domain.ThemeMode
import com.example.notely.util.CrashRecorder
import com.example.notely.vm.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onSignIn: () -> Unit = {},
    onSyncNow: () -> Unit = {},
    onSignOut: () -> Unit = {}
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val hasKey by viewModel.hasGeminiKey.collectAsStateWithLifecycle()
    val sync by viewModel.syncState.collectAsStateWithLifecycle()
    val repair by viewModel.repair.collectAsStateWithLifecycle()
    val signInError by viewModel.signInError.collectAsStateWithLifecycle()
    var keyText by remember { mutableStateOf("") }
    var modelText by remember(settings.geminiModel) { mutableStateOf(settings.geminiModel) }

    var showCardStyles by remember { mutableStateOf(false) }
    if (showCardStyles) {
        Dialog(
            onDismissRequest = { showCardStyles = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(Modifier.fillMaxSize()) {
                CardStyleScreen(onClose = { showCardStyles = false })
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Appearance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text("Mode", style = MaterialTheme.typography.bodyMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.themeMode == mode,
                        onClick = { viewModel.setThemeMode(mode) },
                        label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
            }
            Text("Text size in the editor: ${(settings.textScale * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
            Slider(
                value = settings.textScale,
                onValueChange = { viewModel.setTextScale(it) },
                valueRange = 0.85f..1.4f
            )
            Text("Layout", style = MaterialTheme.typography.bodyMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ListLayout.entries.forEach { layout ->
                    FilterChip(
                        selected = settings.layout == layout,
                        onClick = { viewModel.setLayout(layout) },
                        label = { Text(layout.label) }
                    )
                }
            }
            Text("Sort by", style = MaterialTheme.typography.bodyMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NoteSort.entries.forEach { sort ->
                    FilterChip(
                        selected = settings.sort == sort,
                        onClick = { viewModel.setSort(sort) },
                        label = { Text(sort.label) }
                    )
                }
            }

            HorizontalDivider()

            Text("Note styles", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                text = "Automatic reads the note's first label as its category and picks one of the " +
                    "thirteen styles for it. One style for every note uses the style chosen below. A " +
                    "note can always be set by hand from its own menu.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            StyleMode.entries.forEach { mode ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.setStyleMode(mode) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = settings.styleMode == mode,
                        onClick = { viewModel.setStyleMode(mode) }
                    )
                    Text(mode.label, style = MaterialTheme.typography.bodyLarge)
                }
            }
            if (settings.styleMode == StyleMode.SINGLE) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NoteStyleId.entries.forEach { style ->
                        FilterChip(
                            selected = settings.singleStyle == style,
                            onClick = { viewModel.setSingleStyle(style) },
                            label = { Text(style.label) }
                        )
                    }
                }
            }
            OutlinedButton(onClick = { showCardStyles = true }) {
                Text("See all thirteen styles")
            }
            if (com.example.notely.BuildConfig.DEBUG) {
                // Debug builds only: the style gallery the spec asks for, card and editor top for
                // all thirteen with synthetic notes. It never ships in a release build.
                OutlinedButton(onClick = { showCardStyles = true }) {
                    Text("Style gallery (debug)")
                }
            }
            Text("Gemini AI", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                text = if (hasKey) "A key is saved on this phone." else "No key saved yet. The AI actions will tell you they need one until you add it here.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = keyText,
                onValueChange = { keyText = it },
                label = { Text("Gemini API key") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    viewModel.saveGeminiKey(keyText)
                    keyText = ""
                }) { Text("Save key") }
                if (hasKey) {
                    OutlinedButton(onClick = { viewModel.clearGeminiKey() }) { Text("Remove key") }
                }
            }
            OutlinedTextField(
                value = modelText,
                onValueChange = { modelText = it },
                label = { Text("Gemini model") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { viewModel.setModel(modelText) }) { Text("Save model") }
                OutlinedButton(onClick = { modelText = "gemini-4-neon" }) { Text("Use default") }
            }
            Text(
                text = "Default is gemini-4-neon, checked against Google's model list on 18 Dec 2026. If Google renames it, put the new id here; nothing else has to change.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "The key is stored encrypted with the Android Keystore. It is never written to the code, to a log, or to the repository.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider()
            Text("Editor", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text("Show formatting bar", style = MaterialTheme.typography.bodyMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                com.example.notely.domain.FormattingBarMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.formattingBarMode == mode,
                        onClick = { viewModel.setFormattingBarMode(mode) },
                        label = { Text(mode.label) }
                    )
                }
            }
            Text("Default text size", style = MaterialTheme.typography.bodyMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                com.example.notely.domain.EditorTextSize.entries.forEach { size ->
                    FilterChip(
                        selected = settings.editorTextSize == size,
                        onClick = { viewModel.setEditorTextSize(size) },
                        label = { Text(size.label) }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Markdown shortcuts", style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = settings.markdownShortcuts,
                    onCheckedChange = { viewModel.setMarkdownShortcuts(it) }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Auto-link URLs", style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = settings.autoLinkUrls,
                    onCheckedChange = { viewModel.setAutoLinkUrls(it) }
                )
            }
            Text("Paste", style = MaterialTheme.typography.bodyMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChip(
                    selected = !settings.pastePlainText,
                    onClick = { viewModel.setPastePlainText(false) },
                    label = { Text("Keep formatting") }
                )
                FilterChip(
                    selected = settings.pastePlainText,
                    onClick = { viewModel.setPastePlainText(true) },
                    label = { Text("Plain text") }
                )
            }

            Text("Google Drive sync", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            when {
                !sync.configured -> Text(
                    text = SyncManager.NOT_CONFIGURED_MESSAGE,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                else -> {
                    // One place decides what this section shows, so a state can never be reachable
                    // without the control that leaves it.
                    val section = syncSectionState(
                        configured = sync.configured,
                        signedIn = sync.signedIn,
                        needsSignIn = sync.needsSignIn,
                        email = sync.email,
                        lastSyncAt = sync.lastSyncAt,
                        running = sync.running,
                        notConfiguredMessage = SyncManager.NOT_CONFIGURED_MESSAGE,
                        needsSignInMessage = "Google needs you to sign in again before it will sync. " +
                            "Nothing is lost; your notes stay on this phone until it does."
                    )
                    section.accountLabel?.let {
                        Text(it, style = MaterialTheme.typography.bodyMedium)
                    }
                    Text(
                        text = section.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        when (section.primary) {
                            SyncSectionState.Primary.SIGN_IN -> Button(onClick = onSignIn) {
                                Text("Sign in with Google")
                            }

                            SyncSectionState.Primary.SYNC_NOW -> Button(
                                onClick = onSyncNow,
                                enabled = !sync.running
                            ) {
                                Text(if (sync.running) "Syncing…" else "Sync now")
                            }

                            SyncSectionState.Primary.NONE -> Unit
                        }
                        if (section.showSignOut) {
                            OutlinedButton(onClick = onSignOut) { Text("Sign out") }
                        }
                        if (section.primary != SyncSectionState.Primary.NONE) {
                            OutlinedButton(onClick = { viewModel.checkForRepair() }) { Text("Repair") }
                        }
                    }
                }
            }
            sync.message?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            signInError?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            Text(
                text = "Only the app's own folder is used: the drive.appdata scope cannot see anything else in Drive.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            // Everything about the last run in plain words, so a failure can be read back exactly.
            Text(
                "Sync details",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = buildString {
                    append("Account: ").append(sync.email ?: "not signed in").append('\n')
                    append("Scope requested: drive.appdata\n")
                    append("Last run: ").append(sync.lastPushed).append(" sent, ")
                        .append(sync.lastPulled).append(" received\n")
                    append("Last synced: ")
                        .append(if (sync.lastSyncAt > 0L) formatSyncTime(sync.lastSyncAt) else "never")
                        .append('\n')
                    append("App folder: ").append(sync.lastListed).append(" file")
                    if (sync.lastListed != 1) append('s')
                    append(" listed\n")
                    if (sync.lastSkipped > 0) {
                        append("Skipped: ").append(sync.lastSkipped).append(" unreadable file")
                        if (sync.lastSkipped != 1) append('s')
                        append('\n')
                    }
                    append("Result: ").append(sync.lastFailure ?: "no failure recorded")
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Repair: what the app folder holds that cannot be read, and removing just those files.
            if (repair.open) {
                Dialog(onDismissRequest = { viewModel.dismissRepair() }) {
                    Surface(shape = MaterialTheme.shapes.large) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Repair the app folder", style = MaterialTheme.typography.titleMedium)
                            when {
                                repair.checking -> Text("Checking the app folder…")
                                repair.message != null -> Text(repair.message!!)
                                repair.ids.isEmpty() -> Text("Nothing to repair: every file in the app folder is readable and there are no older copies.")
                                else -> {
                                    Text(
                                        text = "Found " + repair.ids.size + " file" +
                                            (if (repair.ids.size == 1) "" else "s") +
                                            " in the app folder that cannot be read as a note, or that is an older copy of a note. " +
                                            "Removing them tidies the folder. Your notes on this phone are not touched, " +
                                            "and a file that could not be read holds nothing that can be recovered."
                                    )
                                    Text(
                                        text = repair.ids.joinToString("\n") { it.label },
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (!repair.checking && repair.message == null && repair.ids.isNotEmpty()) {
                                    Button(onClick = { viewModel.confirmRepair() }) {
                                        Text("Remove " + repair.ids.size + " file" + (if (repair.ids.size == 1) "" else "s"))
                                    }
                                }
                                OutlinedButton(onClick = { viewModel.dismissRepair() }) { Text("Close") }
                            }
                        }
                    }
                }
            }
            // The last crash, kept on disk by CrashRecorder, so a crash on his phone can be read
            // and copied out instead of vanishing with the process.
            val context = LocalContext.current
            var crashLog by remember { mutableStateOf<String?>(null) }
            var showCrash by remember { mutableStateOf(false) }
            var copied by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { crashLog = CrashRecorder.last(context) }
            HorizontalDivider()
            Text(
                "Crash log",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = crashLog?.let { CrashRecorder.summary(context) ?: "A crash was recorded." }
                    ?: "No crash recorded since this build was installed.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (crashLog != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showCrash = true; copied = false }) { Text("Show last crash") }
                    OutlinedButton(onClick = { CrashRecorder.clear(context); crashLog = null }) { Text("Clear") }
                }
            }
            if (showCrash) {
                Dialog(onDismissRequest = { showCrash = false }) {
                    Surface(shape = MaterialTheme.shapes.large) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Last crash", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = crashLog.orEmpty(),
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = {
                                    val clipboard = context.getSystemService(android.content.ClipboardManager::class.java)
                                    clipboard?.setPrimaryClip(
                                        android.content.ClipData.newPlainText("Notely crash log", crashLog.orEmpty())
                                    )
                                    copied = true
                                }) { Text(if (copied) "Copied" else "Copy") }
                                OutlinedButton(onClick = { showCrash = false }) { Text("Close") }
                            }
                        }
                    }
                }
            }

            HorizontalDivider()
            Text(
                "Notely " + com.example.notely.BuildConfig.VERSION_NAME + ". Offline notes. No analytics, no tracking.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

internal fun formatSyncTime(millis: Long): String =
    java.text.SimpleDateFormat("d MMM, HH:mm", java.util.Locale.getDefault()).format(java.util.Date(millis))
