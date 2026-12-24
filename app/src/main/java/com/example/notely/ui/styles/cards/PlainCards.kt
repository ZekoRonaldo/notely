package com.example.notely.ui.styles.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.notely.ui.styles.NoteCardCallbacks
import com.example.notely.ui.styles.NoteCardData
import com.example.notely.ui.styles.StyleCard
import com.example.notely.ui.styles.StyleTokens
import com.example.notely.ui.styles.cardClick
import com.example.notely.ui.styles.cardSemantics

/**
 * The plain style's card: a sheet of paper, the title, three lines of the note, and the date. No
 * decoration, no furniture, nothing that competes with the words. Its only colour is the accent the
 * note picked from the style's own five.
 */
object PlainCard : StyleCard {
    override val id: String = "plain"

    @Composable
    override fun Render(
        data: NoteCardData,
        tokens: StyleTokens,
        callbacks: NoteCardCallbacks,
        modifier: Modifier
    ) {
        val shape = RoundedCornerShape(tokens.radius)
        Column(
            modifier
                .fillMaxWidth()
                .cardSemantics(data)
                .cardClick(callbacks)
                .background(tokens.base, shape)
                .border(tokens.borderWidth, tokens.borderColor, shape)
                .padding(horizontal = tokens.padH, vertical = tokens.padV)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = data.title.ifBlank { "Untitled" },
                    color = tokens.text,
                    fontSize = tokens.titleSize,
                    lineHeight = tokens.titleLineHeight,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (data.pinned) {
                    Text("Pinned", color = tokens.acc, fontSize = tokens.eyebrowSize)
                }
            }
            if (data.body.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = data.body,
                    color = tokens.sub,
                    fontSize = tokens.bodySize,
                    lineHeight = tokens.bodyLineHeight,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!data.category.isNullOrBlank()) {
                    Text(
                        text = data.category,
                        color = tokens.acc,
                        fontSize = tokens.eyebrowSize,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                if (data.checklistTotal > 0) {
                    Text(
                        text = "${data.checklistDone}/${data.checklistTotal}",
                        color = tokens.sub,
                        fontSize = tokens.eyebrowSize
                    )
                    Spacer(Modifier.height(0.dp))
                }
            }
        }
    }
}
