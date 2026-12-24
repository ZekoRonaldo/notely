package com.example.notely.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.example.notely.domain.AppSettings
import com.example.notely.domain.ThemeMode
import com.example.notely.ui.screens.EditorScreen
import com.example.notely.ui.screens.NotesListScreen
import com.example.notely.ui.theme.NotelyTheme
import com.example.notely.ui.theme.ThemeLook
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
 * The whole-app looks, rendered from the real screens so a choice is made from what the app will
 * actually draw rather than from a drawing of it. Nothing here changes what ships: the look is a
 * parameter that only this test passes.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LookGalleryTest {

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

    private fun list(look: ThemeLook, name: String) = runBlocking {
        graph.notes.create(title = "Roof repair", body = "He said Tuesday morning, and to send a photo of the ceiling first.", labels = listOf("Home"))
        graph.notes.create(title = "Quarterly budget", body = "The three line items that moved: rent, the van, and the insurance renewal.", labels = listOf("Work"))
        graph.notes.create(title = "Ideas for the shop", body = "A window display that changes with the season, and a card for regulars.")
        compose.setContent {
            NotelyTheme(settings = AppSettings(themeMode = ThemeMode.LIGHT), look = look) {
                NotesListScreen(
                    viewModel = graph.notesViewModel(),
                    onOpenNote = {},
                    onNewNote = {},
                    onOpenSettings = {},
                    onOpenMenu = {}
                )
            }
        }
        compose.waitUntil(8_000) { compose.countWithText("Roof repair") > 0 || compose.countWithDescription("Roof repair") > 0 }
        compose.saveScreenshot(name)
    }

    private fun editor(look: ThemeLook, name: String) = runBlocking {
        var noteId by mutableStateOf("")
        compose.setContent {
            NotelyTheme(settings = AppSettings(themeMode = ThemeMode.LIGHT), look = look) {
                if (noteId.isNotEmpty()) {
                    EditorScreen(viewModel = graph.editorViewModel(noteId), onBack = {}, onOpenSettings = {})
                }
            }
        }
        val id = graph.notes.create(
            title = "Roof repair",
            body = "He said Tuesday morning, and to send a photo of the ceiling first. The leak is above the window, not the door."
        ).id
        graph.notes.setCardStyle(id, "plain")
        compose.runOnIdle { noteId = id }
        compose.waitForIdle()
        compose.waitUntil(8_000) { compose.countWithText("Roof repair") > 0 }
        compose.saveScreenshot(name)
    }

    @Test fun paperList() = list(ThemeLook.PAPER, "look-paper-list")
    @Test fun paperEditor() = editor(ThemeLook.PAPER, "look-paper-editor")
    @Test fun inkList() = list(ThemeLook.INK, "look-ink-list")
    @Test fun inkEditor() = editor(ThemeLook.INK, "look-ink-editor")
    @Test fun clayList() = list(ThemeLook.CLAY, "look-clay-list")
    @Test fun clayEditor() = editor(ThemeLook.CLAY, "look-clay-editor")
    @Test fun classicList() = list(ThemeLook.CLASSIC, "look-classic-list")
    @Test fun classicEditor() = editor(ThemeLook.CLASSIC, "look-classic-editor")
}
