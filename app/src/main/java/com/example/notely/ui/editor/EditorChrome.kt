package com.example.notely.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.notely.ui.theme.Chromatic
import com.example.notely.ui.theme.ChromaticSkin
import com.example.notely.ui.theme.Poppins
import com.example.notely.ui.theme.accentBrush
import com.example.notely.ui.theme.chromaticSkin
import com.example.notely.ui.theme.LocalIsDarkTheme

/**
 * The editor's top row, in the app's chrome rather than on the note's own colour: one glass strip
 * with each control in its own soft button, the back control in the same language as every other
 * screen. The controls, their order and what they do are exactly what they were.
 */
@Composable
fun EditorTopStrip(
    checklistOn: Boolean,
    labelsOn: Boolean,
    pinned: Boolean,
    onBack: () -> Unit,
    onChecklist: () -> Unit,
    onLabels: () -> Unit,
    onAi: () -> Unit,
    onStyle: () -> Unit,
    onPin: () -> Unit,
    onTrash: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dark = LocalIsDarkTheme.current
    val skin = chromaticSkin(dark)
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .shadow(14.dp, RoundedCornerShape(26.dp), ambientColor = skin.shadow, spotColor = skin.shadow)
            .clip(RoundedCornerShape(26.dp))
            .background(skin.glass)
            .border(1.dp, skin.glassBorder, RoundedCornerShape(26.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        StripButton(skin, "Back", onClick = onBack, filled = true) {
            Icon(Icons.Filled.ArrowBack, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
        StripButton(skin, if (checklistOn) "Hide checklist" else "Show checklist", onClick = onChecklist, active = checklistOn) {
            Icon(
                Icons.Filled.Check,
                contentDescription = null,
                tint = if (checklistOn) Color.White else skin.ink.copy(alpha = 0.72f),
                modifier = Modifier.size(18.dp)
            )
        }
        StripButton(skin, if (labelsOn) "Hide labels" else "Show labels", onClick = onLabels, active = labelsOn) {
            Icon(
                Icons.Filled.List,
                contentDescription = null,
                tint = if (labelsOn) Color.White else skin.ink.copy(alpha = 0.72f),
                modifier = Modifier.size(18.dp)
            )
        }
        // The AI control keeps its word, as it had in the old bar.
        Box(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(skin.chip.copy(alpha = if (dark) 0.7f else 1f))
                .border(1.dp, skin.glassBorder, RoundedCornerShape(50))
                .clickable(onClickLabel = "AI", onClick = onAi)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                "AI",
                fontFamily = Poppins,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = skin.accent
            )
        }
        StripButton(skin, "Note style", onClick = onStyle) {
            Icon(Icons.Filled.Create, contentDescription = null, tint = skin.ink.copy(alpha = 0.72f), modifier = Modifier.size(17.dp))
        }
        StripButton(skin, if (pinned) "Unpin" else "Pin", onClick = onPin, active = pinned) {
            Icon(
                Icons.Filled.Star,
                contentDescription = null,
                tint = if (pinned) Color.White else skin.ink.copy(alpha = 0.72f),
                modifier = Modifier.size(17.dp)
            )
        }
        StripButton(skin, "Move to trash", onClick = onTrash) {
            Icon(Icons.Filled.Delete, contentDescription = null, tint = skin.ink.copy(alpha = 0.72f), modifier = Modifier.size(17.dp))
        }
    }
}

@Composable
private fun StripButton(
    skin: ChromaticSkin,
    description: String,
    onClick: () -> Unit,
    active: Boolean = false,
    filled: Boolean = false,
    content: @Composable () -> Unit
) {
    val shape = if (filled) CircleShape else RoundedCornerShape(14.dp)
    Box(
        Modifier
            .size(38.dp)
            .clip(shape)
            .then(
                if (active || filled) Modifier.background(skin.accentBrush())
                else Modifier.background(skin.glassStrong.copy(alpha = if (skin.dark) 0.55f else 0.75f))
            )
            .clickable(onClickLabel = description, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { content() }
}

/**
 * The formatting bar's own glass: the note's style still paints the page, but the bar is chrome, so
 * it wears the app's glass and its glyphs take the app's ink.
 */
@Composable
fun chromaticBarTokens(tokens: com.example.notely.ui.styles.StyleTokens): com.example.notely.ui.styles.StyleTokens {
    val dark = LocalIsDarkTheme.current
    val skin = chromaticSkin(dark)
    return tokens.copy(
        toolbarFill = skin.glass,
        toolbarBorder = skin.glassBorder,
        toolbarRadius = 26.dp,
        text = skin.ink,
        sub = skin.inkSoft,
        acc = skin.accent,
        chipFill = skin.chip,
        chipBorder = skin.glassBorder,
        chipText = skin.chipInk
    )
}
