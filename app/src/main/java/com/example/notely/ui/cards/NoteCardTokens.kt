package com.example.notely.ui.cards

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Every colour, corner, padding and type size the twelve card styles use. Components read from
 * here and never carry a hex value of their own, so a colour change is one line in one file.
 */
object NoteCardTokens {

    /** The app chrome the cards sit on, and the one accent used for selection and the FAB. */
    object Chrome {
        val lightBackground = Color(0xFFF4F3EF)
        val darkBackground = Color(0xFF0E0E11)
        val lightAccent = Color(0xFF534AB7)
        val darkAccent = Color(0xFFAFA9EC)
        val lightSurface = Color(0xFFFFFFFF)
        val darkSurface = Color(0xFF17171C)
        val lightDivider = Color(0xFFE3E1DA)
        val darkDivider = Color(0xFF2A2A31)
        val fabRadius = 18.dp
        val fabSize = 56.dp
        val gridGap = 12.dp
        val screenPadding = 16.dp
    }

    /** One set of colours for a style that comes in variants. */
    data class Palette(
        val fill: Color,
        val ink: Color,
        val secondary: Color,
        val chipFill: Color,
        val chipInk: Color,
        val border: Color? = null,
        val accent: Color = Color.Transparent
    )

    object BoldPastel {
        val radius = 28.dp
        val paddingTop = 18.dp
        val paddingSide = 18.dp
        val paddingBottom = 16.dp
        val iconCircle = 38.dp
        val iconSize = 20.dp
        val titleSize = 22.sp
        val bodySize = 14.sp
        val metaSize = 12.sp
        val chipRadius = 20.dp
        val chipPaddingH = 12.dp
        val chipPaddingV = 4.dp
        val titleTop = 14.dp
        val footerTop = 14.dp

        val variants = listOf(
            Palette(Color(0xFFFAC775), Color(0xFF412402), Color(0xFF633806), Color(0xFFFAEEDA), Color(0xFF633806)),
            Palette(Color(0xFFF0997B), Color(0xFF4A1B0C), Color(0xFF712B13), Color(0xFFFAECE7), Color(0xFF712B13)),
            Palette(Color(0xFF9FE1CB), Color(0xFF04342C), Color(0xFF085041), Color(0xFFE1F5EE), Color(0xFF085041)),
            Palette(Color(0xFFCECBF6), Color(0xFF26215C), Color(0xFF3C3489), Color(0xFFEEEDFE), Color(0xFF3C3489)),
            Palette(Color(0xFFB5D4F4), Color(0xFF042C53), Color(0xFF0C447C), Color(0xFFE6F1FB), Color(0xFF0C447C))
        )
    }

    object DarkLuxe {
        val fill = Color(0xFF14141A)
        val border = Color(0xFFB8954F)
        val eyebrow = Color(0xFFD4AF6A)
        val title = Color(0xFFF2EBDD)
        val body = Color(0xFFA9A397)
        val footer = Color(0xFFD4AF6A)
        val radius = 6.dp
        val paddingTop = 20.dp
        val paddingSide = 20.dp
        val paddingBottom = 16.dp
        val eyebrowSize = 11.sp
        val eyebrowSpacing = 2.sp
        val ruleWidth = 44.dp
        val ruleHeight = 1.dp
        val ruleTop = 10.dp
        val ruleBottom = 14.dp
        val titleSize = 24.sp
        val bodySize = 14.sp
        val metaSize = 12.sp
        val lockSize = 16.dp
    }

    object NeoBrutalist {
        val ink = Color(0xFF111111)
        val tagWhite = Color(0xFFFFFFFF)
        val tagPriority = Color(0xFFFF7AB6)
        val fills = listOf(
            Color(0xFFB8F26B),
            Color(0xFFFFE14D),
            Color(0xFF7FD8FF),
            Color(0xFFFF9E7A)
        )
        val radius = 4.dp
        val border = 2.5.dp
        val offset = 6.dp
        val padding = 16.dp
        val titleSize = 22.sp
        val bodySize = 14.sp
        val tagSize = 12.sp
        val tagBorder = 2.dp
        val tagPaddingH = 8.dp
        val tagPaddingV = 2.dp
    }

    object PaperNote {
        val radius = 2.dp
        val paddingTop = 26.dp
        val paddingSide = 18.dp
        val paddingBottom = 16.dp
        val rotation = 1.6f
        val tapeWidth = 68.dp
        val tapeHeight = 20.dp
        val tapeRotation = 3f
        val tapeOverlap = 9.dp
        val titleSize = 22.sp
        val bodySize = 16.sp
        val lineHeight = 28.sp
        val ruleThickness = 1.dp

