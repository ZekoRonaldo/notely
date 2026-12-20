package com.example.notely.ui.cards.styles

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.notely.domain.CardStyleId
import com.example.notely.ui.cards.NoteCardCallbacks
import com.example.notely.ui.cards.NoteCardData
import com.example.notely.ui.cards.NoteCardStyle
import com.example.notely.ui.cards.NoteCardTokens
import com.example.notely.ui.cards.cardClick
import com.example.notely.ui.cards.pick
import com.example.notely.ui.cards.seedOf

/**
 * A sheet of ruled paper with a strip of tape. The tilt is on the drawing only: the touch area stays
 * the straight layout rectangle, and the angle alternates by position so it never jitters.
 */
object PaperNoteCard : NoteCardStyle {
    override val id = CardStyleId.PAPER_NOTE.id
    override val label = CardStyleId.PAPER_NOTE.label

    @Composable
    override fun Render(data: NoteCardData, callbacks: NoteCardCallbacks, modifier: Modifier) {
        val t = NoteCardTokens.PaperNote
        val sheet = pick(t.variants, seedOf(data.id))
        val angle = if (data.position % 2 == 0) -t.rotation else t.rotation
        Box(
            modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp)
                .cardClick(callbacks)
        ) {
            Box(Modifier.rotate(angle)) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .background(sheet.fill)
                ) {
                    Column(
                        Modifier.padding(
                            start = t.paddingSide,
                            end = t.paddingSide,
                            top = t.paddingTop,
                            bottom = t.paddingBottom
                        )
                    ) {
                        Text(
                            text = data.title.ifBlank { "Untitled" },
                            color = sheet.ink,
                            fontSize = t.titleSize,
                            fontFamily = FontFamily.Serif,
                            fontStyle = FontStyle.Italic,
                            maxLines = NoteCardTokens.Type.titleMaxLines,
                            overflow = TextOverflow.Ellipsis
                        )
                        val body = if (data.locked) "Locked note" else data.body
                        if (body.isNotBlank()) {
                            Text(
                                text = body,
                                color = sheet.ink,
                                fontSize = t.bodySize,
                                lineHeight = t.lineHeight,
                                fontFamily = FontFamily.Serif,
                                maxLines = NoteCardTokens.Type.bodyMaxLines,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .padding(top = 6.dp)
                                    .drawBehind {
                                        val step = t.lineHeight.toPx()
                                        var y = step
                                        while (y < size.height) {
                                            drawLine(
                                                color = sheet.rule,
                                                start = Offset(0f, y),
                                                end = Offset(size.width, y),
                                                strokeWidth = t.ruleThickness.toPx()
                                            )
                                            y += step
                                        }
                                    }
                            )
                        }
                    }
                    Box(
                        Modifier
                            .align(Alignment.TopCenter)
                            .offset(y = -t.tapeOverlap)
                            .rotate(t.tapeRotation)
                            .width(t.tapeWidth)
                            .height(t.tapeHeight)
                            .background(sheet.tape)
                    )
                }
            }
        }
    }
}
