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
import com.example.notely.domain.NoteSort
import com.example.notely.domain.NoteStyle
import com.example.notely.domain.ThemeMode
import com.example.notely.domain.ThemePreset
import com.example.notely.vm.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val hasKey by viewModel.hasGeminiKey.collectAsStateWithLifecycle()
    var keyText by remember { mutableStateOf("") }
    var modelText by remember(settings.geminiModel) { mutableStateOf(settings.geminiModel) }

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
            Text(
                text = if (viewModel.syncConfigured)
                    "An OAuth client ID is built in. Sign-in arrives in the next build."
                else
                    "Not set up yet. This build has no OAuth client ID, so sync is switched off and nothing is sent anywhere. Add your Web client ID to local.properties and rebuild to turn it on.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider()
            Text(
                "Notely 1.0. Offline notes. No analytics, no tracking.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
