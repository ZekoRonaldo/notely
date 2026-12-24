package com.example.notely.ui.styles.chromatic

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.notely.domain.NoteStyleId
import com.example.notely.ui.styles.NoteCardData
import com.example.notely.ui.theme.Chromatic
import com.example.notely.ui.theme.ChromaticSkin
import com.example.notely.ui.theme.Poppins
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * The five faces of a note in Chromatic Studio, drawn from the reference image: a warm cream
 * editorial card, a pink-and-coral featured card, a navy atmospheric card, a mint reminder card,
 * a navy technical card and the small white compact card.
 *
 * Which face a note gets is decided from the style it already resolved to and from how much text it
 * has. Nothing here changes a note: the style the note resolved to picks the family, so a note the
 * user gave a style to keeps that style's family, and the automatic mapping still decides for the
 * rest. The tint inside a family varies by note id, so a grid never reads as one repeated rectangle.
 */
enum class ChromaticPersonality { LIGHT, FEATURED, ATMOSPHERIC, TECHNICAL, COMPACT, REMINDER }

private val technicalStyles = setOf(NoteStyleId.TERMINAL.id, NoteStyleId.LOGCAT.id)
private val atmosphericStyles = setOf(
    NoteStyleId.AURORA_DARK.id,
    NoteStyleId.AURORA_RING.id,
    NoteStyleId.GLASS_VOICE.id,
    NoteStyleId.HABIT_STREAK.id
)
private val featuredStyles = setOf(NoteStyleId.EDITORIAL_MAGAZINE.id, NoteStyleId.BOOK_REVIEW.id, NoteStyleId.GLASS_DAWN.id)

/**
 * The face a note draws with. Presentation only.
 *
 * The note's own style decides the face, so a note keeps the identity it was given: Plain and
 * Frosted glass are the cream card, the editorial styles are the coral featured card, the aurora
 * and habit styles are the navy atmospheric card, the code styles are the navy technical card and
 * the ticket style is the mint reminder card. A label that says reminder wins over the style, so a
 * note he files under Reminders is a reminder card whatever style it carries. Only a note with
 * neither a label nor a style the app recognises falls back to the compact or cream card by length.
 */
fun chromaticPersonalityOf(data: NoteCardData): ChromaticPersonality {
    val text = data.tags.joinToString(" ").lowercase(Locale.getDefault())
    val labelledReminder = text.contains("remind") || text.contains("event") ||
        text.contains("تذكير") || text.contains("مواعيد") || text.contains("حدث")
    if (labelledReminder) return ChromaticPersonality.REMINDER

    // The code styles only read as code when the note says so: the app's automatic mapping hands
    // them out by hash, and a meeting note in a monospace card with a wifi glyph is nonsense.
    val labelledCode = text.contains("code") || text.contains("debug") || text.contains("log") ||
        text.contains("كود") || text.contains("سجلات")

    val style = NoteStyleId.fromId(data.styleId)
    val codeNote = labelledCode || (data.styleChosen && (style == NoteStyleId.TERMINAL || style == NoteStyleId.LOGCAT))
    val reminderNote = data.styleChosen && style == NoteStyleId.TICKET
    if (codeNote) return ChromaticPersonality.TECHNICAL
    if (reminderNote) return ChromaticPersonality.REMINDER

    return when (style) {
        NoteStyleId.TICKET -> ChromaticPersonality.FEATURED
        NoteStyleId.TERMINAL, NoteStyleId.LOGCAT -> ChromaticPersonality.LIGHT
        NoteStyleId.AURORA_DARK, NoteStyleId.AURORA_RING, NoteStyleId.HABIT_STREAK,
        NoteStyleId.GLASS_VOICE -> ChromaticPersonality.ATMOSPHERIC
        NoteStyleId.EDITORIAL_MAGAZINE, NoteStyleId.BOOK_REVIEW, NoteStyleId.GLASS_DAWN ->
            ChromaticPersonality.FEATURED
        NoteStyleId.FROSTED_GLASS -> ChromaticPersonality.COMPACT
        NoteStyleId.PLAIN, null ->
            if (data.preview.length < 90 && data.checklistTotal == 0) {
                ChromaticPersonality.COMPACT
            } else {
                ChromaticPersonality.LIGHT
            }
    }
}

/** The faces the reference draws across both columns. */
fun chromaticSpansFullWidth(data: NoteCardData): Boolean =
    chromaticPersonalityOf(data) == ChromaticPersonality.REMINDER

