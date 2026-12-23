package com.example.notely.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.example.notely.domain.AppSettings
import com.example.notely.domain.ThemeMode
import com.example.notely.ui.screens.EditorScreen
import com.example.notely.ui.screens.GalleryCaption
import com.example.notely.ui.screens.sampleFor
import com.example.notely.ui.styles.NoteCard
import com.example.notely.ui.styles.NoteCardCallbacks
import com.example.notely.ui.styles.StyleCatalog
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
 * Every style, its card and its real editor, labelled. The editor here is the shipped EditorScreen
 * with a real view model and a real database, not a preview of it: a picture of a style and the
 * screen a note opens into cannot disagree if the picture is the screen.
 *
 * One picture per style, not two. A note style carries its own page colour and does not change with
 * the app's light or dark theme: switching the theme only repaints the app chrome around the note,
 * which in this gallery is the caption band. Rendering the same style in both themes produced two
 * frames that differ only in those captions, which would have been a picture of a dark theme that
 * the styles do not have.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h1300dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LiveEditorGalleryTest {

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

    private fun render(mode: ThemeMode) = runBlocking {
        // One note per style, so each editor opens on a note that really carries that style.
        val noteIds = StyleCatalog.all.associate { tokens ->
            val note = graph.notes.create(
                title = "Roof repair",
                body = "Call the roofer back about the leak above the window. The damp patch has spread since Friday and the ceiling is soft to the touch.",
                labels = listOf("Home")
            )
            graph.notes.setCardStyle(note.id, tokens.id)
            tokens.id to note.id
        }

        var current by mutableStateOf(StyleCatalog.all.first().id)
        compose.setContent {
            NotelyTheme(settings = AppSettings(themeMode = mode)) {
                val tokens = StyleCatalog.require(current)
                val viewModel = remember(current) { graph.editorViewModel(noteIds.getValue(current)) }
                Column(Modifier.background(MaterialTheme.colorScheme.background)) {
                    GalleryCaption("${tokens.label}  ·  card", emphasis = true)
                    NoteCard(
                        data = sampleFor(tokens),
                        callbacks = NoteCardCallbacks(onClick = {}, onLongClick = {})
                    )
                    GalleryCaption("${tokens.label}  ·  editor", emphasis = true)
                    Box(Modifier.height(560.dp)) {
                        EditorScreen(viewModel = viewModel, onBack = {}, onOpenSettings = {})
                    }
                }
            }
        }

        StyleCatalog.all.forEach { tokens ->
            compose.runOnIdle { current = tokens.id }
            compose.waitForIdle()
            compose.waitUntil(5_000) { compose.countWithText("Roof repair") > 0 }
            compose.saveScreenshot("style-" + tokens.id)
        }
    }

    @Test
    fun everyStyle() = render(ThemeMode.LIGHT)
}
