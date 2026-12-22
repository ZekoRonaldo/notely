package com.example.notely.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import com.example.notely.domain.AppSettings
import com.example.notely.domain.ThemeMode
import com.example.notely.ui.screens.EditorScreen
import com.example.notely.ui.theme.NotelyTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The Aa panel, opened from the real editor in several styles, so its colours can be looked at
 * rather than argued about. It shipped once as white text on a white sheet inside a brown note.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FormattingPanelRenderTest {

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

    private fun render(mode: ThemeMode, styleId: String, name: String) = runBlocking {
        var noteId by mutableStateOf("")
        compose.setContent {
            NotelyTheme(settings = AppSettings(themeMode = mode)) {
                if (noteId.isNotEmpty()) {
                    EditorScreen(viewModel = graph.editorViewModel(noteId), onBack = {}, onOpenSettings = {})
                }
            }
        }
        val id = graph.notes.create(
            title = "Roof repair",
            body = "Call the roofer back about the leak above the window.",
            labels = listOf("Home")
        ).id
        graph.notes.setCardStyle(id, styleId)
        compose.runOnIdle { noteId = id }
        compose.waitForIdle()
        compose.waitUntil(5_000) { compose.countWithText("Roof repair") > 0 }
        compose.onNodeWithContentDescription("Text style").performClick()
        compose.waitForIdle()
        compose.waitUntil(5_000) { compose.countWithText("Text colour") > 0 }
        compose.saveScreenshot(name)
    }

    @Test
    fun frostedGlassInLight() = render(ThemeMode.LIGHT, "frosted_glass", "panel-light-frosted_glass")

    @Test
    fun editorialInLight() = render(ThemeMode.LIGHT, "editorial_magazine", "panel-light-editorial")

    @Test
    fun terminalInDark() = render(ThemeMode.DARK, "terminal", "panel-dark-terminal")

    @Test
    fun ticketInDark() = render(ThemeMode.DARK, "ticket", "panel-dark-ticket")
}
