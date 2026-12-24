package com.example.notely

import androidx.test.core.app.ApplicationProvider
import com.example.notely.ui.TestGraph
import com.example.notely.ui.styles.StyleCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The Plain style's five colours: that they are actually five different pages, that choosing one
 * reaches the note in the database rather than only the screen, and that a style chosen from inside
 * the editor is stored the same way.
 *
 * The first two of these fail on the code that shipped 0.27: every colour produced the same page,
 * which is why tapping the dots looked like nothing happened.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PlainColourTest {

    private lateinit var graph: TestGraph

    @Before
    fun setUp() {
        // The view model saves on its own scope, which needs a main dispatcher to run at all.
        Dispatchers.setMain(Dispatchers.Default)
        graph = TestGraph()
    }

    @After
    fun tearDown() {
        graph.close()
        Dispatchers.resetMain()
    }

    @Test
    fun theFiveColoursAreFiveDifferentPages() {
        val bases = (0..4).map { StyleCatalog.plainTinted(it).base }.toSet()
        assertEquals(5, bases.size)
    }

    @Test
    fun theFiveColoursAreFiveDifferentAccents() {
        val accents = (0..4).map { StyleCatalog.plainTinted(it).acc }.toSet()
        assertEquals(5, accents.size)
    }

    @Test
    fun choosingAColourStoresItOnTheNote() = runBlocking {
        val id = graph.notes.create(title = "Roof repair", body = "The leak is above the window.").id
        graph.notes.setCardStyle(id, "plain")
        val viewModel = graph.editorViewModel(id)
        // Wait for the note to load into the editor.
        repeat(50) {
            if (viewModel.state.value.loaded) return@repeat
            delay(50)
        }
        assertTrue("the editor loaded the note", viewModel.state.value.loaded)

        viewModel.setColor(3)
        // Autosave is debounced; give it longer than its delay.
        delay(1_500)

        val stored = graph.notes.get(id)
        assertEquals("the note itself is the new colour", 3, stored?.color)
    }

    @Test
    fun aStyleChosenInTheEditorIsStoredToo() = runBlocking {
        val id = graph.notes.create(title = "Roof repair", body = "The leak is above the window.").id
        val viewModel = graph.editorViewModel(id)
        repeat(50) {
            if (viewModel.state.value.loaded) return@repeat
            delay(50)
        }
        viewModel.setCardStyle("ticket")
        delay(1_500)
        assertEquals("ticket", graph.notes.get(id)?.cardStyle)
        assertNotEquals("plain", graph.notes.get(id)?.cardStyle)
    }
}
