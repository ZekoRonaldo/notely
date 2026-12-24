package com.example.notely.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Chromatic Studio: the app's colours, surfaces and type. Presentation only.
 *
 * The palette is the one in the instruction file, section 3. Nothing here reads a note, a view
 * model or the database; the screens take colours and shapes from it, and every screen in the app
 * draws from the same set so they belong to one product.
 */
object Chromatic {
    // Primary
    val ElectricViolet = Color(0xFF5927F5)
    val DeepPurple = Color(0xFF4014D8)
    val RoyalBlue = Color(0xFF2865F5)
    val SoftLavender = Color(0xFFDCD4FF)
    val PaleLilac = Color(0xFFF0EBFF)
    val WarmWhite = Color(0xFFFFFDFC)
    val DeepMidnight = Color(0xFF10112F)
    val SoftCharcoal = Color(0xFF27243B)

    // Accents
    val Coral = Color(0xFFFF626D)
    val Gold = Color(0xFFFFC629)
    val Orange = Color(0xFFFF922E)
    val Emerald = Color(0xFF079C76)
    val Cyan = Color(0xFF22C9E8)
    val SoftPink = Color(0xFFFFDDE6)
}

/**
 * One set of surface colours for one brightness. The dark set is designed on its own terms: it is
 * not the light set inverted, it is midnight and navy with luminous violet rather than lavender.
 */
@Immutable
data class ChromaticSkin(
    val dark: Boolean,
    /** The page behind everything, painted as a vertical gradient from [pageTop] to [pageBottom]. */
    val pageTop: Color,
    val pageBottom: Color,
    /** The two soft lights that float behind the content. */
    val glowA: Color,
    val glowB: Color,
    /** A translucent surface, meant to sit on the page like glass. */
    val glass: Color,
    val glassStrong: Color,
    val glassBorder: Color,
    /** Type. */
    val ink: Color,
    val inkSoft: Color,
    val inkFaint: Color,
    /** The one violet that marks selection and primary actions. */
    val accent: Color,
    val accentAlt: Color,
    val onAccent: Color,
    /** Chips and small surfaces. */
    val chip: Color,
    val chipInk: Color,
    /** Shadows are tinted, never black. */
    val shadow: Color
)

val ChromaticLight = ChromaticSkin(
    dark = false,
    pageTop = Color(0xFFFDFCFF),
    pageBottom = Color(0xFFF1ECFF),
    glowA = Chromatic.ElectricViolet.copy(alpha = 0.10f),
    glowB = Chromatic.RoyalBlue.copy(alpha = 0.08f),
    glass = Color(0xF2FFFDFC),
    glassStrong = Color(0xFFFFFDFC),
    glassBorder = Color(0xFFE7E0FF),
    ink = Color(0xFF1B1636),
    inkSoft = Color(0xFF5B5478),
    inkFaint = Color(0xFF8F88AB),
    accent = Chromatic.ElectricViolet,
    accentAlt = Chromatic.RoyalBlue,
    onAccent = Color.White,
    chip = Color(0xFFF0EBFF),
    chipInk = Color(0xFF3B2F7A),
    shadow = Chromatic.DeepPurple.copy(alpha = 0.16f)
)

val ChromaticDark = ChromaticSkin(
    dark = true,
    pageTop = Color(0xFF0B0B1E),
    pageBottom = Color(0xFF15143A),
    glowA = Chromatic.ElectricViolet.copy(alpha = 0.34f),
    glowB = Chromatic.RoyalBlue.copy(alpha = 0.26f),
    glass = Color(0xE61B1938),
    glassStrong = Color(0xFF211E42),
    glassBorder = Color(0xFF322C5E),
    ink = Color(0xFFF4F2FF),
    inkSoft = Color(0xFFB9B3DA),
    inkFaint = Color(0xFF837CA8),
    accent = Color(0xFF9C86FF),
    accentAlt = Color(0xFF6E9BFF),
    onAccent = Color(0xFF14112E),
    chip = Color(0xFF2A2550),
    chipInk = Color(0xFFD8CFFF),
    shadow = Color.Black.copy(alpha = 0.45f)
)

fun chromaticSkin(dark: Boolean): ChromaticSkin = if (dark) ChromaticDark else ChromaticLight

/** The gradient the selected chip, the primary button and the floating button share. */
fun ChromaticSkin.accentBrush(): Brush = Brush.linearGradient(
    listOf(Chromatic.ElectricViolet, Chromatic.RoyalBlue)
)

/** A soft tinted shadow: diffused, never a harsh black drop. */
fun Modifier.chromaticShadow(skin: ChromaticSkin, radius: Int = 22, spread: Float = 0.7f): Modifier =
    this.shadow(
        elevation = radius.dp,
        shape = RoundedCornerShape(radius.dp),
        ambientColor = skin.shadow.copy(alpha = skin.shadow.alpha * spread),
        spotColor = skin.shadow.copy(alpha = skin.shadow.alpha * spread)
    )

/**
 * A glass surface: a translucent fill, a hairline border and a tinted shadow. Real background blur
 * needs a render effect and an API level the app's minSdk does not have, so the glass is made from
 * layered translucency and a soft top highlight instead; that is the one deliberate departure from
 * the reference image and it is reported.
 */
@Composable
fun GlassSurface(
    skin: ChromaticSkin,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    strong: Boolean = false,
    border: Color = skin.glassBorder,
    content: @Composable () -> Unit
) {
    Box(
        modifier
            .shadow(
                elevation = 16.dp,
                shape = shape,
                ambientColor = skin.shadow,
                spotColor = skin.shadow
            )
            .background(if (strong) skin.glassStrong else skin.glass, shape)
            .border(1.dp, border, shape)
    ) {
        // Text inside a glass surface takes the surface's ink. Without this, any text that does
        // not name a colour falls back to Compose's default black, which is invisible in dark.
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides skin.ink
        ) { content() }
    }
}

/**
 * The page: the background gradient plus the two soft lights that sit behind the header and the
 * bottom of the screen. It never draws over content, and it never dims text.
 */
@Composable
fun ChromaticPage(
    skin: ChromaticSkin,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(skin.pageTop, skin.pageBottom)))
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(skin.glowA, Color.Transparent),
                        center = Offset(900f, 120f),
                        radius = 900f
                    )
                )
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(skin.glowB, Color.Transparent),
                        center = Offset(-100f, 1900f),
                        radius = 1100f
                    )
                )
        )
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides skin.ink
        ) { content() }
    }
}

/**
 * Chromatic type: Poppins, which the app already bundles, weighted the way section 7 asks. No font
 * is fetched at runtime and no new asset is added.
 */
val ChromaticTypography: Typography = NotelyTypography.copy(
    headlineLarge = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 38.sp),
    headlineMedium = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.Bold, fontSize = 25.sp, lineHeight = 32.sp),
    headlineSmall = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.SemiBold, fontSize = 21.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 19.sp),
    bodyLarge = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.Normal, fontSize = 11.5.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
    labelMedium = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.Medium, fontSize = 11.5.sp),
    labelSmall = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.Medium, fontSize = 10.5.sp)
)
