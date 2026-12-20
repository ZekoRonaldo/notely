package com.example.notely.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.notely.domain.CardStyleId
import com.example.notely.domain.CardStyleMode
import com.example.notely.domain.NoteSort
import com.example.notely.domain.NoteStyle
import com.example.notely.sync.SyncManager
import com.example.notely.domain.ThemeMode
import com.example.notely.domain.ThemePreset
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
            Text("Palette", style = MaterialTheme.typography.bodyMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemePreset.entries.forEach { preset ->
                    FilterChip(
                        selected = settings.preset == preset,
                        onClick = { viewModel.setPreset(preset) },
                        label = { Text(preset.label) }
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Dynamic colour", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Follow the wallpaper colours on Android 12 and newer",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = settings.dynamicColor, onCheckedChange = { viewModel.setDynamicColor(it) })
            }
            Text("Text size in the editor: ${(settings.textScale * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
            Slider(
                value = settings.textScale,
                onValueChange = { viewModel.setTextScale(it) },
                valueRange = 0.85f..1.4f
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Grid layout", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Two columns of cards, or a single list",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = settings.gridView, onCheckedChange = { viewModel.setGridView(it) })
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

            Text("New notes start in", style = MaterialTheme.typography.bodyMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NoteStyle.entries.forEach { style ->
                    FilterChip(
                        selected = settings.defaultStyle == style,
                        onClick = { viewModel.setDefaultStyle(style) },
                        label = { Text(style.label) }
                    )
                }
            }
            Text(
                text = settings.defaultStyle.blurb + ". Each note can still be changed on its own in the editor.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider()

            Text("Card style", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                text = "How each note picks its card. Automatic reads the first label as the category, " +
                    "gives a note with its own colour the Jewel tone that matches it, and falls back to " +
                    "a fixed style per note so nothing ever changes look on its own.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            CardStyleMode.entries.forEach { mode ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.setCardStyleMode(mode) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = settings.cardStyleMode == mode, onClick = { viewModel.setCardStyleMode(mode) })
                    Text(mode.label, style = MaterialTheme.typography.bodyLarge)
                }
            }
            if (settings.cardStyleMode == CardStyleMode.SINGLE) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CardStyleId.entries.forEach { style ->
                        FilterChip(
                            selected = settings.singleCardStyle == style,
                            onClick = { viewModel.setSingleCardStyle(style) },
                            label = { Text(style.label) }
                        )
                    }
                }
            }
            OutlinedButton(onClick = { showCardStyles = true }) {
                Text("See all twelve styles")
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

            Text("Google Drive sync", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            when {
                !sync.configured -> Text(
                    text = SyncManager.NOT_CONFIGURED_MESSAGE,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                !sync.signedIn -> {
                    Text(
                        text = "Signed out. Sign in to keep your notes in your own Google Drive, inside the app's private folder.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = onSignIn) { Text("Sign in with Google") }
                }

                else -> {
                    Text(
                        text = "Signed in as " + (sync.email ?: "a Google account"),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = if (sync.lastSyncAt > 0L) "Last sync " + formatSyncTime(sync.lastSyncAt) else "Not synced yet",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onSyncNow, enabled = !sync.running) {
                            Text(if (sync.running) "Syncing…" else "Sync now")
                        }
                        OutlinedButton(onClick = onSignOut) { Text("Sign out") }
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

            HorizontalDivider()
            Text(
                "Notely " + com.example.notely.BuildConfig.VERSION_NAME + ". Offline notes. No analytics, no tracking.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatSyncTime(millis: Long): String =
    java.text.SimpleDateFormat("d MMM, HH:mm", java.util.Locale.getDefault()).format(java.util.Date(millis))