private fun tintOf(data: NoteCardData, count: Int): Int = Math.floorMod(data.id.hashCode(), count)

private fun cardTime(at: Long): String =
    SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(at))

private fun dayNumber(at: Long): String =
    SimpleDateFormat("dd", Locale.getDefault()).format(Date(at))

private fun monthName(at: Long): String =
    SimpleDateFormat("MMM", Locale.getDefault()).format(Date(at)).uppercase(Locale.getDefault())

private fun weekdayShort(at: Long): String =
    SimpleDateFormat("EEE", Locale.getDefault()).format(Date(at))

private fun readMinutes(words: Int): Int = maxOf(1, (words + 199) / 200)

/** One note, drawn in Chromatic Studio. */
@Composable
fun ChromaticNoteCard(
    data: NoteCardData,
    skin: ChromaticSkin,
    modifier: Modifier = Modifier,
    onOpen: () -> Unit,
    onLongClick: () -> Unit
) {
    val personality = chromaticPersonalityOf(data)
    val shape = RoundedCornerShape(if (personality == ChromaticPersonality.COMPACT) 24.dp else 28.dp)
    Box(
        modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (skin.dark) 8.dp else 16.dp,
                shape = shape,
                ambientColor = skin.shadow,
                spotColor = skin.shadow
            )
            .clip(shape)
            .combinedClickable(onClick = onOpen, onLongClick = onLongClick)
            .semantics { contentDescription = data.title.ifBlank { "Untitled note" } }
    ) {
        when (personality) {
            ChromaticPersonality.REMINDER -> ReminderFace(data, skin, shape)
            ChromaticPersonality.TECHNICAL -> TechnicalFace(data, skin, shape)
            ChromaticPersonality.ATMOSPHERIC -> AtmosphericFace(data, skin, shape)
            ChromaticPersonality.FEATURED -> FeaturedFace(data, skin, shape)
            ChromaticPersonality.COMPACT -> CompactFace(data, skin, shape)
            ChromaticPersonality.LIGHT -> LightFace(data, skin, shape)
        }
    }
}

/* ------------------------------------------------------------------ pieces */

@Composable
private fun SmallChip(text: String, fill: Color, ink: Color) {
    // The locale comes from the composition, not from Locale.getDefault(), so the chip re-reads it
    // when the device language changes.
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    Box(
        Modifier
            .background(fill, RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text.uppercase(locale),
            fontFamily = Poppins,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            letterSpacing = 0.6.sp,
            color = ink
        )
    }
}

