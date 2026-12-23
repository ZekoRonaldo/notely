package com.example.notely.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performTextInput
import com.example.notely.domain.AppSettings
import com.example.notely.domain.EditorTextSize
import com.example.notely.domain.FormattingBarMode
import com.example.notely.domain.ThemeMode
import com.example.notely.ui.screens.EditorScreen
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
 * The "Show formatting bar" setting, driven on the real editor: with "only while a selection exists"
 * the bar is gone, and flipping it back while the note is open brings it back without reopening.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EditorSettingsUiTest {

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

    private fun openEditor(body: String = "Call the roofer back about the leak above the window.") = runBlocking {
        var noteId by mutableStateOf("")
        compose.setContent {
            NotelyTheme(settings = AppSettings(themeMode = ThemeMode.LIGHT)) {
                if (noteId.isNotEmpty()) {
                    EditorScreen(viewModel = graph.editorViewModel(noteId), onBack = {}, onOpenSettings = {})
                }
            }
        }
        val id = graph.notes.create(
            title = "Roof repair",
            body = body,
            labels = listOf("Home")
        ).id
        graph.notes.setCardStyle(id, "frosted_glass")
        compose.runOnIdle { noteId = id }
        compose.waitForIdle()
        compose.waitUntil(5_000) { compose.countWithText("Roof repair") > 0 }
    }

    @Test
    fun theBarIsGoneWhenItIsSetToAppearOnlyWithASelection() {
        runBlocking { graph.settings.setFormattingBarMode(FormattingBarMode.ON_SELECTION) }
        openEditor()
        assertEquals(0, compose.countWithText("Aa"))
    }

    @Test
    fun theBarIsThereByDefault() {
        openEditor()
        compose.waitUntil(5_000) { compose.countWithText("Aa") > 0 }
    }

    @Test
    fun withShortcutsOffTheMarkersStayLiteral() {
        runBlocking { graph.settings.setMarkdownShortcuts(false) }
        openEditor(body = "")
        // The body field is the second one on screen; the title is the first.
        val field = compose.onAllNodes(hasSetTextAction())[1]
        field.performTextInput("# ")
        compose.waitForIdle()
        field.performTextInput("Roof")
        compose.waitForIdle()
        compose.waitUntil(5_000) { compose.countWithText("# Roof") > 0 }
        assertEquals(0, compose.countWithText("Roof"))
    }

    @Test
    fun withShortcutsOnTheMarkerIsConsumed() {
        openEditor(body = "")
        val field = compose.onAllNodes(hasSetTextAction())[1]
        field.performTextInput("# ")
        compose.waitForIdle()
        field.performTextInput("Roof")
        compose.waitForIdle()
        compose.waitUntil(5_000) { compose.countWithText("Roof") > 0 }
        assertEquals(0, compose.countWithText("# Roof"))
    }

    @Test
    fun aLargeTextSizeDrawsALargerBody() {
        runBlocking { graph.settings.setEditorTextSize(EditorTextSize.LARGE) }
        openEditor()
        compose.waitUntil(5_000) { compose.countWithText("Roof repair") > 0 }
        compose.saveScreenshot("editor-text-large")
    }

    @Test
    fun aSmallTextSizeDrawsASmallerBody() {
        runBlocking { graph.settings.setEditorTextSize(EditorTextSize.SMALL) }
        openEditor()
        compose.waitUntil(5_000) { compose.countWithText("Roof repair") > 0 }
        compose.saveScreenshot("editor-text-small")
    }

    @Test
    fun flippingTheSettingWhileTheNoteIsOpenBringsTheBarBack() {
        runBlocking { graph.settings.setFormattingBarMode(FormattingBarMode.ON_SELECTION) }
        openEditor()
        assertEquals(0, compose.countWithText("Aa"))
        runBlocking { graph.settings.setFormattingBarMode(FormattingBarMode.ALWAYS) }
        compose.waitUntil(5_000) { compose.countWithText("Aa") > 0 }
    }
}
