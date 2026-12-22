package com.example.notely.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.notely.domain.BlockType
import com.example.notely.domain.InlineType
import com.example.notely.ui.styles.StyleTokens

/** Everything the bar can ask the editor to do. */
sealed interface FormatCommand {
    data class Toggle(val type: InlineType, val value: String? = null) : FormatCommand
    data class Apply(val type: InlineType, val value: String? = null) : FormatCommand
    data class Block(val type: BlockType) : FormatCommand
    data object Indent : FormatCommand
    data object Outdent : FormatCommand
    data object ClearFormatting : FormatCommand
    data object Undo : FormatCommand
    data object Redo : FormatCommand
    data object OpenPanel : FormatCommand
    data object ClosePanel : FormatCommand
    data object Find : FormatCommand
    data object InsertDivider : FormatCommand
    data object InsertDateTime : FormatCommand
    data object Link : FormatCommand
}

/** What the bar shows as active for the current caret or selection. */
data class FormatState(
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strike: Boolean = false,
    val mixed: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val block: BlockType = BlockType.PARAGRAPH
)

/**
 * The formatting bar: one scrollable row docked above the keyboard, drawn in the note's own style so
 * it belongs to the page. Every colour is a token, so a style never needs a second palette.
 */
@Composable
fun FormattingBar(
    tokens: StyleTokens,
    state: FormatState,
    onCommand: (FormatCommand) -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(tokens.toolbarRadius)
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .background(tokens.toolbarFill, shape)
            .border(1.dp, tokens.toolbarBorder, shape)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        BarButton(tokens, "↶", "Undo", enabled = state.canUndo) { onCommand(FormatCommand.Undo) }
        BarButton(tokens, "↷", "Redo", enabled = state.canRedo) { onCommand(FormatCommand.Redo) }
        BarDivider(tokens)
        BarButton(tokens, "Aa", "Text style") { onCommand(FormatCommand.OpenPanel) }
        BarButton(tokens, "B", "Bold", active = state.bold, weight = FontWeight.Bold) {
            onCommand(FormatCommand.Toggle(InlineType.BOLD))
        }
        BarButton(tokens, "I", "Italic", active = state.italic, italic = true) {
            onCommand(FormatCommand.Toggle(InlineType.ITALIC))
        }
        BarButton(tokens, "U", "Underline", active = state.underline, underline = true) {
            onCommand(FormatCommand.Toggle(InlineType.UNDERLINE))
        }
        BarButton(tokens, "S", "Strikethrough", active = state.strike, strike = true) {
            onCommand(FormatCommand.Toggle(InlineType.STRIKE))
        }
        BarDivider(tokens)
        BarButton(tokens, "▮", "Highlight") { onCommand(FormatCommand.Toggle(InlineType.HIGHLIGHT, "yellow")) }
        BarButton(tokens, "A", "Text colour") { onCommand(FormatCommand.OpenPanel) }
        BarDivider(tokens)
        BarButton(tokens, "H", "Heading", active = state.block in headingBlocks) {
            onCommand(FormatCommand.Block(BlockType.HEADING_1))
        }
        BarButton(tokens, "•", "Bullet list", active = state.block == BlockType.BULLET) {
            onCommand(FormatCommand.Block(BlockType.BULLET))
        }
        BarButton(tokens, "1.", "Numbered list", active = state.block == BlockType.NUMBERED) {
            onCommand(FormatCommand.Block(BlockType.NUMBERED))
        }
        BarButton(tokens, "⇥", "Indent") { onCommand(FormatCommand.Indent) }
        BarButton(tokens, "⇤", "Outdent") { onCommand(FormatCommand.Outdent) }
        BarButton(tokens, "❝", "Quote", active = state.block == BlockType.QUOTE) {
            onCommand(FormatCommand.Block(BlockType.QUOTE))
        }
        BarDivider(tokens)
        BarButton(tokens, "</>", "Inline code") { onCommand(FormatCommand.Toggle(InlineType.CODE)) }
        BarButton(tokens, "{ }", "Code block", active = state.block == BlockType.CODE_BLOCK) {
            onCommand(FormatCommand.Block(BlockType.CODE_BLOCK))
        }
        BarButton(tokens, "—", "Divider") { onCommand(FormatCommand.InsertDivider) }
        BarButton(tokens, "🔗", "Link") { onCommand(FormatCommand.Link) }
        BarDivider(tokens)
        BarButton(tokens, "⌕", "Find and replace") { onCommand(FormatCommand.Find) }
    }
}

private val headingBlocks = setOf(BlockType.HEADING_1, BlockType.HEADING_2, BlockType.HEADING_3)