@Composable
private fun CardTitle(text: String, ink: Color, size: Int = 17, maxLines: Int = 2) {
    Text(
        text = text.ifBlank { "Untitled note" },
        fontFamily = Poppins,
        fontWeight = FontWeight.Bold,
        fontSize = size.sp,
        lineHeight = (size + 6).sp,
        color = ink,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun CardPreview(text: String, ink: Color, maxLines: Int = 3) {
    if (text.isBlank()) return
    Text(
        text = text,
        fontFamily = Poppins,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        color = ink,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

/** The top row the reference repeats: a small chip on the left, the number and the menu on the right. */
@Composable
private fun CardTopRow(data: NoteCardData, chipFill: Color, chipInk: Color, ink: Color) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        SmallChip(data.category ?: "Note", chipFill, chipInk)
        Spacer(Modifier.weight(1f))
        Text(
            text = "No. ${data.position + 1}",
            fontFamily = Poppins,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.sp,
            color = ink.copy(alpha = 0.7f)
        )
        Spacer(Modifier.width(6.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            repeat(3) {
                Box(Modifier.size(2.5.dp).background(ink.copy(alpha = 0.55f), CircleShape))
            }
        }
    }
}

@Composable
private fun ReadFooter(minutes: Int, ink: Color, accent: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        BookmarkGlyph(accent, Modifier.size(11.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = "$minutes min read",
            fontFamily = Poppins,
            fontWeight = FontWeight.Medium,
            fontSize = 10.5.sp,
            color = ink.copy(alpha = 0.75f)
        )
    }
}

@Composable
private fun BookmarkGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val p = Path().apply {
            moveTo(0f, 0f)
            lineTo(w, 0f)
            lineTo(w, h)
            lineTo(w / 2f, h * 0.66f)
            lineTo(0f, h)
            close()
        }
        drawPath(p, color)
    }
}

/* ------------------------------------------------------------------ A: warm cream editorial */

private val creamPairs = listOf(
    Pair(Color(0xFFFFF6E6), Color(0xFFFFE7C4)),
    Pair(Color(0xFFFFF4EC), Color(0xFFFFE2D0)),
    Pair(Color(0xFFFDF6E3), Color(0xFFFFEFC9))
)

@Composable
private fun LightFace(data: NoteCardData, skin: ChromaticSkin, shape: RoundedCornerShape) {
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    val pair = creamPairs[tintOf(data, creamPairs.size)]
    val top = if (skin.dark) Color(0xFF2A2440) else pair.first
    val bottom = if (skin.dark) Color(0xFF1E1936) else pair.second
    val ink = if (skin.dark) skin.ink else Color(0xFF20182F)
    val coral = Chromatic.Coral
    Box(
        Modifier
            .background(Brush.linearGradient(listOf(top, bottom)), shape)
            .border(1.dp, if (skin.dark) skin.glassBorder else Color(0xFFF3E3C8), shape)
    ) {
        // The warm corner wash the reference gives the bottom right of a cream card.
        Box(
            Modifier
                .fillMaxWidth()
                .height(90.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(Chromatic.Orange.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(260f, 90f),
                        radius = 260f
                    )
                )
        )
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            CardTopRow(data, chipFill = coral, chipInk = Color.White, ink = ink)
            CardTitle(data.title, ink)
            Row(verticalAlignment = Alignment.Top) {
                // The big coloured initial the reference sets beside the body.
                Text(
                    text = (data.title.ifBlank { data.preview }).take(1).uppercase(locale),
                    fontFamily = Poppins,
                    fontWeight = FontWeight.Bold,
                    fontSize = 30.sp,
                    lineHeight = 32.sp,
                    color = coral
                )
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) {
                    CardPreview(data.preview, ink.copy(alpha = 0.82f), maxLines = 3)
                }
            }
            ReadFooter(readMinutes(data.wordCount), ink, coral)
        }
    }
}

/* ------------------------------------------------------------------ B: pink to coral featured */

private val featuredPairs = listOf(
    Pair(Color(0xFFFFE7EE), Color(0xFFFFB9AE)),
    Pair(Color(0xFFFFEDF2), Color(0xFFFFC7B8)),
    Pair(Color(0xFFFFE9E2), Color(0xFFFFB7B0))
)

@Composable
private fun FeaturedFace(data: NoteCardData, skin: ChromaticSkin, shape: RoundedCornerShape) {
    val pair = featuredPairs[tintOf(data, featuredPairs.size)]
    // The dark featured card is its own design: deep plum glass with a coral light, not a dimmed
    // version of the pale card.
    val top = if (skin.dark) Color(0xFF43203F) else pair.first
    val bottom = if (skin.dark) Color(0xFF2B1430) else pair.second
    val ink = if (skin.dark) Color(0xFFFFF1F6) else Color(0xFF3B1A25)
    val coral = if (skin.dark) Color(0xFFFF8A93) else Chromatic.Coral
    Box(
        Modifier
            .background(Brush.linearGradient(listOf(top, bottom)), shape)
            .border(1.dp, if (skin.dark) Color(0xFF6B3358) else Color(0xFFFFC2B4), shape)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(80.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            (if (skin.dark) Chromatic.Coral else Chromatic.Gold).copy(alpha = if (skin.dark) 0.34f else 0.30f),
                            Color.Transparent
                        ),
                        center = Offset(60f, 10f),
                        radius = 200f
                    )
                )
        )
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            CardTopRow(data, chipFill = coral, chipInk = Color.White, ink = ink)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    CardTitle(data.title, ink)
                }
                Spacer(Modifier.width(8.dp))
                SparkleGlyph(Chromatic.Gold, Modifier.size(20.dp))
            }
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    text = (data.preview.filter { it.isLetterOrDigit() }.take(1)).ifBlank { "0" },
                    fontFamily = Poppins,
                    fontWeight = FontWeight.Bold,
                    fontSize = 28.sp,
                    lineHeight = 30.sp,
                    color = coral
                )
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f)) {
                    CardPreview(data.preview, ink.copy(alpha = 0.84f), maxLines = 3)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                ReadFooter(readMinutes(data.wordCount), ink, coral)
                Spacer(Modifier.weight(1f))
                RobotGlyph(coral.copy(alpha = 0.9f), Modifier.size(26.dp))
            }
        }
    }
}

