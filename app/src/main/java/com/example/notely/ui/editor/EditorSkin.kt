package com.example.notely.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.notely.domain.CardStyleId
import com.example.notely.domain.NoteAppearance
import com.example.notely.ui.cards.NoteCardTokens
import com.example.notely.ui.cards.pick
import com.example.notely.ui.cards.seedOf

/** What a card style does to the editor: the paper it is written on and the ink it is written in. */
data class EditorSkin(
    val background: Color,
    val titleInk: Color,
    val bodyInk: Color,
    val metaInk: Color,
    val accent: Color,
    val titleFont: FontFamily,
    val bodyFont: FontFamily,
    val titleSize: TextUnit,
    val bodySize: TextUnit,
    val bodyLineHeight: TextUnit,
    val topBar: Color,
    val onTopBar: Color,
    /** Muted ink for placeholders and hints, chosen against the page. */
    val hintInk: Color,
    /** Ink for secondary actions on the page: the accent when it reads, the body ink when it does not. */
    val actionInk: Color,
    val frame: Frame = Frame.NONE,
    val ruleColor: Color = Color.Transparent,
    val panelFill: Color = Color.Transparent,
    val panelBorder: Color = Color.Transparent,
    val backdrop: Color = Color.Transparent,
    val backdropDots: List<Color> = emptyList()
) {
    enum class Frame { NONE, RULED, PANEL, BORDER, TOP_RULE }
}

/**
 * The editor side of each card style. The surface, the ink and the typeface come from the card; the
 * furniture that would fight a keyboard (a ticket stub, a cover header, a giant number) stays on the
 * card. Ink on a coloured surface is chosen by the same contrast rule the cards use.
 */
