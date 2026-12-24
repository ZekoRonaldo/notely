package com.example.notely.ui.redesign

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Direction A, Deck. Notes are full-width cards with a lot of air, the title does the talking, and
 * a single floating action is the only navigation on the page. Settings are three large blocks with
 * the switch at the size of a finger, not a list of rows. Icons are filled squircles.
 */
@Composable
fun DeckNotes(onOpen: (PreviewNote) -> Unit = {}) {
    val c = DirectionColours
    Box(Modifier.fillMaxSize().background(c.deckPage)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilledSquircle("☰", c.deckInk)
                Spacer(Modifier.width(14.dp))
                Text("Notes", color = c.deckInk, fontSize = 34.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                FilledSquircle("⌕", c.deckAccent)
            }
            Spacer(Modifier.height(26.dp))
            previewNotes.take(3).forEach { note ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(c.deckCard)
                        .clickable { onOpen(note) }
                        .padding(22.dp)
                ) {
                    Text(note.tag.uppercase(), color = c.deckAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    Text(note.title, color = c.deckInk, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(10.dp))
                    Text(note.preview, color = c.deckInk.copy(alpha = 0.66f), fontSize = 16.sp, lineHeight = 25.sp, maxLines = 3)
                    Spacer(Modifier.height(14.dp))
                    Text("${note.words} words · ${note.minutes} min", color = c.deckInk.copy(alpha = 0.45f), fontSize = 12.sp)
                }
                Spacer(Modifier.height(22.dp))
            }
        }
        // The one control on the page: everything else is in the drawer.
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp)
                .size(64.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(c.deckAccent),
            contentAlignment = Alignment.Center
        ) { Text("+", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Medium) }
    }
}

@Composable
fun DeckSettings() {
    val c = DirectionColours
    Column(Modifier.fillMaxSize().background(c.deckPage).verticalScroll(rememberScrollState()).padding(22.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilledSquircle("‹", c.deckInk)
            Spacer(Modifier.width(14.dp))
            Text("Settings", color = c.deckInk, fontSize = 34.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(26.dp))
        DeckBlock("Appearance", "Light, dark, or the phone's own choice.") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("Light", "Dark", "Auto").forEachIndexed { index, label ->
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (index == 2) c.deckAccent else c.deckCard)
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                    ) {
                        Text(label, color = if (index == 2) Color.White else c.deckInk, fontSize = 15.sp)
                    }
                }
            }
        }
        DeckBlock("Writing", "The editor's own tools.") {
            DeckSwitchRow("Formatting bar", true)
            DeckSwitchRow("Markdown shortcuts", true)
            DeckSwitchRow("Auto-link addresses", false)
        }
        DeckBlock("Sync", "Drive holds a copy of every note.") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Signed in", color = c.deckInk, fontSize = 16.sp)
                Spacer(Modifier.weight(1f))
                Text("Sync now", color = c.deckAccent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun DeckDetail(note: PreviewNote) {
    val c = DirectionColours
    Box(Modifier.fillMaxSize().background(c.deckInk.copy(alpha = 0.35f))) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(top = 120.dp)
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(c.deckCard)
                .padding(26.dp)
        ) {
            Box(Modifier.width(44.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(c.deckInk.copy(alpha = 0.18f)))
            Spacer(Modifier.height(22.dp))
            Text(note.title, color = c.deckInk, fontSize = 30.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Text(note.tag.uppercase(), color = c.deckAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(20.dp))
            Text(note.preview, color = c.deckInk.copy(alpha = 0.8f), fontSize = 17.sp, lineHeight = 28.sp)
            Spacer(Modifier.height(28.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FilledSquircle("Aa", c.deckInk)
                FilledSquircle("✎", c.deckInk)
                FilledSquircle("⋯", c.deckInk)
            }
        }
    }
}

@Composable
private fun FilledSquircle(glyph: String, ink: Color) {
    Box(
        Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(ink.copy(alpha = 0.08f)),
        contentAlignment = Alignment.Center
    ) { Text(glyph, color = ink, fontSize = 17.sp) }
}

@Composable
private fun DeckBlock(title: String, subtitle: String, content: @Composable () -> Unit) {
    val c = DirectionColours
    Column(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 18.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(c.deckCard)
            .padding(22.dp)
    ) {
        Text(title, color = c.deckInk, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(subtitle, color = c.deckInk.copy(alpha = 0.55f), fontSize = 14.sp)
        Spacer(Modifier.height(16.dp))
        content()
    }
}

@Composable
private fun DeckSwitchRow(label: String, on: Boolean) {
    val c = DirectionColours
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = c.deckInk, fontSize = 16.sp)
        Spacer(Modifier.weight(1f))
        Switch(checked = on, onCheckedChange = {})
    }
}
