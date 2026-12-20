package com.example.notely.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.notely.domain.AppSettings
import com.example.notely.domain.CardStyleId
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
 * Renders the editor wearing each card style, so the note that opens on ruled paper really is ruled
 * paper, and the one that opens in the terminal really is mono on dark green.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EditorStyleRenderTest {

    @get:Rule
    val compose = createComposeRule()

    private lateinit var graph: TestGraph

    private val styles = listOf(
        CardStyleId.BOLD_PASTEL,
        CardStyleId.PAPER_NOTE,
        CardStyleId.TERMINAL,
        CardStyleId.FROSTED_GLASS,
        CardStyleId.EDITORIAL,
        CardStyleId.AURORA_DARK
    )

    @Before
    fun setUp() {
        graph = TestGraph()
    }

    @After
    fun tearDown() {
        graph.close()
    }

    private fun renderEveryStyle(mode: ThemeMode) = runBlocking {
        var noteId by mutableStateOf("")
        compose.setContent {
            NotelyTheme(settings = AppSettings(themeMode = mode)) {
                if (noteId.isNotEmpty()) {
                    EditorScreen(
                        viewModel = graph.editorViewModel(noteId),
                        onBack = {},
                        onOpenSettings = {}
                    )
                }
            }
        }
        styles.forEach { style ->
            val id = graph.notes.create(
                title = "Roof repair",
                body = "Call the roofer back about the leak above the window. He said Tuesday morning, " +
                    "and to send a photo of the ceiling first."
            ).id
            graph.notes.setCardStyle(id, style.id)
            compose.runOnIdle { noteId = id }
            compose.waitForIdle()
            compose.waitUntil(5_000) { compose.countWithText("Roof repair") > 0 }
            compose.saveScreenshot("editor-" + mode.name.lowercase() + "-" + style.id)
        }
    }

    @Test
    fun everyEditorStyleRendersInLight() = renderEveryStyle(ThemeMode.LIGHT)

    @Test
    fun everyEditorStyleRendersInDark() = renderEveryStyle(ThemeMode.DARK)
}