fun editorSkinFor(styleId: String?, color: Color, dark: Boolean, noteId: String): EditorSkin {
    val style = CardStyleId.fromId(styleId)
    val sans = FontFamily.SansSerif
    val serif = FontFamily.Serif
    val mono = FontFamily.Monospace
    // Color.value is packed with its colour space, so it has to be converted before the contrast
    // rule sees it. Passing it raw made white paper come out with white ink.
    val argb = color.toArgb().toLong() and 0xFFFFFFFFL
    val inkOn = Color(NoteAppearance.readableOn(argb))
    fun skin(
        background: Color,
        titleInk: Color = inkOn,
        bodyInk: Color = inkOn,
        metaInk: Color = inkOn,
        accent: Color = inkOn,
        titleFont: FontFamily = sans,
        bodyFont: FontFamily = sans,
        titleSize: TextUnit = 28.sp,
        bodySize: TextUnit = 16.sp,
        bodyLineHeight: TextUnit = 26.sp,
        topBar: Color = background,
        onTopBar: Color = titleInk,
        hintInk: Color = Color.Unspecified,
        actionInk: Color = Color.Unspecified,
        frame: EditorSkin.Frame = EditorSkin.Frame.NONE,
        ruleColor: Color = Color.Transparent,
        panelFill: Color = Color.Transparent,
        panelBorder: Color = Color.Transparent,
        backdrop: Color = Color.Transparent,
        backdropDots: List<Color> = emptyList()
    ) = EditorSkin(
        background = background,
        titleInk = titleInk,
        bodyInk = bodyInk,
        metaInk = metaInk,
        accent = accent,
        titleFont = titleFont,
        bodyFont = bodyFont,
        titleSize = titleSize,
        bodySize = bodySize,
        bodyLineHeight = bodyLineHeight,
        topBar = topBar,
        onTopBar = onTopBar,
        hintInk = if (hintInk == Color.Unspecified) readableInk(bodyInk, background, minimum = 3.0) else hintInk,
        actionInk = if (actionInk == Color.Unspecified) readableInk(accent, background, minimum = 3.0) else actionInk,
        frame = frame,
        ruleColor = ruleColor,
        panelFill = panelFill,
        panelBorder = panelBorder,
        backdrop = backdrop,
        backdropDots = backdropDots
    )

    return when (style) {
        CardStyleId.BOLD_PASTEL -> {
            val plainPage = argb == NoteAppearance.PAGE_LIGHT || argb == NoteAppearance.PAGE_DARK
            if (plainPage) {
                val palette = pick(NoteCardTokens.BoldPastel.variants, seedOf(noteId))
                skin(
                    background = palette.fill,
                    titleInk = palette.ink,
                    bodyInk = palette.secondary,
                    metaInk = palette.secondary,
                    accent = palette.ink,
                    topBar = palette.fill
                )
            } else {
                skin(background = color)
            }
        }

        CardStyleId.DARK_LUXE -> skin(
            background = NoteCardTokens.DarkLuxe.fill,
            titleInk = NoteCardTokens.DarkLuxe.title,
            bodyInk = NoteCardTokens.DarkLuxe.body,
            metaInk = NoteCardTokens.DarkLuxe.footer,
            accent = NoteCardTokens.DarkLuxe.border,
            titleFont = serif,
            titleSize = 30.sp,
            topBar = NoteCardTokens.DarkLuxe.fill,
            frame = EditorSkin.Frame.BORDER,
            ruleColor = NoteCardTokens.DarkLuxe.border
        )

        CardStyleId.NEO_BRUTALIST -> skin(
            background = pick(NoteCardTokens.NeoBrutalist.fills, seedOf(noteId)),
            titleInk = NoteCardTokens.NeoBrutalist.ink,
            bodyInk = NoteCardTokens.NeoBrutalist.ink,
            metaInk = NoteCardTokens.NeoBrutalist.ink,
            accent = NoteCardTokens.NeoBrutalist.ink,
            frame = EditorSkin.Frame.BORDER,
            ruleColor = NoteCardTokens.NeoBrutalist.ink
        )

        CardStyleId.PAPER_NOTE -> {
            val sheet = pick(NoteCardTokens.PaperNote.variants, seedOf(noteId))
            skin(
                background = sheet.fill,
                titleInk = sheet.ink,
                bodyInk = sheet.ink,
                metaInk = sheet.ink,
                accent = sheet.ink,
                titleFont = serif,
                bodyFont = serif,
                titleSize = 26.sp,
                bodySize = 17.sp,
                bodyLineHeight = 28.sp,
                frame = EditorSkin.Frame.RULED,
                ruleColor = sheet.rule
            )
        }

        CardStyleId.TICKET -> skin(
            background = NoteCardTokens.Ticket.bodyFill,
            titleInk = NoteCardTokens.Ticket.title,
            bodyInk = NoteCardTokens.Ticket.body,
            metaInk = NoteCardTokens.Ticket.eyebrow,
            accent = NoteCardTokens.Ticket.eyebrow,
            topBar = NoteCardTokens.Ticket.stubFill,
            onTopBar = NoteCardTokens.Ticket.stubText
        )

        CardStyleId.TERMINAL -> skin(
            background = NoteCardTokens.Terminal.fill,
            titleInk = NoteCardTokens.Terminal.filename,
            bodyInk = NoteCardTokens.Terminal.body,
            metaInk = NoteCardTokens.Terminal.command,
            accent = NoteCardTokens.Terminal.cursor,
            titleFont = mono,
            bodyFont = mono,
            titleSize = 22.sp,
            bodySize = 14.sp,
            bodyLineHeight = 24.sp,
            topBar = NoteCardTokens.Terminal.barFill,
            onTopBar = NoteCardTokens.Terminal.filename
        )

        CardStyleId.FROSTED_GLASS -> skin(
            background = pick(NoteCardTokens.FrostedGlass.backdrops, seedOf(noteId)),
            titleInk = NoteCardTokens.FrostedGlass.textPrimary,
            bodyInk = NoteCardTokens.FrostedGlass.textTertiary,
            metaInk = NoteCardTokens.FrostedGlass.textSecondary,
            accent = NoteCardTokens.FrostedGlass.circleAmber,
            topBar = pick(NoteCardTokens.FrostedGlass.backdrops, seedOf(noteId)),
            onTopBar = NoteCardTokens.FrostedGlass.textPrimary,
            frame = EditorSkin.Frame.PANEL,
            panelFill = Color(0x59FFFFFF),
            panelBorder = NoteCardTokens.FrostedGlass.glassBorder,
            backdrop = pick(NoteCardTokens.FrostedGlass.backdrops, seedOf(noteId)),
            backdropDots = listOf(
                NoteCardTokens.FrostedGlass.circlePink,
                NoteCardTokens.FrostedGlass.circleBlue,
                NoteCardTokens.FrostedGlass.circleAmber
            )
        )

        CardStyleId.EDITORIAL -> skin(
            background = NoteCardTokens.Editorial.fill,
            titleInk = NoteCardTokens.Editorial.ink,
            bodyInk = NoteCardTokens.Editorial.ink,
            metaInk = NoteCardTokens.Editorial.accent,
            accent = NoteCardTokens.Editorial.accent,
            titleFont = serif,
            bodyFont = serif,
            titleSize = 32.sp,
            bodySize = 16.sp,
            bodyLineHeight = 27.sp,
            frame = EditorSkin.Frame.TOP_RULE,
            ruleColor = NoteCardTokens.Editorial.accent
        )

        CardStyleId.AURORA_DARK -> skin(
            background = NoteCardTokens.AuroraDark.fill,
            titleInk = NoteCardTokens.AuroraDark.ink,
            bodyInk = NoteCardTokens.AuroraDark.body,
            metaInk = NoteCardTokens.AuroraDark.chipText,
            accent = NoteCardTokens.AuroraDark.progress,
            topBar = NoteCardTokens.AuroraDark.fill,
            frame = EditorSkin.Frame.PANEL,
            panelFill = Color(0x14000000),
            panelBorder = Color(0x225DCAA5),
            backdrop = NoteCardTokens.AuroraDark.fill,
            backdropDots = listOf(
                NoteCardTokens.AuroraDark.glowGreen,
                NoteCardTokens.AuroraDark.glowViolet,
                NoteCardTokens.AuroraDark.glowOrange
            )
        )

        CardStyleId.SWISS_MINIMAL -> skin(
            background = NoteCardTokens.SwissMinimal.fill,
            titleInk = NoteCardTokens.SwissMinimal.ink,
            bodyInk = NoteCardTokens.SwissMinimal.ink,
            metaInk = NoteCardTokens.SwissMinimal.meta,
            accent = NoteCardTokens.SwissMinimal.numberRed,
            topBar = NoteCardTokens.SwissMinimal.fill
        )

        CardStyleId.COVER_CARD -> {
            val v = pick(NoteCardTokens.CoverCard.variants, seedOf(noteId))
            skin(
                background = NoteCardTokens.CoverCard.fill,
                titleInk = v.title,
                bodyInk = NoteCardTokens.SwissMinimal.ink,
                metaInk = v.meta,
                accent = v.header,
                topBar = v.header,
                onTopBar = Color.White
            )
        }

        CardStyleId.JEWEL_TONE -> {
            val gem = pick(NoteCardTokens.JewelTone.gems, if (color.value != 0uL) color.value.toInt() else seedOf(noteId))
            skin(
                background = gem.fill,
                titleInk = gem.text,
                bodyInk = gem.text,
                metaInk = gem.subtitle,
                accent = gem.icon,
                topBar = gem.fill,
                frame = EditorSkin.Frame.BORDER,
                ruleColor = gem.border
            )
        }

        null -> if (dark) {
            skin(
                background = NoteCardTokens.Chrome.darkBackground,
                titleInk = NoteCardTokens.FrostedGlass.textPrimary,
                bodyInk = NoteCardTokens.FrostedGlass.textTertiary,
                metaInk = NoteCardTokens.FrostedGlass.textSecondary,
                accent = NoteCardTokens.Chrome.darkAccent
            )
        } else {
            skin(
                background = NoteCardTokens.Chrome.lightBackground,
                titleInk = Color(0xFF111111),
                bodyInk = Color(0xFF1C1B1F),
                metaInk = Color(0xFF444444),
                accent = NoteCardTokens.Chrome.lightAccent
            )
        }
    }
}

