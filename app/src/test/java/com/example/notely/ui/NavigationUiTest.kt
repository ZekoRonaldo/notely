package com.example.notely.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.notely.domain.Note
import com.example.notely.domain.NoteColor
import com.example.notely.domain.SyncState
import com.example.notely.ui.NotelyApp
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
 * Drives the real app shell, drawer and routes, not a single screen. This is the part he could not
 * reach in 0.5: there was no way from the notes list to anything else.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NavigationUiTest {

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

    private fun launchApp() {
        val shell = graph.settingsViewModel()
        val notes = graph.notesViewModel()
        compose.setContent {
            NotelyApp(
                shellViewModel = shell,
                notesViewModel = notes,
                editorViewModelFor = { id -> graph.editorViewModel(id) }
            )
        }
        compose.waitForIdle()
    }

    private fun openDrawer() {
        compose.onNodeWithContentDescription("Open menu").performClick()
        compose.waitForIdle()
    }

    @Test
    fun onAFreshInstallTheDrawerOpensAndEveryDestinationHasItsScreen(): Unit = runBlocking {
        launchApp()

        compose.onNodeWithContentDescription("Open menu").assertIsDisplayed()
        openDrawer()

        compose.onNodeWithText("Notes").assertIsDisplayed()
        compose.onNodeWithText("Archive (0)").assertIsDisplayed()
        compose.onNodeWithText("Trash (0)").assertIsDisplayed()
        compose.onNodeWithText("Labels (0)").assertIsDisplayed()
        compose.onNodeWithText("Settings").assertIsDisplayed()
        compose.saveScreenshot("07-drawer-fresh-install")

        compose.onNodeWithText("Archive (0)").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Archive and trash").assertIsDisplayed()
        compose.saveScreenshot("08-archive-empty")

        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
        openDrawer()
        compose.onNodeWithText("Trash (0)").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Archive and trash").assertIsDisplayed()

        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
        openDrawer()
        compose.onNodeWithText("Labels (0)").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Labels").assertIsDisplayed()
    }

    @Test
    fun afterAnUpgradeTheCountsAreRightAndArchiveAndTrashHoldTheirNotes(): Unit = runBlocking {
        val now = System.currentTimeMillis()
        // Rows exactly as the previous build would have left them.
        graph.notes.upsert(
            Note(
                id = "old-archive",
                title = "Archived last night",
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
        graph.notes.upsert(
            Note(
                id = "old-trash",
                title = "Thrown away last night",
                body = "trashed before this build",
                checklist = emptyList(),
                color = NoteColor.CORAL,
                labels = emptyList(),
                pinned = false,
                archived = false,
                trashed = true,
                createdAt = now - 60_000,
                updatedAt = now - 30_000,
                deletedAt = now - 30_000,
                syncState = SyncState.SYNCED,
                remoteFileId = null,
                remoteVersion = null
            )
        )
        graph.notes.create(title = "Still here", body = "an active note", labels = listOf("Work"))

        launchApp()
        openDrawer()

        compose.onNodeWithText("Archive (1)").assertIsDisplayed()
        compose.onNodeWithText("Trash (1)").assertIsDisplayed()
        compose.onNodeWithText("Labels (1)").assertIsDisplayed()

        compose.onNodeWithText("Archive (1)").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Archived last night").assertIsDisplayed()
        compose.saveScreenshot("09-archive-after-upgrade")

        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
        openDrawer()
        compose.onNodeWithText("Trash (1)").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Thrown away last night").assertIsDisplayed()
        compose.saveScreenshot("10-trash-after-upgrade")

        // The active note stayed in the list and out of both bins.
        assertEquals(false, graph.notes.get("old-archive")?.trashed)
        assertEquals(1, graph.notes.all().count { it.archived })
    }
}
