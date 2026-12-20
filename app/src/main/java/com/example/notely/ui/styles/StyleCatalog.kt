package com.example.notely.ui.styles

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The thirteen styles, exactly as the spec lists them. Each one is a single token set that both its
 * card and its editor read, which is what stops the two drifting apart.
 *
 * Adding a fourteenth: add an entry here, one card in `cards/`, one editor skin in `editors/`, and
 * one id to `StyleId`. Nothing else in the app knows the list.
 */
object StyleCatalog {

    private val White = Color(0xFFFFFFFF)
    private val glassPanel = Color(0x4DFFFFFF) // white at 30%, up from the spec's 22% for contrast
    private val glassPanelLight = Color(0x47FFFFFF) // white at 28%, up from the spec's 20% for contrast
    private val glassBorder = Color(0x73FFFFFF) // white at 45%
    private val glassBorderStrong = Color(0x80FFFFFF) // white at 50%

    val frostedGlass = tokens(
        id = "frosted_glass",
        label = "Frosted glass",
        family = StyleFamily.GLASS,
        fixedDark = true,
        base = Color(0xFF3C3489),
        text = White,
        sub = Color(0xE6FFFFFF),
        acc = White,
        accent2 = Color(0xFFD4537E),
        chipFill = Color(0x40FFFFFF),
        chipBorder = glassBorder,
        chipText = White,
        radius = 24.dp,
        padH = 26.dp,
        padV = 18.dp,
        panelFill = glassPanel,
        panelBorder = glassBorder,
        panelRadius = 18.dp,
        panelPad = 16.dp,
        titleSize = 22.sp,
        titleLineHeight = 28.sp,
        bodySize = 14.sp,
        bodyLineHeight = 21.sp,
        eyebrowSize = 12.sp,
        eyebrowColor = Color(0xD9FFFFFF),
        hint = Color(0x8CFFFFFF),
        caret = White,
        selection = Color(0x59FFFFFF),
        toolbarFill = glassPanel,
        toolbarBorder = glassBorder,
        decoration = Decoration(
            blobs = listOf(
                Blob(Color(0xFFD4537E), 170.dp, BlobAnchor.TOP_END, dx = (-50).dp, dy = (-40).dp),
                Blob(Color(0xFF378ADD), 140.dp, BlobAnchor.BOTTOM_START, dx = (-60).dp, dy = (-30).dp),
                Blob(Color(0xFFEF9F27), 90.dp, BlobAnchor.BOTTOM_END, dx = (-50).dp, dy = (-20).dp)
            )
        ),
        editorTitleSize = 26.sp,
        editorBodySize = 16.sp,
        editorBodyLineHeight = 26.sp
    )

    val glassDawn = tokens(
        id = "glass_dawn",
        label = "Glass dawn",
        family = StyleFamily.GLASS,
        fixedDark = true,
        base = Color(0xFF712B13),
        text = White,
        sub = Color(0xE6FFFFFF),
        acc = Color(0xFFFAC775),
        accent2 = Color(0xFFEF9F27),
        chipFill = Color(0x40FFFFFF),
        chipBorder = glassBorderStrong,
        chipText = White,
        radius = 26.dp,
        padH = 22.dp,
        padV = 16.dp,
        panelFill = glassPanelLight,
        panelBorder = glassBorderStrong,
        panelRadius = 20.dp,
        panelPad = 16.dp,
        titleSize = 16.sp,
        titleLineHeight = 22.sp,
        bodySize = 14.sp,
        bodyLineHeight = 21.sp,
        eyebrowSize = 12.sp,
        eyebrowColor = Color(0xD9FFFFFF),
        hint = Color(0x8CFFFFFF),
        caret = White,
        selection = Color(0x59FFFFFF),
        toolbarFill = glassPanelLight,
        toolbarBorder = glassBorderStrong,
        decoration = Decoration(
            blobs = listOf(
                Blob(Color(0xFFEF9F27), 180.dp, BlobAnchor.TOP_START, dx = (-70).dp, dy = (-40).dp),
                Blob(Color(0xFFD4537E), 150.dp, BlobAnchor.TOP_END, dx = (-60).dp, dy = 20.dp),
                Blob(Color(0xFFFAC775), 110.dp, BlobAnchor.BOTTOM_START, dx = 90.dp, dy = (-40).dp)
            )
        ),
        editorTitleSize = 20.sp,
        editorBodySize = 16.sp,
        editorBodyLineHeight = 26.sp
    )

