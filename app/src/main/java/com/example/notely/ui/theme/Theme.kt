package com.example.notely.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.example.notely.domain.AppSettings
import com.example.notely.domain.ThemeMode
import com.example.notely.domain.ThemePreset

/**
 * Whether the app is drawing its dark palette right now. The screens use this rather than
 * isSystemInDarkTheme(), because the mode can be Dark or Amoled while the phone is in light mode.
 */
val LocalIsDarkTheme = staticCompositionLocalOf { false }

private data class Palette(val primary: Long, val secondary: Long, val tertiary: Long)

private fun paletteFor(preset: ThemePreset): Palette = when (preset) {
    ThemePreset.OCEAN -> Palette(0xFF00658F, 0xFF4E616D, 0xFF00696E)
    ThemePreset.SUNSET -> Palette(0xFFB3306B, 0xFF8B5000, 0xFF7A5900)
    ThemePreset.FOREST -> Palette(0xFF2E6A3E, 0xFF4F6352, 0xFF3B6470)
    ThemePreset.GRAPE -> Palette(0xFF6A4CB0, 0xFF625B71, 0xFF7D5260)
    ThemePreset.CANDY -> Palette(0xFFC2185B, 0xFF7B4E9E, 0xFF00696E)
    ThemePreset.MONO -> Palette(0xFF44474A, 0xFF5C5F62, 0xFF44474A)
}

@Composable
fun NotelyTheme(settings: AppSettings, content: @Composable () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val dark = when (settings.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
        ThemeMode.SYSTEM -> systemDark
    }
    val context = LocalContext.current
    val supportsDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val palette = paletteFor(settings.preset)

    val scheme = when {
        settings.dynamicColor && supportsDynamic && settings.themeMode != ThemeMode.AMOLED ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> darkColorScheme(
            primary = Color(palette.primary).lightenForDark(),
            secondary = Color(palette.secondary).lightenForDark(),
            tertiary = Color(palette.tertiary).lightenForDark(),
            // The neutral screen the cards sit on, one step above it for bars and sheets.
            background = if (settings.themeMode == ThemeMode.AMOLED) Color.Black else Color(0xFF0E0E11),
            surface = if (settings.themeMode == ThemeMode.AMOLED) Color.Black else Color(0xFF0E0E11),
            surfaceVariant = Color(0xFF1B1B21),
            onSurfaceVariant = Color(0xFFCAC4D0)
        )
        else -> lightColorScheme(
            primary = Color(palette.primary),
            secondary = Color(palette.secondary),
            tertiary = Color(palette.tertiary),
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

private fun Color.lightenForDark(): Color = Color(
    red = (red * 0.55f + 0.45f).coerceIn(0f, 1f),
    green = (green * 0.55f + 0.45f).coerceIn(0f, 1f),
    blue = (blue * 0.55f + 0.45f).coerceIn(0f, 1f),
    alpha = 1f
)
