package com.example.notely.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.notely.ui.styles.BackdropScale
import com.example.notely.ui.styles.NoteCardData
import com.example.notely.ui.styles.StyleBackdrop
import com.example.notely.ui.styles.StyleTokens
import com.example.notely.ui.styles.cards.DashedLine
import com.example.notely.ui.styles.cards.PunchedDivider
import com.example.notely.ui.styles.formatCardDay
import com.example.notely.ui.styles.formatCardMonth
import com.example.notely.ui.styles.formatCardWeekday

/**
 * The frame every editor shares: the card's own background and decoration, the card's header, and
 * the style's furniture (the ticket stub, the boarding pass route). The editor screen and the
 * gallery both draw through this one composable, which is what stops a picture of a style and the
 * screen a note opens into from disagreeing.
 */
@Composable
fun EditorShell(
    tokens: StyleTokens,
    data: NoteCardData,
    modifier: Modifier = Modifier,
    showTitle: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val screen = MaterialTheme.colorScheme.background
    Box(modifier.fillMaxSize().background(tokens.base)) {
        if (tokens.id == "ticket") {
            Row(Modifier.fillMaxSize()) {
                Column(
                    Modifier
                        .width(96.dp)
                        .fillMaxHeight()
                        .background(tokens.acc)
                        .padding(vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(formatCardMonth(data.updatedAt), color = Color(0xFFE1F5EE), fontSize = 11.sp)
                    Text(
                        text = formatCardDay(data.updatedAt),
                        color = Color(0xFFE1F5EE),
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(formatCardWeekday(data.updatedAt), color = Color(0xFFE1F5EE), fontSize = 11.sp)
                }
                PunchedDivider(tokens, screen, Modifier.fillMaxHeight())
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    EditorHeader(tokens, data, showTitle = showTitle)
                    androidx.compose.foundation.layout.Spacer(Modifier.height(10.dp))
                    content()
                }
            }
        } else {
            StyleBackdrop(
                tokens = tokens,
                scale = BackdropScale,
                modifier = Modifier.fillMaxSize()
            )
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                EditorHeader(tokens, data, showTitle = showTitle)
                androidx.compose.foundation.layout.Spacer(Modifier.height(10.dp))
                content()
            }
        }
    }
}


/**
 * The top of a real editor, for the debug gallery: the same [EditorShell] the editor screen draws,
 * with the title and body roles filled in from a sample note. Never used by the app's own screens.
 */
@Composable
fun EditorPeek(
    tokens: StyleTokens,
    data: NoteCardData,
    modifier: Modifier = Modifier,
    height: androidx.compose.ui.unit.Dp = 380.dp
) {
    Box(modifier.fillMaxWidth().height(height)) {
        EditorShell(tokens = tokens, data = data, modifier = Modifier.fillMaxSize()) {
            Text(
                text = data.title.ifBlank { "Untitled note" },
                color = tokens.text,
                fontSize = tokens.editorTitleSize,
                lineHeight = tokens.titleLineHeight,
                fontFamily = tokens.titleFont,
                fontWeight = tokens.titleWeight,
                maxLines = 2
            )
            androidx.compose.foundation.layout.Spacer(Modifier.height(8.dp))
            Text(
                text = data.preview.ifBlank { "Start writing" },
                color = if (data.preview.isBlank()) tokens.hint else tokens.sub,
                fontSize = tokens.editorBodySize,
                lineHeight = tokens.editorBodyLineHeight,
                fontFamily = tokens.bodyFont,
                maxLines = 5
            )
            androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            Text(
                text = "Add a label",
                color = tokens.hint,
                fontSize = tokens.editorBodySize
            )
        }
    }
}
package com.example.notely.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.notely.ui.styles.BackdropScale
import com.example.notely.ui.styles.NoteCardData
import com.example.notely.ui.styles.StyleBackdrop
import com.example.notely.ui.styles.StyleTokens
import com.example.notely.ui.styles.cards.DashedLine
import com.example.notely.ui.styles.cards.PunchedDivider
import com.example.notely.ui.styles.formatCardDay
import com.example.notely.ui.styles.formatCardMonth
import com.example.notely.ui.styles.formatCardWeekday

/**
 * The frame every editor shares: the card's own background and decoration, the card's header, and
 * the style's furniture (the ticket stub, the boarding pass route). The editor screen and the
 * gallery both draw through this one composable, which is what stops a picture of a style and the
 * screen a note opens into from disagreeing.
 */
@Composable
fun EditorShell(
    tokens: StyleTokens,
    data: NoteCardData,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val screen = MaterialTheme.colorScheme.background
    Box(modifier.fillMaxSize().background(tokens.base)) {
        if (tokens.id == "ticket") {
            Row(Modifier.fillMaxSize()) {
                Column(
                    Modifier
                        .width(96.dp)
                        .fillMaxHeight()
                        .background(tokens.acc)
                        .padding(vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(formatCardMonth(data.updatedAt), color = Color(0xFFE1F5EE), fontSize = 11.sp)
                    Text(
                        text = formatCardDay(data.updatedAt),
                        color = Color(0xFFE1F5EE),
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(formatCardWeekday(data.updatedAt), color = Color(0xFFE1F5EE), fontSize = 11.sp)
                }
                PunchedDivider(tokens, screen, Modifier.fillMaxHeight())
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    EditorHeader(tokens, data)
                    androidx.compose.foundation.layout.Spacer(Modifier.height(10.dp))
                    content()
                }
            }
        } else {
            StyleBackdrop(
                tokens = tokens,
                scale = BackdropScale,
                modifier = Modifier.fillMaxSize()
            )
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                EditorHeader(tokens, data)
                androidx.compose.foundation.layout.Spacer(Modifier.height(10.dp))
                content()
            }
        }
    }
}


/**
 * The top of a real editor, for the debug gallery: the same [EditorShell] the editor screen draws,
 * with the title and body roles filled in from a sample note. Never used by the app's own screens.
 */
@Composable
fun EditorPeek(
    tokens: StyleTokens,
    data: NoteCardData,
    modifier: Modifier = Modifier,
    height: androidx.compose.ui.unit.Dp = 380.dp
) {
    Box(modifier.fillMaxWidth().height(height)) {
        EditorShell(tokens = tokens, data = data, modifier = Modifier.fillMaxSize()) {
            Text(
                text = data.title.ifBlank { "Untitled note" },
                color = tokens.text,
                fontSize = tokens.editorTitleSize,
                lineHeight = tokens.titleLineHeight,
                fontFamily = tokens.titleFont,
                fontWeight = tokens.titleWeight,
                maxLines = 2
            )
            androidx.compose.foundation.layout.Spacer(Modifier.height(8.dp))
            Text(
                text = data.preview.ifBlank { "Start writing" },
                color = if (data.preview.isBlank()) tokens.hint else tokens.sub,
                fontSize = tokens.editorBodySize,
                lineHeight = tokens.editorBodyLineHeight,
                fontFamily = tokens.bodyFont,
                maxLines = 5
            )
            androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            Text(
                text = "Add a label",
                color = tokens.hint,
                fontSize = tokens.editorBodySize
            )
        }
    }
}