        data class Sheet(val fill: Color, val ink: Color, val tape: Color, val rule: Color)
        val variants = listOf(
            Sheet(Color(0xFFFFF6B8), Color(0xFF4A3F0A), Color(0xFFF4A9C0), Color(0xFFE6D87A)),
            Sheet(Color(0xFFFBD3E0), Color(0xFF4A3F0A), Color(0xFF85B7EB), Color(0xFFE6D87A)),
            Sheet(Color(0xFFD8F3E4), Color(0xFF4A3F0A), Color(0xFFFAC775), Color(0xFFE6D87A))
        )
    }

    object Ticket {
        val stubFill = Color(0xFF0F6E56)
        val stubText = Color(0xFFE1F5EE)
        val bodyFill = Color(0xFFFFFFFF)
        val border = Color(0xFF9FE1CB)
        val divider = Color(0xFF5DCAA5)
        val eyebrow = Color(0xFF0F6E56)
        val title = Color(0xFF04342C)
        val body = Color(0xFF085041)
        val radius = 16.dp
        val stubWidth = 84.dp
        val borderWidth = 0.5.dp
        val dividerWidth = 2.dp
        val dash = 6.dp
        val notch = 14.dp
        val bodyPaddingH = 16.dp
        val bodyPaddingV = 14.dp
        val monthSize = 11.sp
        val daySize = 32.sp
        val weekdaySize = 11.sp
        val eyebrowSize = 11.sp
        val titleSize = 18.sp
        val bodySize = 13.sp
    }

    object Terminal {
        val fill = Color(0xFF0B1410)
        val barFill = Color(0xFF12221A)
        val dotRed = Color(0xFFF09595)
        val dotAmber = Color(0xFFFAC775)
        val dotGreen = Color(0xFF97C459)
        val filename = Color(0xFF5DCAA5)
        val body = Color(0xFFC0DD97)
        val command = Color(0xFF5DCAA5)
        val cursor = Color(0xFF97C459)
        val radius = 10.dp
        val dotSize = 9.dp
        val dotGap = 6.dp
        val barPaddingH = 12.dp
        val barPaddingV = 9.dp
        val bodyPadding = 14.dp
        val filenameSize = 11.sp
        val bodySize = 13.sp
    }

    object FrostedGlass {
        val glassFill = Color(0x38FFFFFF)
        val glassBorder = Color(0x73FFFFFF)
        val textPrimary = Color(0xFFFFFFFF)
        val textSecondary = Color(0xE6FFFFFF)
        val textTertiary = Color(0xD9FFFFFF)
        val circlePink = Color(0xFFD4537E)
        val circleBlue = Color(0xFF378ADD)
        val circleAmber = Color(0xFFEF9F27)
        val radius = 24.dp
        val glassRadius = 18.dp
        val paddingTop = 26.dp
        val paddingSide = 18.dp
        val glassPadding = 16.dp
        val eyebrowSize = 12.sp
        val iconSize = 18.dp
        val titleSize = 22.sp
        val bodySize = 14.sp
        val backdrops = listOf(
            Color(0xFF3C3489),
            Color(0xFF0C447C),
            Color(0xFF085041),
            Color(0xFF72243E)
        )
    }

    object Editorial {
        val fill = Color(0xFFF6EFE3)
        val ink = Color(0xFF2A1A17)
        val accent = Color(0xFF7A1F2B)
        val radius = 4.dp
        val topRule = 4.dp
        val paddingTop = 20.dp
        val paddingSide = 20.dp
        val paddingBottom = 16.dp
        val eyebrowSize = 11.sp
        val eyebrowSpacing = 1.5.sp
        val titleSize = 28.sp
        val hairline = 0.5.dp
        val bodySize = 15.sp
        val dropCapSize = 44.sp
        val metaSize = 12.sp
    }

    object AuroraDark {
        val fill = Color(0xFF0A0E1F)
        val ink = Color(0xFFE8ECFF)
        val body = Color(0xFFB9C0E6)
        val glowGreen = Color(0x591D9E75)
        val glowViolet = Color(0x667F77DD)
        val glowOrange = Color(0x4DD85A30)
        val chipBorder = Color(0xFF5DCAA5)
        val chipText = Color(0xFF9FE1CB)
        val track = Color(0xFF26305A)
        val progress = Color(0xFF5DCAA5)
        val radius = 22.dp
        val padding = 18.dp
        val chipRadius = 20.dp
        val chipPaddingH = 10.dp
        val chipPaddingV = 3.dp
        val chipSize = 11.sp
        val titleSize = 22.sp
        val titleTop = 36.dp
        val bodySize = 14.sp
        val barHeight = 4.dp
        val barTop = 14.dp
    }

