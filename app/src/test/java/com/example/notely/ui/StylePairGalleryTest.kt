package com.example.notely.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.notely.domain.AppSettings
import com.example.notely.domain.ThemeMode
import com.example.notely.ui.screens.StyleGalleryPair
import com.example.notely.ui.styles.StyleCatalog
import com.example.notely.ui.theme.NotelyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders each of the thirteen styles as a card and as the top of its editor, in both themes, and
 * writes a picture of each pair. This is the gallery the spec asks for.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h1400dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StylePairGalleryTest {

    @get:Rule
    val compose = createComposeRule()

    private fun render(mode: ThemeMode) {
        var current by mutableStateOf(StyleCatalog.all.first().id)
        compose.setContent {
            NotelyTheme(settings = AppSettings(themeMode = mode)) {
                Column {
                    // Each picture names its style and its theme, so the set can be scanned
                    // without reading filenames.
                    Text(
                        text = StyleCatalog.require(current).label + "  ·  " + mode.name.lowercase(),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    StyleGalleryPair(styleId = current)
                }
            }
        }
        compose.waitForIdle()
        StyleCatalog.all.forEach { tokens ->
            compose.runOnIdle { current = tokens.id }
            compose.waitForIdle()
            compose.saveScreenshot("pair-" + mode.name.lowercase() + "-" + tokens.id)
        }
    }

    @Test
    fun everyStylePairInLight() = render(ThemeMode.LIGHT)

    @Test
    fun everyStylePairInDark() = render(ThemeMode.DARK)
}
package com.example.notely.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.notely.domain.AppSettings
import com.example.notely.domain.ThemeMode
import com.example.notely.ui.screens.StyleGalleryPair
import com.example.notely.ui.styles.StyleCatalog
import com.example.notely.ui.theme.NotelyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders each of the thirteen styles as a card and as the top of its editor, in both themes, and
 * writes a picture of each pair. This is the gallery the spec asks for.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h1400dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StylePairGalleryTest {

    @get:Rule
    val compose = createComposeRule()

    private fun render(mode: ThemeMode) {
        var current by mutableStateOf(StyleCatalog.all.first().id)
        compose.setContent {
            NotelyTheme(settings = AppSettings(themeMode = mode)) {
                StyleGalleryPair(styleId = current)
            }
        }
        compose.waitForIdle()
        StyleCatalog.all.forEach { tokens ->
            compose.runOnIdle { current = tokens.id }
            compose.waitForIdle()
            compose.saveScreenshot("pair-" + mode.name.lowercase() + "-" + tokens.id)
        }
    }

    @Test
    fun everyStylePairInLight() = render(ThemeMode.LIGHT)

    @Test
    fun everyStylePairInDark() = render(ThemeMode.DARK)
}