    val glassVoice = tokens(
        id = "glass_voice",
        label = "Glass voice",
        family = StyleFamily.GLASS,
        fixedDark = true,
        base = Color(0xFF04342C),
        text = White,
        sub = Color(0xE6FFFFFF),
        acc = Color(0xFF5DCAA5),
        accent2 = Color(0xFFAFA9EC),
        chipFill = Color(0x40FFFFFF),
        chipBorder = glassBorderStrong,
        chipText = White,
        radius = 26.dp,
        padH = 22.dp,
        padV = 16.dp,
        panelFill = glassPanelLight,
        panelBorder = glassBorderStrong,
        panelRadius = 20.dp,
        panelPad = 16.dp,
        titleSize = 20.sp,
        titleLineHeight = 26.sp,
        bodySize = 14.sp,
        bodyLineHeight = 21.sp,
        eyebrowSize = 12.sp,
        eyebrowColor = Color(0xD9FFFFFF),
        hint = Color(0x8CFFFFFF),
        caret = White,
        selection = Color(0x59FFFFFF),
        toolbarFill = glassPanelLight,
        toolbarBorder = glassBorderStrong,
        decoration = Decoration(
            blobs = listOf(
                Blob(Color(0xFF5DCAA5), 170.dp, BlobAnchor.TOP_END, dx = (-60).dp, dy = (-40).dp),
                Blob(Color(0xFF378ADD), 140.dp, BlobAnchor.BOTTOM_START, dx = (-60).dp, dy = (-30).dp),
                Blob(Color(0xFFAFA9EC), 80.dp, BlobAnchor.FREE, x = 60.dp, y = 30.dp)
            )
        ),
        editorTitleSize = 24.sp,
        editorBodySize = 16.sp,
        editorBodyLineHeight = 26.sp
    )

    val editorialMagazine = tokens(
        id = "editorial_magazine",
        label = "Editorial magazine",
        family = StyleFamily.EDITORIAL,
        base = Color(0xFFF6EFE3),
        text = Color(0xFF2A1A17),
        sub = Color(0xFF6B5A4E),
        acc = Color(0xFF7A1F2B),
        radius = 4.dp,
        padH = 20.dp,
        padV = 16.dp,
        titleFont = FontFamily.Serif,
        titleSize = 28.sp,
        titleLineHeight = 32.sp,
        bodySize = 15.sp,
        bodyLineHeight = 24.sp,
        eyebrowSize = 11.sp,
        eyebrowSpacing = 1.5.sp,
        eyebrowColor = Color(0xFF7A1F2B),
        hint = Color(0x8C2A1A17),
        caret = Color(0xFF7A1F2B),
        selection = Color(0x407A1F2B),
        barFill = Color(0xFFF6EFE3),
        toolbarFill = Color(0xFFEDE6DA),
        toolbarBorder = Color(0x332A1A17),
        toolbarRadius = 18.dp,
        decoration = Decoration(
            topBorder = 4.dp,
            topBorderColor = Color(0xFF7A1F2B)
        ),
        editorTitleSize = 30.sp,
        editorBodySize = 17.sp,
        editorBodyLineHeight = 29.sp
    )

    val bookReview = tokens(
        id = "book_review",
        label = "Book review",
        family = StyleFamily.EDITORIAL,
        base = Color(0xFFF3EBDD),
        text = Color(0xFF2A1A17),
        sub = Color(0xFF6B5A4E),
        acc = Color(0xFF3C3489),
        accent2 = Color(0xFFBA7517),
        radius = 4.dp,
        padH = 18.dp,
        padV = 16.dp,
        titleFont = FontFamily.Serif,
        titleSize = 26.sp,
        titleLineHeight = 31.sp,
        bodySize = 15.sp,
        bodyLineHeight = 23.sp,
        eyebrowSize = 11.sp,
        eyebrowSpacing = 1.5.sp,
        eyebrowColor = Color(0xFF3C3489),
        hint = Color(0x8C2A1A17),
        caret = Color(0xFF3C3489),
        selection = Color(0x403C3489),
        barFill = Color(0xFFF3EBDD),
        toolbarFill = Color(0xFFE9E1D4),
        toolbarBorder = Color(0x332A1A17),
        toolbarRadius = 18.dp,
        decoration = Decoration(spineWidth = 16.dp, spineColor = Color(0xFF3C3489)),
        editorTitleSize = 30.sp,
        editorBodySize = 17.sp,
        editorBodyLineHeight = 27.sp,
        authorStyle = FontStyle.Italic
    )

