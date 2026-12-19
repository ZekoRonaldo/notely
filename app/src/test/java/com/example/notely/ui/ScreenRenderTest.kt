package com.example.notely.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import com.example.notely.domain.AppSettings
import com.example.notely.ui.screens.NotesListScreen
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

/** Proves the UI harness itself works before anything is asserted with it. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenRenderTest {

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

    @Test
    fun theNotesListRendersANoteThatExists(): Unit = runBlocking {
        graph.notes.create(title = "Test note one", body = "synthetic body text for the screenshot")

        compose.setContent {
            NotelyTheme(settings = AppSettings()) {
                NotesListScreen(
                    viewModel = graph.notesViewModel(),
                    onOpenNote = {},
                    onNewNote = {},
                    onOpenSettings = {},
                    onOpenMenu = {}
                )
            }
        }

        compose.waitUntil(5_000) {
            compose.countWithText("Test note one") > 0
        }
        compose.onNodeWithText("Test note one").assertIsDisplayed()
        compose.saveScreenshot("01-notes-list")
    }
}