    object SwissMinimal {
        val fill = Color(0xFFFFFFFF)
        val border = Color(0xFFD1D1D1)
        val numberRed = Color(0xFFE5231B)
        val numberBlue = Color(0xFF0C447C)
        val numberBlack = Color(0xFF111111)
        val ink = Color(0xFF111111)
        val meta = Color(0xFF444444)
        val eyebrow = Color(0xFF5E5E5E)
        val rule = Color(0xFF111111)
        val radius = 2.dp
        val borderWidth = 0.5.dp
        val padding = 16.dp
        val numberSize = 72.sp
        val eyebrowSize = 11.sp
        val eyebrowSpacing = 1.sp
        val titleSize = 18.sp
        val metaSize = 13.sp
        val ruleWidth = 1.dp
        val rulePadding = 14.dp
        val accents = listOf(numberRed, numberBlue, numberBlack)
    }

    object CoverCard {
        val fill = Color(0xFFFFFFFF)
        val radius = 20.dp
        val borderWidth = 0.5.dp
        val headerHeight = 96.dp
        val ringSize = 120.dp
        val ringBorder = 18.dp
        val circleSize = 70.dp
        val tileSize = 44.dp
        val tileRadius = 14.dp
        val iconSize = 24.dp
        val titleSize = 18.sp
        val metaSize = 13.sp

        data class Variant(
            val header: Color,
            val ring: Color,
            val circle: Color,
            val tile: Color,
            val title: Color,
            val meta: Color,
            val border: Color
        )

        val variants = listOf(
            Variant(Color(0xFFD4537E), Color(0xFFED93B1), Color(0xFF993556), Color(0xFFFBEAF0), Color(0xFF4B1528), Color(0xFF72243E), Color(0xFFF4C0D1)),
            Variant(Color(0xFF0F6E56), Color(0xFF5DCAA5), Color(0xFF085041), Color(0xFFE1F5EE), Color(0xFF04342C), Color(0xFF085041), Color(0xFF9FE1CB)),
            Variant(Color(0xFF534AB7), Color(0xFFAFA9EC), Color(0xFF3C3489), Color(0xFFEEEDFE), Color(0xFF26215C), Color(0xFF3C3489), Color(0xFFCECBF6)),
            Variant(Color(0xFFBA7517), Color(0xFFFAC775), Color(0xFF854F0B), Color(0xFFFAEEDA), Color(0xFF412402), Color(0xFF633806), Color(0xFFFAC775))
        )
    }

    object JewelTone {
        val radius = 16.dp
        val padding = 14.dp
        val minHeight = 110.dp
        val borderWidth = 1.dp
        val iconSize = 20.dp
        val titleSize = 15.sp
        val subtitleSize = 12.sp

        data class Gem(
            val id: String,
            val fill: Color,
            val border: Color,
            val text: Color,
            val icon: Color,
            val subtitle: Color
        )

        val gems = listOf(
            Gem("emerald", Color(0xFF04342C), Color(0xFF1D9E75), Color(0xFFE1F5EE), Color(0xFF5DCAA5), Color(0xFF9FE1CB)),
            Gem("sapphire", Color(0xFF042C53), Color(0xFF378ADD), Color(0xFFE6F1FB), Color(0xFF85B7EB), Color(0xFFB5D4F4)),
            Gem("amethyst", Color(0xFF26215C), Color(0xFF7F77DD), Color(0xFFEEEDFE), Color(0xFFAFA9EC), Color(0xFFCECBF6)),
            Gem("ruby", Color(0xFF501313), Color(0xFFE24B4A), Color(0xFFFCEBEB), Color(0xFFF09595), Color(0xFFF7C1C1))
        )
    }

    /** Type rules the spec fixes for every style. */
    object Type {
        val titleMaxLines = 2
        val bodyMaxLines = 3
        val bodyMaxLinesShort = 2
        val minTouchTarget = 48.dp
        val minBodySize = 12.sp
        val minMetaSize = 11.sp
    }
}

/** Deterministic pick so the same note always draws the same variant, never a random per frame. */
fun <T> pick(list: List<T>, seed: Int): T = list[Math.floorMod(seed, list.size)]

fun seedOf(id: String): Int = id.hashCode()
