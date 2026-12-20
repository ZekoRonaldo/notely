package com.example.notely.ui.styles.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.notely.ui.styles.NoteCardCallbacks
import com.example.notely.ui.styles.NoteCardData
import com.example.notely.ui.styles.StyleCard
import com.example.notely.ui.styles.StyleSurface
import com.example.notely.ui.styles.StyleTokens
import com.example.notely.ui.styles.cardClick
import com.example.notely.ui.styles.cardSemantics
import com.example.notely.ui.styles.readingMinutes

/** The two paper styles: a magazine page with a drop cap, and a book note with a spine. */

object EditorialMagazineCard : StyleCard {
    override val id = "editorial_magazine"

    @Composable
    override fun Render(
        data: NoteCardData,
        tokens: StyleTokens,
        callbacks: NoteCardCallbacks,
        modifier: Modifier
    ) {
        StyleSurface(tokens, modifier = modifier.cardSemantics(data).cardClick(callbacks)) {
            Column(Modifier.padding(horizontal = tokens.padH, vertical = tokens.padV)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = (data.category ?: "Note").uppercase(),
                        color = tokens.eyebrowColor,
                        fontSize = tokens.eyebrowSize,
                        letterSpacing = tokens.eyebrowSpacing,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "No. ${data.indexInCategory + 1}",
                        color = tokens.eyebrowColor,
                        fontSize = tokens.eyebrowSize,
                        letterSpacing = tokens.eyebrowSpacing
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = data.title.ifBlank { "Untitled note" },
                    color = tokens.text,
                    fontSize = tokens.titleSize,
                    lineHeight = tokens.titleLineHeight,
                    fontFamily = tokens.titleFont,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(0.5.dp)
                        .background(tokens.text.copy(alpha = 0.4f))
                )
                Spacer(Modifier.height(10.dp))
                if (data.locked) {
                    LockedRow(tokens)
                } else {
                    DropCapBody(data, tokens)
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "${readingMinutes(data.wordCount)} min read",
                    color = tokens.eyebrowColor,
                    fontSize = tokens.metaSize
                )
            }
        }
    }
}

/** The first letter as a 44sp capital beside the text, the way the spec's drop cap reads. */
@Composable
private fun DropCapBody(data: NoteCardData, tokens: StyleTokens) {
    val preview = data.preview.ifBlank { "No text yet" }
    Row {
        Text(
            text = preview.take(1).uppercase(),
            color = tokens.acc,
            fontSize = 44.sp,
            lineHeight = 44.sp,
            fontFamily = tokens.titleFont,
            modifier = Modifier.padding(end = 6.dp, top = 2.dp)
        )
        Text(
            text = preview.drop(1).trimStart(),
            color = tokens.sub,
            fontSize = tokens.bodySize,
            lineHeight = tokens.bodyLineHeight,
            fontFamily = tokens.bodyFont,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}

object BookReviewCard : StyleCard {
    override val id = "book_review"

    @Composable
    override fun Render(
        data: NoteCardData,
        tokens: StyleTokens,
        callbacks: NoteCardCallbacks,
        modifier: Modifier
    ) {
        StyleSurface(tokens, modifier = modifier.cardSemantics(data).cardClick(callbacks)) {
            Column(
                Modifier.padding(
                    start = tokens.padH + tokens.decoration.spineWidth,
                    end = tokens.padH,
                    top = tokens.padV,
                    bottom = tokens.padV
                )
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "BOOK NOTES",
                        color = tokens.eyebrowColor,
                        fontSize = tokens.eyebrowSize,
                        letterSpacing = tokens.eyebrowSpacing,
                        fontWeight = FontWeight.Medium
                    )
                    if (data.pinned) {
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = null,
                            tint = tokens.acc,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = data.title.ifBlank { "Untitled note" },
                    color = tokens.text,
                    fontSize = tokens.titleSize,
                    lineHeight = tokens.titleLineHeight,
                    fontFamily = tokens.titleFont,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                data.meta.author?.let { author ->
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = author,
                        color = tokens.sub,
                        fontSize = 14.sp,
                        fontFamily = tokens.titleFont,
                        fontStyle = FontStyle.Italic,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (data.meta.rating > 0) {
                    Spacer(Modifier.height(6.dp))
                    StarRow(data.meta.rating, tokens)
                }
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(0.5.dp)
                        .background(tokens.text.copy(alpha = 0.4f))
                )
                Spacer(Modifier.height(10.dp))
                if (data.locked) {
                    LockedRow(tokens)
                } else {
                    Text(
                        text = data.preview.ifBlank { "No notes yet" },
                        color = if (data.preview.isBlank()) tokens.hint else tokens.sub,
                        fontSize = tokens.bodySize,
                        lineHeight = tokens.bodyLineHeight,
                        fontFamily = tokens.bodyFont,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                data.meta.page?.let { page ->
                    Spacer(Modifier.height(8.dp))
                    Text(text = "p. $page", color = tokens.acc, fontSize = tokens.metaSize)
                }
            }
        }
    }
}

@Composable
fun StarRow(rating: Int, tokens: StyleTokens, size: Int = 16, gap: Int = 2) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        repeat(5) { index ->
            Icon(
                Icons.Filled.Star,
                contentDescription = null,
                tint = if (index < rating) tokens.accent2 else tokens.sub.copy(alpha = 0.35f),
                modifier = Modifier
                    .size(size.dp)
                    .padding(end = gap.dp)
            )
        }
    }
}

@Composable
private fun LockedRow(tokens: StyleTokens) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Filled.Lock,
            contentDescription = null,
            tint = tokens.sub,
            modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text("Locked note", color = tokens.sub, fontSize = tokens.bodySize)
    }
}