/* ------------------------------------------------------------------ C: navy atmospheric */

@Composable
private fun AtmosphericFace(data: NoteCardData, skin: ChromaticSkin, shape: RoundedCornerShape) {
    val top = Color(0xFF241F5C)
    val bottom = Color(0xFF0E1030)
    Box(
        Modifier
            .background(Brush.verticalGradient(listOf(top, bottom)), shape)
            .border(1.dp, Color.White.copy(alpha = 0.12f), shape)
    ) {
        // The moon and the ridge line the reference puts behind the title.
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(120.dp)
        ) {
            drawMoonAndRidge()
        }
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CardTitle(data.title, Color(0xFFF8F6FF), size = 18, maxLines = 2)
            Row(verticalAlignment = Alignment.CenterVertically) {
                ClockGlyph(Chromatic.Gold, Modifier.size(12.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${data.checklistDone} days",
                    fontFamily = Poppins,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    color = Chromatic.Gold
                )
            }
            Spacer(Modifier.height(46.dp))
            WeekStrip(ringed = Math.floorMod(data.dayOfMonth, 7))
        }
    }
}

/** Seven weekday circles, the one the note is on ringed in gold, as the reference draws them. */
@Composable
private fun WeekStrip(ringed: Int) {
    val letters = listOf("M", "T", "W", "T", "F", "S", "S")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        letters.forEachIndexed { index, letter ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    letter,
                    fontFamily = Poppins,
                    fontWeight = FontWeight.Medium,
                    fontSize = 9.sp,
                    color = Color(0xFFB9B3E6)
                )
                Spacer(Modifier.height(5.dp))
                Box(
                    Modifier
                        .size(20.dp)
                        .background(Color.White.copy(alpha = 0.10f), CircleShape)
                        .then(
                            if (index == ringed) Modifier.border(1.5.dp, Chromatic.Gold, CircleShape)
                            else Modifier
                        )
                )
            }
        }
    }
}

private fun DrawScope.drawMoonAndRidge() {
    // Sky glow.
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Chromatic.ElectricViolet.copy(alpha = 0.55f), Color.Transparent),
            center = Offset(size.width * 0.25f, size.height * 0.35f),
            radius = size.width * 0.6f
        ),
        radius = size.width * 0.6f,
        center = Offset(size.width * 0.25f, size.height * 0.35f)
    )
    // Moon: a filled disc with a second disc of sky punched out of it.
    val moonCenter = Offset(size.width * 0.78f, size.height * 0.30f)
    drawCircle(Chromatic.Gold.copy(alpha = 0.95f), radius = 13.dp.toPx(), center = moonCenter)
    drawCircle(Color(0xFF1A1745), radius = 10.dp.toPx(), center = moonCenter + Offset(5.dp.toPx(), -3.dp.toPx()))
    // Two ridges, the far one lighter.
    val far = Path().apply {
        moveTo(0f, size.height)
        lineTo(size.width * 0.18f, size.height * 0.55f)
        lineTo(size.width * 0.38f, size.height * 0.80f)
        lineTo(size.width * 0.55f, size.height * 0.48f)
        lineTo(size.width * 0.78f, size.height * 0.86f)
        lineTo(size.width, size.height * 0.62f)
        lineTo(size.width, size.height)
        close()
    }
    drawPath(far, Color(0xFF2B2A6B).copy(alpha = 0.85f))
    val near = Path().apply {
        moveTo(0f, size.height)
        lineTo(size.width * 0.10f, size.height * 0.78f)
        lineTo(size.width * 0.30f, size.height * 0.95f)
        lineTo(size.width * 0.48f, size.height * 0.72f)
        lineTo(size.width * 0.68f, size.height * 0.96f)
        lineTo(size.width * 0.88f, size.height * 0.78f)
        lineTo(size.width, size.height * 0.92f)
        lineTo(size.width, size.height)
        close()
    }
    drawPath(near, Color(0xFF151341))
}

/* ------------------------------------------------------------------ D: navy technical */

