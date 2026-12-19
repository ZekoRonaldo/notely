package com.example.notely.domain

/**
 * How a note is drawn, separate from its colour. The ordinal is what the database stores, so
 * new styles must be appended, never inserted.
 */
enum class NoteStyle(val label: String, val blurb: String) {
    CLASSIC("Classic", "Raised card with a soft shadow"),
    PAPER("Paper", "Full width sheet with a margin rule"),
    OUTLINE("Outline", "Border only, no fill"),
    FILLED("Filled", "Colour fills the whole tile"),
    MINIMAL("Minimal", "Text on the page, colour dot");

    companion object {
        fun fromIndex(index: Int): NoteStyle = entries.getOrElse(index) { CLASSIC }
    }
}

/**
 * The colours one note card actually draws with, resolved for a style, a palette colour and the
 * current light/dark mode. Everything here is plain ARGB in a Long, with no Compose types, so the
 * contrast rules can be checked by ordinary JVM unit tests instead of only by eye.
 */
data class NoteSurface(
    /** Card background, or null when the card has no fill and the page shows through. */
    val fill: Long?,
    /** Border colour, or null for a card without one. */
    val border: Long?,
    val title: Long,
    val body: Long,
    val meta: Long
)

object NoteAppearance {

    const val PAGE_LIGHT = 0xFFFFFBFE
    const val PAGE_DARK = 0xFF1C1B1F
    const val INK_ON_LIGHT = 0xFF1C1B1F
    const val INK_ON_DARK = 0xFFE6E1E5

    fun page(dark: Boolean): Long = if (dark) PAGE_DARK else PAGE_LIGHT

    fun surface(style: NoteStyle, color: NoteColor, dark: Boolean): NoteSurface {
        val page = page(dark)
        val base = if (dark) color.dark else color.light
        return when (style) {
            NoteStyle.CLASSIC -> {
                // A soft tint of the colour on a raised card, so Classic never competes with Filled.
                val fill = blend(base, page, 0.35)
                val ink = readableOn(fill)
                NoteSurface(fill = fill, border = null, title = ink, body = ink, meta = ink)
            }

            NoteStyle.PAPER -> {
                // Pale, like a sheet of paper, so the ruled margin and the shape do the talking.
                val fill = blend(base, page, 0.55)
                val ink = readableOn(fill)
                NoteSurface(fill = fill, border = null, title = ink, body = ink, meta = ink)
            }

            NoteStyle.OUTLINE -> {
                // No fill, so the text sits on the page and the border carries the colour.
                val ink = readableOn(page)
                val edge = blend(base, ink, 0.35)
                NoteSurface(fill = null, border = edge, title = ink, body = ink, meta = ink)
            }

            NoteStyle.FILLED -> {
                val ink = readableOn(base)
                NoteSurface(fill = base, border = null, title = ink, body = ink, meta = ink)
            }

            NoteStyle.MINIMAL -> {
                val ink = readableOn(page)
                NoteSurface(fill = null, border = null, title = ink, body = ink, meta = ink)
            }
        }
    }

    /** Whichever of the two inks stands out more against [background]. */
    fun readableOn(background: Long): Long =
        if (contrastRatio(INK_ON_LIGHT, background) >= contrastRatio(INK_ON_DARK, background)) {
            INK_ON_LIGHT
        } else {
            INK_ON_DARK
        }

    /** WCAG 2.1 contrast ratio between two opaque colours, from 1.0 to 21.0. */
    fun contrastRatio(a: Long, b: Long): Double {
        val la = relativeLuminance(a)
        val lb = relativeLuminance(b)
        val lighter = maxOf(la, lb)
        val darker = minOf(la, lb)
        return (lighter + 0.05) / (darker + 0.05)
    }

    fun relativeLuminance(argb: Long): Double {
        fun channel(shift: Int): Double {
            val value = ((argb shr shift) and 0xFF).toDouble() / 255.0
            return if (value <= 0.03928) value / 12.92 else Math.pow((value + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }

    /** Mixes [t] of [towards] into [from]; 0 keeps [from], 1 returns [towards]. */
    fun blend(from: Long, towards: Long, t: Double): Long {
        fun mix(shift: Int): Long {
            val a = ((from shr shift) and 0xFF).toDouble()
            val b = ((towards shr shift) and 0xFF).toDouble()
            return Math.round(a * (1.0 - t) + b * t).toLong() shl shift
        }
        // Opaque: the alpha byte is not blended, since every palette colour is fully opaque.
        return 0xFF000000L or mix(16) or mix(8) or mix(0)
    }
}
