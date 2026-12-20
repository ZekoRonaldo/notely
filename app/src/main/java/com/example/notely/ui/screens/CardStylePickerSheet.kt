package com.example.notely.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.notely.domain.CardStyleId
import com.example.notely.ui.cards.NoteCard
import com.example.notely.ui.cards.NoteCardCallbacks
import com.example.notely.ui.cards.NoteCardData
import com.example.notely.ui.cards.NoteCardTokens
import com.example.notely.ui.theme.LocalIsDarkTheme

/**
 * The per-note style picker: every style drawn with this note's real title and body, so the choice is
 * made on the note itself rather than on a sample.
 */
@Composable
fun CardStylePickerSheet(
    note: NoteCardData,
    chosen: String?,
    onPick: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (LocalIsDarkTheme.current) NoteCardTokens.Chrome.darkAccent else NoteCardTokens.Chrome.lightAccent
    Column(modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 20.dp)) {
            Text("Card style", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                text = "Shown with this note's own title and text.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(onClick = { onPick(null) }) {
                Text(if (chosen == null) "Automatic (in use)" else "Use automatic")
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(CardStyleId.entries.toList(), key = { it.id }) { style ->
                Column(Modifier.fillMaxWidth()) {
                    Text(
                        text = style.label + if (style.id == chosen) "  (in use)" else "",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    val ring = if (style.id == chosen) {
                        Modifier.border(2.dp, accent, RoundedCornerShape(18.dp))
                    } else {
                        Modifier
                    }
                    NoteCard(
                        data = note.copy(styleId = style.id, selected = false),
                        callbacks = NoteCardCallbacks(onClick = { onPick(style.id) }, onLongClick = {}),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .then(ring)
                            .clickable { onPick(style.id) }
                    )
                }
            }
        }
    }
}
