package com.example.notely.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * A whole-app look: the colours behind and around the notes, the accent, the type and the corner
 * radius. It is separate from a note style, which paints the note itself, so a look can change the
 * app without touching a single style.
 *
 * These exist so a look can be shown as a real screen and chosen before anything is built on it.
 * [CLASSIC] is what ships today; the other two are candidates.
 */
enum class ThemeLook(val label: String) {
    CLASSIC("Classic"),
    PAPER("Paper and ink"),
    INK("Ink blue"),
    CLAY("Soft clay")
}

/** The colours one look uses, in light and in dark. */
data class LookColors(
    val lightBackground: Color,
    val lightSurface: Color,
    val lightAccent: Color,
    val lightSecondary: Color,
    val lightInk: Color,
    val darkBackground: Color,
    val darkSurface: Color,
    val darkAccent: Color,
    val darkSecondary: Color,
    val darkInk: Color
)

fun ThemeLook.colors(): LookColors = when (this) {
    ThemeLook.CLASSIC -> LookColors(
        lightBackground = Color(0xFFF4F3EF),
        lightSurface = Color(0xFFFFFFFF),
        lightAccent = Color(0xFF534AB7),
        lightSecondary = Color(0xFF6B5FBF),
        lightInk = Color(0xFF1B1B1B),
        darkBackground = Color(0xFF0E0E11),
        darkSurface = Color(0xFF1B1B21),
        darkAccent = Color(0xFFAFA9EC),
        darkSecondary = Color(0xFFCECBF6),
        darkInk = Color(0xFFECECEC)
    )
    ThemeLook.PAPER -> LookColors(
        // Warm cream, black ink, one deep green. Square corners, serif titles, hairline rules.
        lightBackground = Color(0xFFF7F1E4),
        lightSurface = Color(0xFFFDFAF2),
        lightAccent = Color(0xFF2F5D45),
        lightSecondary = Color(0xFF7A6A4F),
        lightInk = Color(0xFF161513),
        darkBackground = Color(0xFF15140F),
        darkSurface = Color(0xFF201E17),
        darkAccent = Color(0xFF9CC7A9),
        darkSecondary = Color(0xFFC9BC9C),
        darkInk = Color(0xFFF0EADC)
    )
    ThemeLook.INK -> LookColors(
        // Cool white, navy accent, a second blue for links and counts. Tight corners, medium sans.
        lightBackground = Color(0xFFF2F5F9),
        lightSurface = Color(0xFFFFFFFF),
        lightAccent = Color(0xFF1F4E8C),
        lightSecondary = Color(0xFF4C7BB5),
        lightInk = Color(0xFF10161F),
        darkBackground = Color(0xFF0B1018),
        darkSurface = Color(0xFF141C28),
        darkAccent = Color(0xFF8FB4E8),
        darkSecondary = Color(0xFFB9CFEC),
        darkInk = Color(0xFFE8EEF7)
    )
    ThemeLook.CLAY -> LookColors(
        // Blush sand, terracotta, generous rounding and a light hand on type.
        lightBackground = Color(0xFFFBF0EA),
        lightSurface = Color(0xFFFFF8F4),
        lightAccent = Color(0xFFA4553A),
        lightSecondary = Color(0xFF8A6A5C),
        lightInk = Color(0xFF211814),
        darkBackground = Color(0xFF171110),
        darkSurface = Color(0xFF231917),
        darkAccent = Color(0xFFE0A184),
        darkSecondary = Color(0xFFD3B6A8),
        darkInk = Color(0xFFF6EAE3)
    )
}

/** The type one look uses. Every look keeps Poppins, because it is bundled and nothing is fetched. */
fun ThemeLook.typography(): Typography = when (this) {
    ThemeLook.CLASSIC -> NotelyTypography
    ThemeLook.PAPER -> NotelyTypography.copy(
        headlineLarge = serif(34, FontWeight.Normal, 42),
        headlineMedium = serif(28, FontWeight.Normal, 36),
        headlineSmall = serif(23, FontWeight.Normal, 31),
        titleLarge = serif(21, FontWeight.Medium, 29),
        titleMedium = NotelyTypography.titleMedium.copy(fontWeight = FontWeight.Medium),
        bodyLarge = NotelyTypography.bodyLarge.copy(fontSize = 16.sp, lineHeight = 26.sp)
    )
    ThemeLook.INK -> NotelyTypography.copy(
        headlineLarge = NotelyTypography.headlineLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 30.sp),
        headlineMedium = NotelyTypography.headlineMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 25.sp),
        headlineSmall = NotelyTypography.headlineSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 21.sp),
        titleMedium = NotelyTypography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
    )
    ThemeLook.CLAY -> NotelyTypography.copy(
        headlineLarge = NotelyTypography.headlineLarge.copy(fontWeight = FontWeight.Medium, fontSize = 31.sp),
        headlineMedium = NotelyTypography.headlineMedium.copy(fontWeight = FontWeight.Medium),
        headlineSmall = NotelyTypography.headlineSmall.copy(fontWeight = FontWeight.Medium),
        titleLarge = NotelyTypography.titleLarge.copy(fontWeight = FontWeight.Medium)
    )
}

/** The corner radius a look gives its surfaces, in dp. */
fun ThemeLook.cornerDp(): Int = when (this) {
    ThemeLook.CLASSIC -> 16
    ThemeLook.PAPER -> 4
    ThemeLook.INK -> 10
    ThemeLook.CLAY -> 24
}

private fun serif(size: Int, weight: FontWeight, lineHeight: Int): TextStyle = TextStyle(
    fontFamily = FontFamily.Serif,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp
)