    val auroraDark = tokens(
        id = "aurora_dark",
        label = "Aurora dark",
        family = StyleFamily.AURORA,
        fixedDark = true,
        base = Color(0xFF0A0E1F),
        text = Color(0xFFE8ECFF),
        sub = Color(0xFFB9C0E6),
        acc = Color(0xFF5DCAA5),
        chipFill = Color(0x1A5DCAA5),
        chipBorder = Color(0xFF5DCAA5),
        chipText = Color(0xFF9FE1CB),
        radius = 22.dp,
        padH = 18.dp,
        padV = 18.dp,
        titleSize = 22.sp,
        titleLineHeight = 28.sp,
        bodySize = 14.sp,
        bodyLineHeight = 21.sp,
        eyebrowSize = 11.sp,
        eyebrowColor = Color(0xFF9FE1CB),
        hint = Color(0x8CB9C0E6),
        caret = Color(0xFF5DCAA5),
        selection = Color(0x4D5DCAA5),
        toolbarFill = Color(0xFF1B2342),
        toolbarBorder = Color(0x4D5DCAA5),
        decoration = Decoration(
            blobs = listOf(
                Blob(Color(0x591D9E75), 190.dp, BlobAnchor.TOP_START, dx = (-90).dp, dy = (-50).dp),
                Blob(Color(0x667F77DD), 170.dp, BlobAnchor.TOP_END, dx = (-60).dp, dy = (-60).dp),
                Blob(Color(0x4DD85A30), 120.dp, BlobAnchor.BOTTOM_END, dx = 30.dp, dy = (-60).dp)
            )
        ),
        editorTitleSize = 26.sp,
        editorBodySize = 16.sp,
        editorBodyLineHeight = 26.sp
    )

    val auroraRing = tokens(
        id = "aurora_ring",
        label = "Aurora ring",
        family = StyleFamily.AURORA,
        fixedDark = true,
        base = Color(0xFF070B1A),
        text = Color(0xFFE8ECFF),
        sub = Color(0xFFB9C0E6),
        acc = Color(0xFF5DCAA5),
        chipFill = Color(0x1A5DCAA5),
        chipBorder = Color(0xFF5DCAA5),
        chipText = Color(0xFF9FE1CB),
        radius = 24.dp,
        padH = 18.dp,
        padV = 18.dp,
        titleSize = 20.sp,
        titleLineHeight = 26.sp,
        bodySize = 13.sp,
        bodyLineHeight = 20.sp,
        eyebrowSize = 11.sp,
        eyebrowColor = Color(0xFF9FE1CB),
        hint = Color(0x8CB9C0E6),
        caret = Color(0xFF5DCAA5),
        selection = Color(0x4D5DCAA5),
        toolbarFill = Color(0xFF1B2342),
        toolbarBorder = Color(0x4D5DCAA5),
        decoration = Decoration(
            blobs = listOf(
                Blob(Color(0x667F77DD), 160.dp, BlobAnchor.TOP_START, dx = (-70).dp, dy = (-50).dp),
                Blob(Color(0x591D9E75), 140.dp, BlobAnchor.BOTTOM_END, dx = (-70).dp, dy = (-30).dp)
            )
        ),
        editorTitleSize = 24.sp,
        editorBodySize = 16.sp,
        editorBodyLineHeight = 26.sp
    )

    val dreamJournal = tokens(
        id = "dream_journal",
        label = "Dream journal",
        family = StyleFamily.AURORA,
        fixedDark = true,
        base = Color(0xFF0B1030),
        text = Color(0xFFE8ECFF),
        sub = Color(0xFFB9C0E6),
        acc = Color(0xFFAFA9EC),
        chipFill = Color(0x1AAFA9EC),
        chipBorder = Color(0xFFAFA9EC),
        chipText = Color(0xFFCECBF6),
        radius = 24.dp,
        padH = 18.dp,
        padV = 18.dp,
        titleSize = 22.sp,
        titleLineHeight = 28.sp,
        bodySize = 14.sp,
        bodyLineHeight = 21.sp,
        eyebrowSize = 11.sp,
        eyebrowColor = Color(0xFFAFA9EC),
        hint = Color(0x8CB9C0E6),
        caret = Color(0xFFAFA9EC),
        selection = Color(0x4DAFA9EC),
        toolbarFill = Color(0xFF1B2342),
        toolbarBorder = Color(0x4DAFA9EC),
        decoration = Decoration(
            blobs = listOf(
                Blob(Color(0x73534AB7), 190.dp, BlobAnchor.TOP_END, dx = (-90).dp, dy = (-60).dp),
                Blob(Color(0x59185FA5), 150.dp, BlobAnchor.BOTTOM_START, dx = (-80).dp, dy = (-40).dp)
            ),
            moon = true,
            stars = listOf(
                Star(38.dp, 46.dp, 3.dp, Color(0xFFCECBF6)),
                Star(70.dp, 26.dp, 2.dp, Color(0xFFEEEDFE)),
                Star(96.dp, 62.dp, 2.dp, Color(0xFFCECBF6))
            )
        ),
        editorTitleSize = 26.sp,
        editorBodySize = 16.sp,
        editorBodyLineHeight = 26.sp
    )

