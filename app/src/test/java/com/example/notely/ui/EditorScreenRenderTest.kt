package com.example.notely.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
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
 * Opens a real note in the real editor screen, in several of the thirteen styles, and writes a
 * picture of what it actually draws, in both themes.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h900dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EditorScreenRenderTest {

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
            body = "Call the roofer back about the leak above the window. He said Tuesday morning, " +
                "and to send a photo of the ceiling first.",
            labels = listOf("Home")
        ).id
        graph.notes.setCardStyle(id, styleId)
        compose.runOnIdle { noteId = id }
        compose.waitForIdle()
        compose.waitUntil(5_000) { compose.countWithText("Roof repair") > 0 }
        compose.saveScreenshot(name)
    }

    @Test
    fun frostedGlassInLight() = render(ThemeMode.LIGHT, "frosted_glass", "editor13-light-frosted_glass")

    @Test
    fun frostedGlassInDark() = render(ThemeMode.DARK, "frosted_glass", "editor13-dark-frosted_glass")

    @Test
    fun editorialInLight() = render(ThemeMode.LIGHT, "editorial_magazine", "editor13-light-editorial_magazine")

    @Test
    fun terminalInDark() = render(ThemeMode.DARK, "terminal", "editor13-dark-terminal")

    @Test
    fun ticketInDark() = render(ThemeMode.DARK, "ticket", "editor13-dark-ticket")
}
