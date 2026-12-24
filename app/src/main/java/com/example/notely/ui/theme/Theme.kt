package com.example.notely.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.notely.domain.AppSettings
import com.example.notely.domain.ThemeMode

/**
 * Whether the app is drawing its dark palette right now. The screens use this rather than
 * isSystemInDarkTheme(), because the mode can be Dark while the phone is in light mode.
 */
val LocalIsDarkTheme = staticCompositionLocalOf { false }

/**
 * One accent pair for the whole app, from the spec: the screen behind the cards is a warm paper in
 * light and near black in dark, and the accent is the one violet that appears on buttons, chips and
 * selection. The thirteen note styles keep their own fixed identity inside it.
 */


/**
 * The app's one look: Chromatic Studio. There is no second look to switch to; the light and dark
 * palettes in Chromatic.kt are both designed on their own terms, and the theme mode setting picks
 * between them exactly as it always did.
 */
@Composable
fun NotelyTheme(
    settings: AppSettings,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val dark = when (settings.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }

    val skin = chromaticSkin(dark)
    val scheme = if (dark) {
        darkColorScheme(
            primary = skin.accent,
            onPrimary = skin.onAccent,
            secondaryContainer = skin.chip,
            onSecondaryContainer = skin.chipInk,
            outline = skin.glassBorder,
            surfaceVariant = skin.chip,
            error = Chromatic.Coral,
            secondary = skin.accentAlt,
            tertiary = skin.accentAlt,
            background = skin.pageBottom,
            surface = skin.glassStrong,
            onSurface = skin.ink,
            onBackground = skin.ink,
            onSurfaceVariant = skin.inkSoft
        )
    } else {
        lightColorScheme(
            primary = skin.accent,
            onPrimary = skin.onAccent,
            secondaryContainer = skin.chip,
            onSecondaryContainer = skin.chipInk,
            outline = skin.glassBorder,
            surfaceVariant = skin.chip,
            error = Chromatic.Coral,
            secondary = skin.accentAlt,
            tertiary = skin.accentAlt,
            background = skin.pageBottom,
            surface = skin.glassStrong,
            onSurface = skin.ink,
            onBackground = skin.ink,
            onSurfaceVariant = skin.inkSoft
        )
    }

    CompositionLocalProvider(LocalIsDarkTheme provides dark) {
        MaterialTheme(
            colorScheme = scheme,
            typography = ChromaticTypography,
            // Chromatic Studio's radii: cards 26, sheets and large surfaces 30, small ones 13.
            shapes = Shapes(
                extraSmall = RoundedCornerShape(13.dp),
                small = RoundedCornerShape(18.dp),
                medium = RoundedCornerShape(24.dp),
                large = RoundedCornerShape(30.dp),
                extraLarge = RoundedCornerShape(34.dp)
            ),
            content = content
        )
    }
}