    val habitStreak = tokens(
        id = "habit_streak",
        label = "Habit streak",
        family = StyleFamily.AURORA,
        fixedDark = true,
        base = Color(0xFF070B1A),
        text = Color(0xFFE8ECFF),
        sub = Color(0xFFB9C0E6),
        acc = Color(0xFF5DCAA5),
        accent2 = Color(0xFFFAC775),
        chipFill = Color(0x1A5DCAA5),
        chipBorder = Color(0xFF5DCAA5),
        chipText = Color(0xFF9FE1CB),
        radius = 24.dp,
        padH = 18.dp,
        padV = 18.dp,
        titleSize = 20.sp,
        titleLineHeight = 26.sp,
        bodySize = 14.sp,
        bodyLineHeight = 21.sp,
        eyebrowSize = 11.sp,
        eyebrowColor = Color(0xFF9FE1CB),
        hint = Color(0x8CB9C0E6),
        caret = Color(0xFF5DCAA5),
        selection = Color(0x4D5DCAA5),
        toolbarFill = Color(0xFF1B2342),
        toolbarBorder = Color(0x4D5DCAA5),
        decoration = Decoration(
            blobs = listOf(
                Blob(Color(0x591D9E75), 170.dp, BlobAnchor.TOP_START, dx = (-80).dp, dy = (-40).dp),
                Blob(Color(0x4DD85A30), 150.dp, BlobAnchor.BOTTOM_END, dx = (-80).dp, dy = (-30).dp)
            )
        ),
        editorTitleSize = 24.sp,
        editorBodySize = 16.sp,
        editorBodyLineHeight = 26.sp
    )

    val terminal = tokens(
        id = "terminal",
        label = "Terminal",
        family = StyleFamily.TERMINAL,
        fixedDark = true,
        base = Color(0xFF0B1410),
        text = Color(0xFFC0DD97),
        sub = Color(0xFF5DCAA5),
        acc = Color(0xFF97C459),
        chipFill = Color(0x1A97C459),
        chipBorder = Color(0x4D97C459),
        chipText = Color(0xFFC0DD97),
        radius = 10.dp,
        padH = 14.dp,
        padV = 14.dp,
        titleFont = FontFamily.Monospace,
        titleWeight = FontWeight.Normal,
        titleSize = 13.sp,
        titleLineHeight = 17.sp,
        bodySize = 13.sp,
        bodyLineHeight = 22.sp,
        eyebrowSize = 11.sp,
        eyebrowSpacing = 0.sp,
        eyebrowColor = Color(0xFF5DCAA5),
        hint = Color(0x80C0DD97),
        caret = Color(0xFF97C459),
        selection = Color(0x4D97C459),
        barFill = Color(0xFF12221A),
        barText = Color(0xFF5DCAA5),
        toolbarFill = Color(0xFF12221A),
        toolbarBorder = Color(0x4D97C459),
        toolbarRadius = 12.dp,
        editorTitleSize = 15.sp,
        editorBodySize = 14.sp,
        editorBodyLineHeight = 24.sp
    )

