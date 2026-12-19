package com.example.notely.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.notely.domain.AppSettings
import com.example.notely.domain.Note
import com.example.notely.domain.NoteColor
import com.example.notely.domain.SyncState
import com.example.notely.ui.screens.LibraryScreen
import com.example.notely.ui.theme.NotelyTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Archive and trash, driven on screen: a note archived before this build must appear in the new
 * Archive screen, and restoring must put it back in the list.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ArchiveTrashUiTest {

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

    /** A row exactly as the previous build would have left it: archived, but written by older code. */
    private fun archivedByAnOlderBuild(id: String, title: String) = runBlocking {
        graph.notes.upsert(
            Note(
                id = id,
                title = title,
                body = "archived before this build",
                checklist = emptyList(),
                color = NoteColor.SKY,
                labels = emptyList(),
                pinned = false,
                archived = true,
                trashed = false,
                createdAt = 1_000,
                updatedAt = 2_000,
                deletedAt = null,
                syncState = SyncState.SYNCED,
                remoteFileId = null,
                remoteVersion = null
            )
        )
    }

    private fun showLibrary(tab: Int, onOpenNote: (String) -> Unit = {}) {
        val vm = graph.notesViewModel()
        compose.setContent {
            NotelyTheme(settings = AppSettings()) {
                LibraryScreen(viewModel = vm, onBack = {}, onOpenNote = onOpenNote, initialTab = tab)
            }
        }
        compose.waitForIdle()
    }

    /** The screens write on the main thread, so the test idles the main thread and then reads the database. */
    private fun awaitDatabase(what: String, check: suspend () -> Boolean) {
        val deadline = System.currentTimeMillis() + 8_000
        while (true) {
            compose.waitForIdle()
            if (runBlocking { check() }) return
            if (System.currentTimeMillis() > deadline) throw AssertionError("the database never got the $what")
            compose.mainClock.advanceTimeBy(200)
        }
    }

    @Test
    fun aNoteArchivedByTheOldBuildShowsInTheArchiveScreen() {
        archivedByAnOlderBuild("old-1", "Archived last night")
        showLibrary(tab = 0)

        compose.waitUntil(5_000) { compose.countWithText("Archived last night") > 0 }
        compose.onNodeWithText("Archived last night").assertIsDisplayed()
        compose.onNodeWithText("Archive (1)").assertIsDisplayed()
        compose.saveScreenshot("05-archive-screen-with-old-note")
    }

    @Test
    fun restoringFromArchivePutsTheNoteBackInTheList(): Unit = runBlocking {
        archivedByAnOlderBuild("old-2", "Bring me back")
        showLibrary(tab = 0)
        compose.waitUntil(5_000) { compose.countWithText("Bring me back") > 0 }

        compose.onNodeWithText("Unarchive").performClick()
        // The unarchive runs on the main thread; let it run, then read the database.
        awaitDatabase("unarchive") { graph.notes.get("old-2")?.archived == false }

        val note = graph.notes.get("old-2")
        assertNotNull("unarchive must not delete the note", note)
        assertEquals(false, note?.archived)
        assertTrue("it belongs in the active list again", graph.notes.all().any { it.id == "old-2" && !it.archived && !it.trashed })
    }

    @Test
    fun aTrashedNoteAppearsInTrashAndRestores(): Unit = runBlocking {
        val created = graph.notes.create(title = "Throwaway", body = "temporary")
        graph.notes.trash(created.id)

        showLibrary(tab = 1)
        compose.waitUntil(5_000) { compose.countWithText("Throwaway") > 0 }
        compose.onNodeWithText("Throwaway").assertIsDisplayed()
        compose.saveScreenshot("06-trash-screen-with-note")

        compose.onNodeWithText("Restore").performClick()
        awaitDatabase("restore") { graph.notes.get(created.id)?.trashed == false }

        val restored = graph.notes.get(created.id)
        assertNotNull(restored)
        assertEquals(false, restored?.trashed)
        assertNull(restored?.deletedAt)
    }

    @Test
    fun aNoteTrashedLongAgoIsStillThereWhenTheTrashIsOpened(): Unit = runBlocking {
        // Old trash used to be deleted the moment the trash screen opened. Nothing goes until he says so.
        val created = graph.notes.create(title = "Old but mine", body = "trashed forty days ago")
        graph.notes.trash(created.id)
        val fortyDaysAgo = System.currentTimeMillis() - 40L * 24 * 60 * 60 * 1000
        graph.notes.upsert(graph.notes.get(created.id)!!.copy(deletedAt = fortyDaysAgo, updatedAt = fortyDaysAgo))

        showLibrary(tab = 1)
        compose.waitUntil(5_000) { compose.countWithText("Old but mine") > 0 }
        compose.onNodeWithText("Old but mine").assertIsDisplayed()
        assertNotNull("nothing in the trash may be deleted without an explicit action", graph.notes.get(created.id))
    }

    @Test
    fun emptyingTheTrashAsksFirstAndCancelKeepsEverything(): Unit = runBlocking {
        val one = graph.notes.create(title = "First to go", body = "x")
        val two = graph.notes.create(title = "Second to go", body = "y")
        graph.notes.trash(one.id)
        graph.notes.trash(two.id)

        showLibrary(tab = 1)
        compose.waitUntil(5_000) { compose.countWithText("First to go") > 0 }

        compose.onNodeWithText("Empty trash").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Empty the trash?").assertIsDisplayed()
        compose.saveScreenshot("11-empty-trash-asks-first")

        compose.onNodeWithText("Cancel").performClick()
        compose.waitForIdle()
        assertNotNull("cancelling must keep both notes", graph.notes.get(one.id))
        assertNotNull("cancelling must keep both notes", graph.notes.get(two.id))

        compose.onNodeWithText("Empty trash").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Delete for good").performClick()
        awaitDatabase("empty trash") { graph.notes.get(one.id) == null && graph.notes.get(two.id) == null }

        assertNull(graph.notes.get(one.id))
        assertNull(graph.notes.get(two.id))
    }

    @Test
    fun deleteForeverOnlyHappensWhenTheButtonIsPressed(): Unit = runBlocking {
        val created = graph.notes.create(title = "Doomed", body = "x")
        graph.notes.trash(created.id)

        showLibrary(tab = 1)
        compose.waitUntil(5_000) { compose.countWithText("Doomed") > 0 }
        assertNotNull("opening the trash must not delete anything", graph.notes.get(created.id))

        compose.onNodeWithContentDescription("Delete forever").performClick()
        awaitDatabase("delete") { graph.notes.get(created.id) == null }

        assertNull("delete forever removes it", graph.notes.get(created.id))
    }
}