@Composable
private fun BarDivider(tokens: StyleTokens) {
    Box(
        Modifier
            .padding(horizontal = 4.dp)
            .size(width = 1.dp, height = 22.dp)
            .background(tokens.toolbarBorder.copy(alpha = 0.4f))
    )
}

@Composable
private fun BarButton(
    tokens: StyleTokens,
    label: String,
    description: String,
    active: Boolean = false,
    enabled: Boolean = true,
    weight: FontWeight = FontWeight.Medium,
    italic: Boolean = false,
    underline: Boolean = false,
    strike: Boolean = false,
    onClick: () -> Unit
) {
    val ink = when {
        !enabled -> tokens.text.copy(alpha = 0.4f)
        active -> tokens.acc
        else -> tokens.text
    }
    Box(
        Modifier
            .size(40.dp)
            .background(
                if (active) tokens.acc.copy(alpha = 0.16f) else Color.Transparent,
                RoundedCornerShape(10.dp)
            )
            .clickable(enabled = enabled) { onClick() }
            .padding(2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = ink,
            fontSize = 15.sp,
            fontWeight = weight,
            fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
            textDecoration = when {
                underline -> TextDecoration.Underline
                strike -> TextDecoration.LineThrough
                else -> TextDecoration.None
            },
            fontFamily = if (label.startsWith("<")) FontFamily.Monospace else FontFamily.Default,
            modifier = Modifier.padding(1.dp)
        )
    }
}

/**
 * The Aa panel: heading and size chips, the two colour rows and clear formatting, in the same chrome
 * as the bar. It is a sheet so the keyboard can stay up behind it.
 */
@Composable
fun FormattingPanel(
    tokens: StyleTokens,
    state: FormatState,
    onCommand: (FormatCommand) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = RichTextStyle.paletteFor(tokens)
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Text style", color = tokens.text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Chip(tokens, "Body", state.block == BlockType.PARAGRAPH) { onCommand(FormatCommand.Block(BlockType.PARAGRAPH)) }
            Chip(tokens, "H1", state.block == BlockType.HEADING_1) { onCommand(FormatCommand.Block(BlockType.HEADING_1)) }
            Chip(tokens, "H2", state.block == BlockType.HEADING_2) { onCommand(FormatCommand.Block(BlockType.HEADING_2)) }
            Chip(tokens, "H3", state.block == BlockType.HEADING_3) { onCommand(FormatCommand.Block(BlockType.HEADING_3)) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Chip(tokens, "Small", false) { onCommand(FormatCommand.Apply(InlineType.SIZE, "small")) }
            Chip(tokens, "Normal", false) { onCommand(FormatCommand.Apply(InlineType.SIZE, null)) }
            Chip(tokens, "Large", false) { onCommand(FormatCommand.Apply(InlineType.SIZE, "large")) }
            Chip(tokens, "Huge", false) { onCommand(FormatCommand.Apply(InlineType.SIZE, "huge")) }
        }
        Text("Text colour", color = tokens.sub, style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RichTextStyle.TEXT_KEYS.forEach { key ->
                Swatch(
                    colour = palette.text.getValue(key),
                    description = key,
                    selected = false,
                    border = tokens.chipBorder
                ) { onCommand(FormatCommand.Apply(InlineType.FOREGROUND, key)) }
            }
        }
        Text("Highlight", color = tokens.sub, style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RichTextStyle.HIGHLIGHT_KEYS.forEach { key ->
                Swatch(
                    colour = palette.highlight.getValue(key),
                    description = key,
                    selected = false,
                    border = tokens.chipBorder
                ) { onCommand(FormatCommand.Apply(InlineType.HIGHLIGHT, key)) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Chip(tokens, "Superscript", false) { onCommand(FormatCommand.Apply(InlineType.SUPERSCRIPT)) }
            Chip(tokens, "Subscript", false) { onCommand(FormatCommand.Apply(InlineType.SUBSCRIPT)) }
            Chip(tokens, "Clear formatting", false) { onCommand(FormatCommand.ClearFormatting) }
        }
    }
}

@Composable
private fun Chip(tokens: StyleTokens, label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .background(
                if (active) tokens.acc.copy(alpha = 0.2f) else tokens.chipFill,
                RoundedCornerShape(20.dp)
            )
            .border(1.dp, if (active) tokens.acc else tokens.chipBorder, RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(label, color = if (active) tokens.acc else tokens.chipText, fontSize = 13.sp)
    }
}

@Composable
private fun Swatch(
    colour: Color,
    description: String,
    selected: Boolean,
    border: Color,
    onClick: () -> Unit
) {
    Box(
        Modifier
            .size(26.dp)
            .background(colour, CircleShape)
            // The edge has to be visible on a light surface as well as a dark one.
            .border(if (selected) 2.dp else 1.dp, border, CircleShape)
            .clickable { onClick() }
    )
}
