package com.example.notely.ui

import androidx.compose.ui.test.junit4.createComposeRule
import com.example.notely.domain.AppSettings
import com.example.notely.domain.NoteColor
import com.example.notely.domain.NoteStyle
import com.example.notely.domain.ThemeMode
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

/**
 * Renders the real notes list with one note in every style, so the five styles can be compared
 * side by side before anyone commits to a design. Synthetic note text only.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StylePreviewTest {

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

    private fun seed(): Unit = runBlocking {
        // Created last-to-first, because the list shows the most recently edited note first.
        graph.notes.create(
            title = "Standup notes",
            body = "Ship the archive screen. Ask about the release key. Retro on Friday.",
            color = NoteColor.SLATE,
            style = NoteStyle.CLASSIC
        )
        graph.notes.create(
            title = "Idea: river loop",
            body = "Ride out at six, back before dark.",
            color = NoteColor.PERIWINKLE,
            style = NoteStyle.MINIMAL
        )
        graph.notes.create(
            title = "Weekend plan",
            body = "Saturday market in the morning, then the gallery. Dinner booked for eight.",
            color = NoteColor.CORAL,
            style = NoteStyle.FILLED
        )
        graph.notes.create(
            title = "Call the plumber",
            body = "Kitchen tap, Tuesday morning.",
            color = NoteColor.MINT,
            style = NoteStyle.OUTLINE
        )
        graph.notes.create(
            title = "Reading list",
            body = "The two long essays, then the short one on typography. Take notes on the second chapter.",
            color = NoteColor.SKY,
            style = NoteStyle.PAPER
        )
        graph.notes.create(
            title = "Groceries for the week",
            body = "Oats, milk, tomatoes, olive oil, coffee beans, lemons, yoghurt, bread.",
            color = NoteColor.LEMON,
            style = NoteStyle.CLASSIC
        )
        Unit
    }

    private fun render(mode: ThemeMode, name: String) = runBlocking {
        seed()
        compose.setContent {
            NotelyTheme(settings = AppSettings(themeMode = mode)) {
                NotesListScreen(
                    viewModel = graph.notesViewModel(),
                    onOpenNote = {},
                    onNewNote = {},
                    onOpenSettings = {},
                    onOpenMenu = {}
                )
            }
        }
        compose.waitUntil(8_000) {
            compose.onAllNodes(androidx.compose.ui.test.hasText("Groceries for the week"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        compose.waitForIdle()
        compose.saveScreenshot(name)
        Unit
    }

    @Test
    fun everyStyleRendersInLight() = render(ThemeMode.LIGHT, "styles-light")

    @Test
    fun everyStyleRendersInDark() = render(ThemeMode.DARK, "styles-dark")
}
