package com.example.notely.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.notely.ui.editor.EditorPreview
import com.example.notely.ui.styles.NoteCard
import com.example.notely.ui.styles.NoteCardCallbacks
import com.example.notely.ui.styles.NoteCardData
import com.example.notely.ui.styles.StyleCatalog

/**
 * The per-note style picker: every one of the thirteen drawn with this note's own title and body,
 * card first and the top of its editor under it, so the choice is made on the note itself.
 */
@Composable
fun CardStylePickerSheet(
    note: NoteCardData,
    chosen: String?,
    onPick: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = MaterialTheme.colorScheme.primary
    Column(modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 20.dp)) {
            Text("Note style", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                text = "Shown with this note's own title and text. The editor below each card is the top of the screen that note opens into.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(onClick = { onPick(null) }) {
                Text(if (chosen == null) "Automatic (in use)" else "Use automatic")
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(StyleCatalog.all, key = { it.id }) { tokens ->
                Column(Modifier.fillMaxWidth()) {
                    Text(
                        text = tokens.label + if (tokens.id == chosen) "  (in use)" else "",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    val ring = if (tokens.id == chosen) {
                        Modifier.border(2.dp, accent, RoundedCornerShape(tokens.radius))
                    } else {
                        Modifier
                    }
                    NoteCard(
                        data = note.copy(styleId = tokens.id, selected = false),
                        callbacks = NoteCardCallbacks(onClick = { onPick(tokens.id) }, onLongClick = {}),
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(ring)
                            .clickable { onPick(tokens.id) }
                    )
                    EditorPreview(
                        tokens = tokens,
                        data = note.copy(styleId = tokens.id),
                        height = 150.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .padding(top = 6.dp)
                            .clickable { onPick(tokens.id) }
                    )
                }
            }
        }
    }
}
