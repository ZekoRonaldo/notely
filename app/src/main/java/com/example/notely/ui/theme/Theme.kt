package com.example.notely.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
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
private val LightAccent = Color(0xFF534AB7)
private val DarkAccent = Color(0xFFAFA9EC)

@Composable
fun NotelyTheme(settings: AppSettings, content: @Composable () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val dark = when (settings.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }

    val scheme = if (dark) {
        darkColorScheme(
            primary = DarkAccent,
            secondary = Color(0xFFCECBF6),
            tertiary = Color(0xFF9FE1CB),
            background = Color(0xFF0E0E11),
            surface = Color(0xFF0E0E11),
            surfaceVariant = Color(0xFF1B1B21),
            onSurfaceVariant = Color(0xFFCAC4D0)
        )
    } else {
        lightColorScheme(
            primary = LightAccent,
            secondary = Color(0xFF6B5FBF),
            tertiary = Color(0xFF0F6E56),
            background = Color(0xFFF4F3EF),
            surface = Color(0xFFF4F3EF),
            surfaceVariant = Color(0xFFFFFFFF)
        )
    }

    CompositionLocalProvider(LocalIsDarkTheme provides dark) {
        MaterialTheme(
            colorScheme = scheme,
            typography = NotelyTypography,
            content = content
        )
    }
}
