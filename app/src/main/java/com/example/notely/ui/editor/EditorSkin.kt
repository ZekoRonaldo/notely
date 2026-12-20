package com.example.notely.ui.editor

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import com.example.notely.ui.styles.Ink
import com.example.notely.ui.styles.StyleCatalog
import com.example.notely.ui.styles.StyleTokens

/**
 * What a style does to the editor: the paper it is written on, the ink it is written in, the
 * typeface and the chrome. Every field is read from the same [StyleTokens] the card draws with, so
 * the inside of a note cannot drift from the outside.
 */
data class EditorSkin(
    val background: Color,
    val titleInk: Color,
    val bodyInk: Color,
    val metaInk: Color,
    val accent: Color,
    val titleFont: FontFamily,
    val bodyFont: FontFamily,
    val titleWeight: FontWeight,
    val titleSize: TextUnit,
    val bodySize: TextUnit,
    val bodyLineHeight: TextUnit,
    val topBar: Color,
    val onTopBar: Color,
    /** Muted ink for placeholders and hints, chosen against the page. */
    val hintInk: Color,
    /** Ink for secondary actions on the page: the accent when it reads, the body ink when it does not. */
    val actionInk: Color,
    val tokens: StyleTokens
)

/** The editor's view of a style. */
fun editorSkinFor(tokens: StyleTokens): EditorSkin = EditorSkin(
    background = tokens.base,
    titleInk = tokens.text,
    // The mono and paper styles print their body in the main ink; the dark and glass styles print
    // it in the secondary ink, exactly as their cards do.
    bodyInk = if (tokens.family == com.example.notely.ui.styles.StyleFamily.TERMINAL ||
        tokens.family == com.example.notely.ui.styles.StyleFamily.EDITORIAL
    ) {
        tokens.text
    } else {
        tokens.sub
    },
    metaInk = tokens.sub,
    accent = tokens.acc,
    titleFont = tokens.titleFont,
    bodyFont = tokens.bodyFont,
    titleWeight = tokens.titleWeight,
    titleSize = tokens.editorTitleSize,
    bodySize = tokens.editorBodySize,
    bodyLineHeight = tokens.editorBodyLineHeight,
    topBar = tokens.barFill,
    onTopBar = tokens.barText,
    hintInk = readableInk(tokens.hint, tokens.base, minimum = 3.0),
    actionInk = readableInk(tokens.acc, tokens.base, minimum = 3.0),
    tokens = tokens
)

/** The editor for a style id, falling back to the first style when the id is unknown. */
@Composable
fun editorSkinFor(styleId: String?): EditorSkin = editorSkinFor(StyleCatalog.require(styleId))

/**
 * [preferred] when it clears [minimum] against [page], otherwise the page's readable ink. Every
 * placeholder, hint and secondary action goes through this, so no style can ship washed-out ink.
 */
fun readableInk(preferred: Color, page: Color, minimum: Double = 3.0): Color =
    Ink.readableInk(preferred, page, minimum)

/** Kept for the screens that frame their content; the decoration itself is drawn by the backdrop. */
fun Modifier.editorFrame(tokens: StyleTokens): Modifier = this
