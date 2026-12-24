package com.example.notely.ui.redesign

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Direction C, Editorial. No cards, no containers: a dense text list separated by hairlines, with
 * type doing the work. Settings is a plain grouped list with small monochrome glyphs, and the way
 * into everything else is a word at the top of the page, not an icon.
 */
@Composable
fun EditorialNotes() {
    val c = DirectionColours
    Column(Modifier.fillMaxSize().background(c.editorialPage).verticalScroll(rememberScrollState())) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Notely", color = c.editorialInk, fontSize = 19.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text("Menu", color = c.editorialInk.copy(alpha = 0.7f), fontSize = 13.sp)
            Spacer(Modifier.width(16.dp))
            Text("New", color = c.editorialAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        HorizontalDivider(color = c.editorialInk, thickness = 1.dp)
        Text(
            "All notes · 4",
            color = c.editorialInk.copy(alpha = 0.5f),
            fontSize = 11.sp,
            letterSpacing = 1.5.sp,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
        )
        previewNotes.forEachIndexed { index, note ->
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(note.title, color = c.editorialInk, fontSize = 20.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(note.tag, color = c.editorialAccent, fontSize = 11.sp, letterSpacing = 1.sp)
                }
                Spacer(Modifier.height(6.dp))
                Text(note.preview, color = c.editorialInk.copy(alpha = 0.72f), fontSize = 14.sp, lineHeight = 21.sp, maxLines = 2)
                Spacer(Modifier.height(8.dp))
                Text("${note.minutes} min read", color = c.editorialInk.copy(alpha = 0.4f), fontSize = 11.sp)
            }
            HorizontalDivider(color = c.editorialRule, thickness = 1.dp, modifier = Modifier.padding(horizontal = 20.dp))
        }
    }
}

@Composable
fun EditorialSettings() {
    val c = DirectionColours
    Column(Modifier.fillMaxSize().background(c.editorialPage).verticalScroll(rememberScrollState())) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Settings", color = c.editorialInk, fontSize = 19.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text("Done", color = c.editorialAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        HorizontalDivider(color = c.editorialInk, thickness = 1.dp)
        EditorialGroup("Appearance") {
            EditorialRow("◐", "Theme", "Auto")
            EditorialRow("Aa", "Text size", "Normal")
        }
        EditorialGroup("Writing") {
            EditorialRow("✎", "Formatting bar", "Always")
            EditorialRow("#", "Markdown shortcuts", "On")
            EditorialRow("↗", "Auto-link addresses", "On")
        }
        EditorialGroup("Sync and AI") {
            EditorialRow("⟳", "Google Drive", "Signed in")
            EditorialRow("✦", "Gemini key", "Saved")
        }
        EditorialGroup("About") {
            EditorialRow("ⓘ", "Version", "0.28")
        }
    }
}

@Composable
fun EditorialDetail(note: PreviewNote) {
    val c = DirectionColours
    Column(Modifier.fillMaxSize().background(c.editorialPage).verticalScroll(rememberScrollState())) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Back", color = c.editorialAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text("Edit", color = c.editorialInk.copy(alpha = 0.6f), fontSize = 13.sp)
        }
        HorizontalDivider(color = c.editorialRule, thickness = 1.dp)
        Column(Modifier.padding(horizontal = 22.dp, vertical = 20.dp)) {
            Text(note.tag.uppercase(), color = c.editorialAccent, fontSize = 11.sp, letterSpacing = 1.5.sp)
            Spacer(Modifier.height(10.dp))
            Text(note.title, color = c.editorialInk, fontSize = 32.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, lineHeight = 38.sp)
            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = c.editorialRule, thickness = 1.dp)
            Spacer(Modifier.height(16.dp))
            Text(note.preview, color = c.editorialInk.copy(alpha = 0.86f), fontSize = 16.sp, lineHeight = 28.sp)
            Spacer(Modifier.height(20.dp))
            Text("${note.words} words · ${note.minutes} min read", color = c.editorialInk.copy(alpha = 0.45f), fontSize = 12.sp)
        }
    }
}

@Composable
private fun EditorialGroup(title: String, content: @Composable () -> Unit) {
    val c = DirectionColours
    Text(
        title.uppercase(),
        color = c.editorialInk.copy(alpha = 0.45f),
        fontSize = 10.sp,
        letterSpacing = 1.6.sp,
        modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 8.dp)
    )
    HorizontalDivider(color = c.editorialRule, thickness = 1.dp, modifier = Modifier.padding(horizontal = 20.dp))
    content()
}

@Composable
private fun EditorialRow(glyph: String, label: String, value: String) {
    val c = DirectionColours
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(glyph, color = c.editorialInk.copy(alpha = 0.55f), fontSize = 13.sp, modifier = Modifier.width(18.dp))
        Text(label, color = c.editorialInk, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Text(value, color = c.editorialInk.copy(alpha = 0.5f), fontSize = 13.sp)
    }
    HorizontalDivider(color = c.editorialRule, thickness = 1.dp, modifier = Modifier.padding(horizontal = 20.dp))
}
