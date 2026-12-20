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
import com.example.notely.ui.styles.cards.Plane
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
                if (tokens.id == "boarding_pass") {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(tokens.acc, RoundedCornerShape(8.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "BOARDING PASS",
                            color = Color(0xFFE6F1FB),
                            fontSize = 12.sp,
                            letterSpacing = 1.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Plane(Color(0xFFE6F1FB), Modifier.size(18.dp))
                    }
                    androidx.compose.foundation.layout.Spacer(Modifier.height(12.dp))
                    RouteRow(tokens, data)
                    androidx.compose.foundation.layout.Spacer(Modifier.height(12.dp))
                    DashedLine(
                        color = Color(0xFFB5D4F4),
                        modifier = Modifier.fillMaxWidth().height(2.dp)
                    )
                    androidx.compose.foundation.layout.Spacer(Modifier.height(12.dp))
                } else {
                    EditorHeader(tokens, data)
                    androidx.compose.foundation.layout.Spacer(Modifier.height(10.dp))
                }
                content()
            }
        }
    }
}

/** The boarding pass route: code and city at each end, a dashed line and a plane between them. */
@Composable
fun RouteRow(tokens: StyleTokens, data: NoteCardData) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Airport(tokens, data.meta.fromCode ?: "---", data.meta.fromCity ?: "City", Alignment.Start)
        Box(Modifier.weight(1f).padding(horizontal = 8.dp)) {
            DashedLine(
                color = Color(0xFF85B7EB),
                modifier = Modifier.fillMaxWidth().height(2.dp)
            )
            Box(
                Modifier
                    .align(Alignment.Center)
                    .background(tokens.base, androidx.compose.foundation.shape.CircleShape)
                    .padding(2.dp)
            ) {
                Plane(Color(0xFF185FA5), Modifier.size(20.dp))
            }
        }
        Airport(tokens, data.meta.toCode ?: "---", data.meta.toCity ?: "City", Alignment.End)
    }
}

@Composable
private fun Airport(tokens: StyleTokens, code: String, city: String, alignment: androidx.compose.ui.Alignment.Horizontal) {
    Column(horizontalAlignment = alignment) {
        Text(
            text = code,
            color = tokens.text,
            fontSize = tokens.editorTitleSize,
            lineHeight = tokens.titleLineHeight,
            fontWeight = FontWeight.Medium
        )
        Text(text = city, color = Color(0xFF185FA5), fontSize = 11.sp)
    }
}