@Composable
private fun TechnicalFace(data: NoteCardData, skin: ChromaticSkin, shape: RoundedCornerShape) {
    Box(
        Modifier
            .background(Brush.verticalGradient(listOf(Color(0xFF211C5A), Color(0xFF0D0F2B))), shape)
            .border(1.dp, Color.White.copy(alpha = 0.12f), shape)
    ) {
        Canvas(Modifier.fillMaxWidth().height(60.dp)) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Chromatic.ElectricViolet.copy(alpha = 0.5f), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.2f),
                    radius = size.width * 0.5f
                ),
                radius = size.width * 0.5f,
                center = Offset(size.width * 0.85f, size.height * 0.2f)
            )
        }
        Row(Modifier.padding(15.dp), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SmallChip(
                        (data.category ?: "KEY").take(3),
                        fill = Chromatic.ElectricViolet,
                        ink = Color.White
                    )
                }
                CardTitle(data.title, Color(0xFFF8F6FF), size = 18)
                Text(
                    text = data.preview,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    color = Color(0xFFD6D1F5),
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(10.dp))
            WifiGlyph(Chromatic.Cyan, Modifier.size(26.dp))
        }
    }
}

/* ------------------------------------------------------------------ E: mint reminder */

@Composable
private fun ReminderFace(data: NoteCardData, skin: ChromaticSkin, shape: RoundedCornerShape) {
    val top = if (skin.dark) Color(0xFF12312A) else Color(0xFFEAFBF4)
    val bottom = if (skin.dark) Color(0xFF0C221C) else Color(0xFFD2F5E7)
    val ink = if (skin.dark) Color(0xFFE9FFF8) else Color(0xFF0A3529)
    val deepGreen = if (skin.dark) Color(0xFF0B7C5C) else Color(0xFF046B4E)
    val mint = if (skin.dark) Color(0xFF35D3A5) else Chromatic.Emerald
    Box(
        Modifier
            .background(Brush.horizontalGradient(listOf(top, bottom)), shape)
            .border(1.dp, if (skin.dark) Color(0xFF1E4E40) else Color(0xFFB7ECDA), shape)
    ) {
        Row {
            // The date block: the loudest element on a reminder card.
            Column(
                Modifier
                    .background(deepGreen)
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    monthName(data.updatedAt),
                    fontFamily = Poppins,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    letterSpacing = 1.sp,
                    color = Color.White.copy(alpha = 0.85f)
                )
                Text(
                    dayNumber(data.updatedAt),
                    fontFamily = Poppins,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    lineHeight = 26.sp,
                    color = Color.White
                )
                Text(
                    weekdayShort(data.updatedAt),
                    fontFamily = Poppins,
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.sp,
                    color = Color.White.copy(alpha = 0.85f)
                )
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier
                        .size(20.dp)
                        .background(Color.White.copy(alpha = 0.18f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    BellGlyph(Color.White, Modifier.size(11.dp))
                }
            }
            Column(
                Modifier
                    .weight(1f)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .background(Color.White.copy(alpha = if (skin.dark) 0.18f else 0.9f), RoundedCornerShape(50))
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ClockGlyph(mint, Modifier.size(10.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                "REMINDER • " + cardTime(data.updatedAt),
                                fontFamily = Poppins,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.5.sp,
                                letterSpacing = 0.5.sp,
                                color = if (skin.dark) Color(0xFF8FF0CE) else deepGreen
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    CalendarGlyph(mint, Modifier.size(34.dp))
                }
                CardTitle(data.title, ink, size = 17)
                CardPreview(data.preview, ink.copy(alpha = 0.78f), maxLines = 2)
            }
        }
    }
}

/* ------------------------------------------------------------------ F: compact white */

@Composable
private fun CompactFace(data: NoteCardData, skin: ChromaticSkin, shape: RoundedCornerShape) {
    val top = if (skin.dark) skin.glassStrong else Color(0xFFFFFFFF)
    val bottom = if (skin.dark) Color(0xFF1A1738) else Color(0xFFF8F5FF)
    Box(
        Modifier
            .background(Brush.linearGradient(listOf(top, bottom)), shape)
            .border(1.dp, if (skin.dark) skin.glassBorder else Color(0xFFEDE7FF), shape)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = data.title.ifBlank { "Untitled" },
                    fontFamily = Poppins,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = skin.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                // The small tinted glyph the reference puts in a compact card's corner.
                Box(
                    Modifier
                        .size(18.dp)
                        .background(skin.accent.copy(alpha = 0.14f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    GlobeGlyph(skin.accent, Modifier.size(11.dp))
                }
            }
            CardPreview(data.preview, skin.inkSoft, maxLines = 3)
        }
    }
}

/* ------------------------------------------------------------------ glyphs, drawn not imported */

@Composable
private fun ClockGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawCircle(color, radius = size.minDimension / 2f, style = androidx.compose.ui.graphics.drawscope.Stroke(width = size.minDimension * 0.14f))
        drawLine(color, Offset(size.width * 0.5f, size.height * 0.5f), Offset(size.width * 0.5f, size.height * 0.26f), strokeWidth = size.minDimension * 0.14f)
        drawLine(color, Offset(size.width * 0.5f, size.height * 0.5f), Offset(size.width * 0.7f, size.height * 0.58f), strokeWidth = size.minDimension * 0.14f)
    }
}