/** The paper the editor writes on, with the frame that style asks for and nothing that fights typing. */
@Composable
fun EditorSurface(skin: EditorSkin, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.fillMaxSize().background(skin.background)) {
        if (skin.backdropDots.isNotEmpty()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val radius = size.minDimension * 0.55f
                        drawCircle(skin.backdropDots[0], radius, Offset(size.width * 0.9f, -radius * 0.3f))
                        if (skin.backdropDots.size > 1) {
                            drawCircle(skin.backdropDots[1], radius * 0.8f, Offset(-radius * 0.2f, size.height * 0.75f))
                        }
                        if (skin.backdropDots.size > 2) {
                            drawCircle(skin.backdropDots[2], radius * 0.5f, Offset(size.width * 0.85f, size.height * 0.85f))
                        }
                    }
            )
        }
        if (skin.frame == EditorSkin.Frame.RULED) {
            Box(
                Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val step = skin.bodyLineHeight.toPx()
                        var y = step * 5
                        while (y < size.height) {
                            drawLine(skin.ruleColor, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                            y += step
                        }
                    }
            )
        }
        if (skin.frame == EditorSkin.Frame.TOP_RULE) {
            Box(
                Modifier
                    .fillMaxSize()
                    .drawBehind { drawRect(skin.ruleColor, size = androidx.compose.ui.geometry.Size(size.width, 4.dp.toPx())) }
            )
        }
        when (skin.frame) {
            EditorSkin.Frame.PANEL -> Box(
                Modifier
                    .fillMaxSize()
                    .background(skin.panelFill)
                    .border(1.dp, skin.panelBorder)
                    .clip(RoundedCornerShape(0.dp))
            ) { content() }
            EditorSkin.Frame.BORDER -> Box(
                Modifier
                    .fillMaxSize()
                    .border(2.dp, skin.ruleColor)
            ) { content() }
            else -> content()
        }
    }
}

