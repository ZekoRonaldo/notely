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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
 * Direction B, Tiles. Home is a grid of mixed-size tiles with one hero, sections are switched with
 * a segmented control instead of a drawer or a bar, and Settings is a grid of tiles rather than a
 * list of rows. Icons are line glyphs inside rounded square containers.
 */
@Composable
fun TilesNotes() {
    val c = DirectionColours
    Column(Modifier.fillMaxSize().background(c.tilesPage).verticalScroll(rememberScrollState())) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LineGlyph("▤", c.tilesInk)
            Spacer(Modifier.width(12.dp))
            Text("Notely", color = c.tilesInk, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            LineGlyph("＋", c.tilesAccent)
        }
        // Segmented tabs, not a drawer and not a bottom bar.
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp).clip(RoundedCornerShape(14.dp)).background(c.tilesTile).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("All", "Work", "Home", "Ideas").forEachIndexed { index, label ->
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (index == 0) c.tilesAccent else Color.Transparent)
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) { Text(label, color = if (index == 0) Color.White else c.tilesInk.copy(alpha = 0.7f), fontSize = 14.sp) }
            }
        }
        Spacer(Modifier.height(16.dp))
        // The hero tile spans the full width and carries the newest note.
        val hero = previewNotes.first()
        Column(
            Modifier
                .padding(horizontal = 18.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(c.tilesAccent)
                .padding(20.dp)
        ) {
            Text(hero.tag.uppercase(), color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Text(hero.title, color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(hero.preview, color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp, lineHeight = 21.sp, maxLines = 2)
        }
        Spacer(Modifier.height(14.dp))
        // Two columns of tiles, mixed heights, so the grid reads as masonry rather than a list.
        Row(Modifier.padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Tile(previewNotes[1], 190)
                Tile(previewNotes[3], 140)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Tile(previewNotes[2], 140)
                Tile(previewNotes[0], 190)
            }
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
fun TilesSettings() {
    val c = DirectionColours
    Column(Modifier.fillMaxSize().background(c.tilesPage).verticalScroll(rememberScrollState())) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LineGlyph("‹", c.tilesInk)
            Spacer(Modifier.width(12.dp))
            Text("Settings", color = c.tilesInk, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        // A grid of tiles, not a list of rows: each tile is one place to go.
        Row(Modifier.padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            SettingsTile("Appearance", "Light, dark, auto", "◐", Modifier.weight(1f))
            SettingsTile("Writing", "Bar, shortcuts", "✎", Modifier.weight(1f))
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            SettingsTile("Sync", "Signed in", "⟳", Modifier.weight(1f))
            SettingsTile("AI", "Key saved", "✦", Modifier.weight(1f))
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            SettingsTile("Styles", "Plain", "▦", Modifier.weight(1f))
            SettingsTile("About", "0.28", "ⓘ", Modifier.weight(1f))
        }
        Spacer(Modifier.height(22.dp))
        Text(
            "Every setting is a tile you can open; the ones that change often show their state on the tile itself.",
            color = c.tilesInk.copy(alpha = 0.55f),
            fontSize = 13.sp,
            lineHeight = 19.sp,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
    }
}

@Composable
fun TilesDetail(note: PreviewNote) {
    val c = DirectionColours
    Column(Modifier.fillMaxSize().background(c.tilesPage).verticalScroll(rememberScrollState())) {
        Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            LineGlyph("‹", c.tilesInk)
            Spacer(Modifier.weight(1f))
            LineGlyph("⋯", c.tilesInk)
        }
        Column(Modifier.padding(horizontal = 22.dp)) {
            Text(note.tag.uppercase(), color = c.tilesAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Text(note.title, color = c.tilesInk, fontSize = 30.sp, fontWeight = FontWeight.Bold, lineHeight = 36.sp)
            Spacer(Modifier.height(18.dp))
            Text(note.preview, color = c.tilesInk.copy(alpha = 0.82f), fontSize = 16.sp, lineHeight = 27.sp)
            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf("Format", "AI", "Share").forEach { label ->
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(c.tilesTile)
                            .padding(horizontal = 18.dp, vertical = 12.dp)
                    ) { Text(label, color = c.tilesInk, fontSize = 14.sp) }
                }
            }
        }
    }
}

@Composable
private fun Tile(note: PreviewNote, height: Int) {
    val c = DirectionColours
    Column(
        Modifier
            .fillMaxWidth()
            .height(height.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(c.tilesTile)
            .padding(16.dp)
    ) {
        Text(note.tag.uppercase(), color = c.tilesAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(note.title, color = c.tilesInk, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 2)
        Spacer(Modifier.height(6.dp))
        Text(note.preview, color = c.tilesInk.copy(alpha = 0.6f), fontSize = 12.sp, lineHeight = 17.sp, maxLines = 4)
    }
}

@Composable
private fun SettingsTile(title: String, state: String, glyph: String, modifier: Modifier = Modifier) {
    val c = DirectionColours
    Column(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(c.tilesTile)
            .padding(16.dp)
    ) {
        LineGlyph(glyph, c.tilesAccent)
        Spacer(Modifier.height(14.dp))
        Text(title, color = c.tilesInk, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(state, color = c.tilesInk.copy(alpha = 0.55f), fontSize = 13.sp)
    }
}

/** A line glyph in a rounded square container: the icon shape this direction uses. */
@Composable
private fun LineGlyph(glyph: String, ink: Color) {
    Box(
        Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(ink.copy(alpha = 0.06f)),
        contentAlignment = Alignment.Center
    ) { Text(glyph, color = ink, fontSize = 17.sp) }
}
