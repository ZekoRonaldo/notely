package com.example.notely.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.notely.domain.AppSettings
import com.example.notely.domain.CardStyleId
import com.example.notely.domain.ThemeMode
import com.example.notely.ui.screens.StyleGalleryPage
import com.example.notely.ui.theme.NotelyTheme
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders every one of the twelve styles against the awkward cases, in both themes, and writes a
 * picture of each.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h1500dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CardGalleryUiTest {

    @get:Rule
    val compose = createComposeRule()

    private fun renderEveryStyle(mode: ThemeMode) = runBlocking {
        var current by mutableStateOf(CardStyleId.BOLD_PASTEL)
        compose.setContent {
            NotelyTheme(settings = AppSettings(themeMode = mode)) {
                StyleGalleryPage(listOf(current))
            }
        }
        compose.waitForIdle()
        CardStyleId.entries.forEach { id ->
            compose.runOnIdle { current = id }
            compose.waitForIdle()
            compose.saveScreenshot("gallery-" + mode.name.lowercase() + "-" + id.id)
        }
    }

    @Test
    fun everyStyleRendersInLight() = renderEveryStyle(ThemeMode.LIGHT)

    @Test
    fun everyStyleRendersInDark() = renderEveryStyle(ThemeMode.DARK)
}
