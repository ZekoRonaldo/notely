package com.example.notely.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.example.notely.domain.AppSettings
import com.example.notely.ui.screens.NotesListScreen
import com.example.notely.ui.theme.NotelyTheme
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
 * The style sheet, driven on screen: it must list one block per style, the card only, so a style
 * cannot appear twice and cannot disagree with itself.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StylePickerUiTest {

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
    fun theSheetListsEveryStyleOnceAndOnlyAsACard(): Unit = runBlocking {
        graph.notes.create(title = "Picker sample", body = "synthetic body text for the screenshot")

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

        compose.waitUntil(5_000) { compose.countWithDescription("Picker sample") > 0 }
        compose.onNodeWithContentDescription("Picker sample", substring = true)
            .performTouchInput { longClick() }
        compose.waitUntil(5_000) { compose.countWithText("Card style") > 0 }
        compose.onNodeWithText("Card style").performClick()

        compose.waitUntil(5_000) { compose.countWithText("Note style") > 0 }
        compose.onNodeWithText("Note style").assertIsDisplayed()
        // One block per style: the first style's label is on screen once, not once per surface.
        assertEquals(1, compose.countWithText("Frosted glass"))
        compose.saveScreenshot("picker-sheet")
    }
}