    val logcat = tokens(
        id = "logcat",
        label = "Logcat",
        family = StyleFamily.TERMINAL,
        fixedDark = true,
        base = Color(0xFF0D1117),
        text = Color(0xFFC9D1D9),
        sub = Color(0xFF8B949E),
        acc = Color(0xFF79C0FF),
        chipFill = Color(0x1A79C0FF),
        chipBorder = Color(0x4D79C0FF),
        chipText = Color(0xFF79C0FF),
        radius = 10.dp,
        padH = 12.dp,
        padV = 12.dp,
        titleFont = FontFamily.Monospace,
        titleWeight = FontWeight.Normal,
        titleSize = 12.sp,
        titleLineHeight = 16.sp,
        bodySize = 12.sp,
        bodyLineHeight = 23.sp,
        eyebrowSize = 11.sp,
        eyebrowSpacing = 0.sp,
        eyebrowColor = Color(0xFF8B949E),
        hint = Color(0x808B949E),
        caret = Color(0xFF79C0FF),
        selection = Color(0x4D79C0FF),
        barFill = Color(0xFF161B22),
        barText = Color(0xFF8B949E),
        toolbarFill = Color(0xFF161B22),
        toolbarBorder = Color(0x4D79C0FF),
        toolbarRadius = 12.dp,
        editorTitleSize = 13.sp,
        editorBodySize = 13.sp,
        editorBodyLineHeight = 23.sp
    )

    val ticket = tokens(
        id = "ticket",
        label = "Ticket",
        family = StyleFamily.TICKET,
        base = Color(0xFFFFFFFF),
        text = Color(0xFF04342C),
        sub = Color(0xFF085041),
        acc = Color(0xFF0F6E56),
        chipFill = Color(0xFFE1F5EE),
        chipBorder = Color(0xFF9FE1CB),
        chipText = Color(0xFF0F6E56),
        radius = 16.dp,
        padH = 16.dp,
        padV = 14.dp,
        borderColor = Color(0xFF9FE1CB),
        borderWidth = 0.5.dp,
        titleSize = 18.sp,
        titleLineHeight = 24.sp,
        bodySize = 13.sp,
        bodyLineHeight = 19.sp,
        eyebrowSize = 11.sp,
        eyebrowSpacing = 0.5.sp,
        eyebrowColor = Color(0xFF0F6E56),
        hint = Color(0x8C085041),
        caret = Color(0xFF0F6E56),
        selection = Color(0x400F6E56),
        barFill = Color(0xFFFFFFFF),
        toolbarFill = Color(0xFFF5F5F5),
        toolbarBorder = Color(0xFF9FE1CB),
        toolbarRadius = 18.dp,
        editorTitleSize = 22.sp,
        editorBodySize = 16.sp,
        editorBodyLineHeight = 25.sp
    )

    val boardingPass = tokens(
        id = "boarding_pass",
        label = "Boarding pass",
        family = StyleFamily.TICKET,
        base = Color(0xFFFFFFFF),
        text = Color(0xFF042C53),
        sub = Color(0xFF185FA5),
        acc = Color(0xFF0C447C),
        chipFill = Color(0xFFE6F1FB),
        chipBorder = Color(0xFFB5D4F4),
        chipText = Color(0xFF0C447C),
        radius = 18.dp,
        padH = 16.dp,
        padV = 14.dp,
        borderColor = Color(0xFFB5D4F4),
        borderWidth = 0.5.dp,
        titleSize = 30.sp,
        titleLineHeight = 34.sp,
        bodySize = 13.sp,
        bodyLineHeight = 19.sp,
        eyebrowSize = 12.sp,
        eyebrowSpacing = 0.sp,
        eyebrowColor = Color(0xFF0C447C),
        hint = Color(0x8C185FA5),
        caret = Color(0xFF0C447C),
        selection = Color(0x400C447C),
        barFill = Color(0xFF0C447C),
        barText = Color(0xFFE6F1FB),
        toolbarFill = Color(0xFFF5F5F5),
        toolbarBorder = Color(0xFFB5D4F4),
        toolbarRadius = 18.dp,
        decoration = Decoration(barcode = true),
        editorTitleSize = 32.sp,
        editorBodySize = 16.sp,
        editorBodyLineHeight = 25.sp
    )

    /** The thirteen, in the spec's order. */
    val all: List<StyleTokens> = listOf(
        frostedGlass,
        glassDawn,
        glassVoice,
        editorialMagazine,
        bookReview,
        auroraDark,
        auroraRing,
        dreamJournal,
        habitStreak,
        terminal,
        logcat,
        ticket,
        boardingPass
    )

    fun byId(id: String?): StyleTokens? = all.firstOrNull { it.id == id }

    /** The style a note falls back to when nothing else matches. */
    val fallback: StyleTokens get() = frostedGlass

    fun require(id: String?): StyleTokens = byId(id) ?: fallback
}
