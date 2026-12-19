package com.example.notely.ui

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.notely.domain.AppSettings
import com.example.notely.domain.NoteColor
import com.example.notely.domain.NoteStyle
import com.example.notely.ui.screens.EditorScreen
import com.example.notely.ui.theme.NotelyTheme
import com.example.notely.vm.EditorViewModel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Drives the editor the way he did: open the note, open the sheet with the pencil, tap a swatch, press
 * Done, and then check the note actually carries it.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EditorPaletteUiTest {

    @get:Rule
    val compose = createComposeRule()

    private lateinit var graph: TestGraph
    private lateinit var noteId: String
    private lateinit var editor: MutableState<EditorViewModel>

    @Before
    fun setUp(): Unit = runBlocking {
        graph = TestGraph()
        noteId = graph.notes.create(title = "Journal", body = "Three things from today").id
    }

    @After
    fun tearDown() {
        graph.close()
    }

    /** One setContent for the whole test; [reopen] swaps in a fresh view model, like leaving and coming back. */
    private fun openEditor() {
        editor = mutableStateOf(graph.editorViewModel(noteId))
        compose.setContent {
            NotelyTheme(settings = AppSettings()) {
                key(editor.value) {
                    EditorScreen(viewModel = editor.value, onBack = {}, onOpenSettings = {})
                }
            }
        }
        compose.waitForIdle()
    }

    private fun reopenEditor() {
        compose.runOnIdle { editor.value = graph.editorViewModel(noteId) }
        compose.waitForIdle()
    }

    private fun readColor(): NoteColor? = runBlocking { graph.notes.get(noteId)?.color }

    private fun readStyle(): NoteStyle? = runBlocking { graph.notes.get(noteId)?.style }

    /**
     * The editor autosaves on the main thread, so the test lets the main thread run and then reads the
     * database, instead of blocking the main thread inside a wait and deadlocking the save.
     */
    private fun awaitDatabase(what: String, check: suspend () -> Boolean) {
        val deadline = System.currentTimeMillis() + 8_000
        while (true) {
            compose.waitForIdle()
            if (runBlocking { check() }) return
            if (System.currentTimeMillis() > deadline) throw AssertionError("the database never got the $what")
            compose.mainClock.advanceTimeBy(200)
        }
    }

    private fun openSheet() {
        compose.onNodeWithContentDescription("Note colour").performClick()
        compose.waitUntil(5_000) { compose.countWithText("Style") > 0 }
    }

    @Test
    fun thePencilOpensTheSheetAndASwatchTapMovesTheRing(): Unit = runBlocking {
        openEditor()
        openSheet()

        compose.onNodeWithText("Style").assertIsDisplayed()
        compose.onNodeWithContentDescription("Colour Coral").performScrollTo().assertIsDisplayed()
        compose.saveScreenshot("02-palette-sheet-open")

        compose.onNodeWithContentDescription("Colour Coral").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Colour Coral").assertIsSelected()
        compose.onNodeWithText("Done").performScrollTo().performClick()
        awaitDatabase("colour") { graph.notes.get(noteId)?.color == NoteColor.CORAL }
        assertEquals("the note behind must take the colour too", NoteColor.CORAL, graph.notes.get(noteId)?.color)
        compose.saveScreenshot("03-palette-coral-selected")
    }

    @Test
    fun doneCommitsTheColourAndItSurvivesReopeningTheNote(): Unit = runBlocking {
        openEditor()
        openSheet()

        compose.onNodeWithContentDescription("Colour Sage").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Done").performScrollTo().performClick()
        awaitDatabase("colour") { graph.notes.get(noteId)?.color == NoteColor.SAGE }

        assertEquals(NoteColor.SAGE, readColor())

        // Reopening the note reads it back from the database through a brand new view model.
        reopenEditor()
        openSheet()
        compose.onNodeWithContentDescription("Colour Sage").performScrollTo().assertIsSelected()
    }

    @Test
    fun everyStyleCanBeChosenAndSticks(): Unit = runBlocking {
        openEditor()
        openSheet()

        NoteStyle.entries.forEach { style ->
            compose.onNodeWithText(style.label).performScrollTo().performClick()
            compose.waitForIdle()
            compose.onNodeWithText(style.label).assertIsSelected()
            compose.onNodeWithText("Done").performScrollTo().performClick()
            awaitDatabase("style") { graph.notes.get(noteId)?.style == style }
            assertEquals(style, readStyle())
            // A brand new view model, reading the style back out of the database.
            reopenEditor()
            openSheet()
            compose.onNodeWithText(style.label).performScrollTo().assertIsSelected()
        }
        compose.saveScreenshot("04-style-filled-selected")
    }
}

internal fun androidx.compose.ui.test.junit4.ComposeContentTestRule.countWithText(text: String): Int =
    onAllNodes(androidx.compose.ui.test.hasText(text)).fetchSemanticsNodes().size
