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
 * [look] chooses the whole-app look. It defaults to [ThemeLook.CLASSIC], which is what the app
 * ships, so a candidate look is only ever seen where something asks for it by name: the look
 * gallery that renders the choices. Nothing in the shipped screens passes it.
 */
@Composable
fun NotelyTheme(
    settings: AppSettings,
    look: ThemeLook = ThemeLook.CLASSIC,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val dark = when (settings.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }

    val palette = look.colors()
    val scheme = if (dark) {
        darkColorScheme(
            primary = palette.darkAccent,
            secondary = palette.darkSecondary,
            tertiary = palette.darkSecondary,
            background = palette.darkBackground,
            surface = palette.darkBackground,
            surfaceVariant = palette.darkSurface,
            onSurface = palette.darkInk,
            onBackground = palette.darkInk,
            onSurfaceVariant = palette.darkInk.copy(alpha = 0.72f)
        )
    } else {
        lightColorScheme(
            primary = palette.lightAccent,
            secondary = palette.lightSecondary,
            tertiary = palette.lightSecondary,
            background = palette.lightBackground,
            surface = palette.lightBackground,
            surfaceVariant = palette.lightSurface,
            onSurface = palette.lightInk,
            onBackground = palette.lightInk,
            onSurfaceVariant = palette.lightInk.copy(alpha = 0.7f)
        )
    }

    CompositionLocalProvider(LocalIsDarkTheme provides dark) {
        MaterialTheme(
            colorScheme = scheme,
            typography = look.typography(),
            // The look's corner radius reaches the chrome too: the search field, the sheets, the
            // buttons and the floating action button all take it.
            shapes = Shapes(
                extraSmall = RoundedCornerShape((look.cornerDp() / 2).dp),
                small = RoundedCornerShape(look.cornerDp().dp),
                medium = RoundedCornerShape((look.cornerDp() + 4).dp),
                large = RoundedCornerShape((look.cornerDp() + 8).dp),
                extraLarge = RoundedCornerShape((look.cornerDp() + 12).dp)
            ),
            content = content
        )
    }
}