@Composable
private fun BellGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val p = Path().apply {
            moveTo(size.width * 0.15f, size.height * 0.72f)
            lineTo(size.width * 0.85f, size.height * 0.72f)
            lineTo(size.width * 0.72f, size.height * 0.55f)
            lineTo(size.width * 0.72f, size.height * 0.35f)
            cubicTo(size.width * 0.72f, size.height * 0.10f, size.width * 0.28f, size.height * 0.10f, size.width * 0.28f, size.height * 0.35f)
            lineTo(size.width * 0.28f, size.height * 0.55f)
            close()
        }
        drawPath(p, color)
        drawCircle(color, radius = size.width * 0.09f, center = Offset(size.width * 0.5f, size.height * 0.85f))
    }
}

@Composable
private fun WifiGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = size.minDimension * 0.11f
        listOf(0.95f, 0.68f, 0.42f).forEach { factor ->
            drawArc(
                color = color,
                startAngle = 215f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(size.width * (1f - factor) / 2f, size.height * (1f - factor) / 2f + size.height * 0.12f),
                size = Size(size.width * factor, size.height * factor),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            )
        }
        drawCircle(color, radius = size.width * 0.07f, center = Offset(size.width * 0.5f, size.height * 0.86f))
    }
}

@Composable
private fun CalendarGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val body = androidx.compose.ui.geometry.Rect(w * 0.12f, h * 0.22f, w * 0.88f, h * 0.9f)
        drawRoundRect(
            color = color.copy(alpha = 0.22f),
            topLeft = body.topLeft,
            size = Size(body.width, body.height),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.12f)
        )
        drawRoundRect(
            color = color,
            topLeft = body.topLeft,
            size = Size(body.width, body.height * 0.26f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.12f)
        )
        repeat(2) { column ->
            repeat(2) { row ->
                drawRoundRect(
                    color = color.copy(alpha = 0.7f),
                    topLeft = Offset(w * (0.26f + column * 0.28f), h * (0.58f + row * 0.16f)),
                    size = Size(w * 0.16f, h * 0.08f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.02f)
                )
            }
        }
    }
}

@Composable
private fun SparkleGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val p = Path().apply {
            moveTo(cx, 0f)
            quadraticBezierTo(cx, cy, size.width, cy)
            quadraticBezierTo(cx, cy, cx, size.height)
            quadraticBezierTo(cx, cy, 0f, cy)
            quadraticBezierTo(cx, cy, cx, 0f)
            close()
        }
        drawPath(p, color)
    }
}

@Composable
private fun RobotGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = color.copy(alpha = 0.35f),
            topLeft = Offset(w * 0.14f, h * 0.24f),
            size = Size(w * 0.72f, h * 0.6f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.2f)
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.14f, h * 0.24f),
            size = Size(w * 0.72f, h * 0.6f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.2f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = w * 0.07f)
        )
        drawCircle(Color.White, radius = w * 0.09f, center = Offset(w * 0.36f, h * 0.52f))
        drawCircle(Color.White, radius = w * 0.09f, center = Offset(w * 0.64f, h * 0.52f))
        drawLine(color, Offset(w * 0.5f, h * 0.24f), Offset(w * 0.5f, h * 0.08f), strokeWidth = w * 0.07f)
        drawCircle(color, radius = w * 0.06f, center = Offset(w * 0.5f, h * 0.06f))
    }
}

@Composable
private fun GlobeGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val r = size.minDimension / 2f
        drawCircle(color, radius = r, style = androidx.compose.ui.graphics.drawscope.Stroke(width = r * 0.18f))
        drawLine(color, Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), strokeWidth = r * 0.16f)
        drawOval(
            color = color,
            topLeft = Offset(size.width * 0.28f, 0f),
            size = Size(size.width * 0.44f, size.height),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = r * 0.16f)
        )
    }
}