/**
 * The frame of a style, as a modifier so the editor's layout does not have to change to wear it:
 * the paper, the panel or border, the ruled lines and the top rule all draw behind the writing.
 */
fun Modifier.editorFrame(skin: EditorSkin): Modifier = this
    .background(skin.background)
    .drawBehind {
        // The coloured circles the glass sits over, so the panel reads as glass and not as paint.
        if (skin.backdropDots.isNotEmpty()) {
            val r = size.minDimension * 0.42f
            // Centres sit outside the frame so only the edge of each circle shows, the way the card
            // does it: the glass stays clear where the writing is.
            drawCircle(skin.backdropDots[0], r, Offset(size.width * 1.02f, -r * 0.35f))
            if (skin.backdropDots.size > 1) {
                drawCircle(skin.backdropDots[1], r * 0.85f, Offset(-r * 0.45f, size.height * 0.98f))
            }
            if (skin.backdropDots.size > 2) {
                drawCircle(skin.backdropDots[2], r * 0.6f, Offset(size.width * 1.0f, size.height * 1.0f))
            }
        }
    }
    .then(
        if (skin.frame == EditorSkin.Frame.PANEL) {
            Modifier
                .padding(10.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(skin.panelFill)
                .border(1.dp, skin.panelBorder, RoundedCornerShape(18.dp))
        } else {
            Modifier
        }
    )
    .then(
        if (skin.frame == EditorSkin.Frame.BORDER) {
            Modifier.border(2.dp, skin.ruleColor)
        } else {
            Modifier
        }
    )
    .drawBehind {
        if (skin.frame == EditorSkin.Frame.TOP_RULE) {
            drawRect(skin.ruleColor, size = androidx.compose.ui.geometry.Size(size.width, 4.dp.toPx()))
        }
        if (skin.frame == EditorSkin.Frame.RULED) {
            val step = skin.bodyLineHeight.toPx()
            var y = step * 6
            while (y < size.height) {
                drawLine(skin.ruleColor, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                y += step
            }
        }
    }

/**
 * The ink to use on [page] for something secondary: the preferred colour if it clears [minimum]
 * against the page, and the page's own readable ink if it does not, so nothing is ever chosen
 * against the wrong background.
 */
fun readableInk(preferred: Color, page: Color, minimum: Double = 3.0): Color {
    val pageArgb = page.toArgb().toLong() and 0xFFFFFFFFL
    val preferredArgb = preferred.toArgb().toLong() and 0xFFFFFFFFL
    val readable = NoteAppearance.contrastRatio(preferredArgb, pageArgb) >= minimum
    return if (readable) preferred else Color(NoteAppearance.readableOn(pageArgb))
}
