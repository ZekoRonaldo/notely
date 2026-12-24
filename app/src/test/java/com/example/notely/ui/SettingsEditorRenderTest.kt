package com.example.notely.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import com.example.notely.domain.AppSettings
import com.example.notely.domain.ThemeMode
import com.example.notely.ui.screens.SettingsScreen
import com.example.notely.ui.theme.NotelyTheme
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The Editor section of Settings, drawn by the real screen so it can be looked at. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SettingsEditorRenderTest {

    @get:Rule
    val compose = createComposeRule()

    private lateinit var graph: TestGraph

    @Before
    fun setUp() {
        graph = TestGraph()
    }

    @After
    fun tearDown() {
        graph.close()
    }

    private fun render(mode: ThemeMode, name: String) {
        compose.setContent {
            NotelyTheme(settings = AppSettings(themeMode = mode)) {
                SettingsScreen(viewModel = graph.settingsViewModel(), onBack = {})
            }
        }
        compose.waitForIdle()
        compose.waitUntil(5_000) { compose.countWithText("Show formatting bar") > 0 }
        // Scroll the section's end into view so the whole block is on the picture.
        // The settings groups print their titles in small caps, so the node reads as the label.
        compose.onNodeWithText("GOOGLE DRIVE SYNC").performScrollTo()
        compose.waitForIdle()
        compose.saveScreenshot(name)
    }

    @Test
    fun theEditorSectionInLight() = render(ThemeMode.LIGHT, "settings-editor-light")

    @Test
    fun theEditorSectionInDark() = render(ThemeMode.DARK, "settings-editor-dark")
}
