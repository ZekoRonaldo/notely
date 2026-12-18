package com.example.notely

import com.example.notely.domain.ChecklistItem
import com.example.notely.domain.Note
import com.example.notely.domain.NoteColor
import com.example.notely.domain.SyncState
import com.example.notely.sync.MergeAction
import com.example.notely.sync.MergeEngine
import com.example.notely.sync.RemoteNote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The merge rules on their own, with no database and no network. */
class SyncMergeTest {

    private fun note(
        id: String = "n1",
        title: String = "Title",
        body: String = "Body",
        updatedAt: Long = 1_000,
        syncState: SyncState = SyncState.SYNCED,
        remoteFileId: String? = "f1",
        trashed: Boolean = false
    ) = Note(
        id = id,
        title = title,
        body = body,
        checklist = emptyList(),
        color = NoteColor.DEFAULT,
        labels = emptyList(),
        pinned = false,
        archived = false,
        trashed = trashed,
        createdAt = 500,
        updatedAt = updatedAt,
        deletedAt = null,
        syncState = syncState,
        remoteFileId = remoteFileId,
        remoteVersion = null
    )

    private fun remote(
        id: String = "n1",
        title: String = "Title",
        body: String = "Body",
        updatedAt: Long = 1_000,
        deleted: Boolean = false
    ) = RemoteNote(id = id, title = title, body = body, updatedAt = updatedAt, deleted = deleted)

    @Test
    fun aNoteThisDeviceHasNeverSeenIsInserted() {
        val result = MergeEngine.merge(local = null, remote = remote(), remoteFileId = "f1", remoteModifiedAt = 1_000)
        assertEquals(MergeAction.INSERT_LOCAL, result.action)
        assertEquals("n1", result.note?.id)
        assertEquals(SyncState.SYNCED, result.note?.syncState)
        assertEquals("f1", result.note?.remoteFileId)
    }

    @Test
    fun aNewerRemoteCopyReplacesACleanLocalOne() {
        val result = MergeEngine.merge(note(updatedAt = 1_000), remote(updatedAt = 2_000), "f1", 2_000)
        assertEquals(MergeAction.UPDATE_LOCAL, result.action)
        assertEquals(2_000L, result.note?.updatedAt)
    }

    @Test
    fun anOlderRemoteCopyLeavesACleanLocalNoteAlone() {
        val result = MergeEngine.merge(note(updatedAt = 3_000), remote(updatedAt = 2_000), "f1", 2_000)
        assertEquals(MergeAction.NOTHING, result.action)
    }

    @Test
    fun aRemoteTombstoneRemovesACleanLocalNote() {
        val result = MergeEngine.merge(note(), remote(deleted = true), "f1", 2_000)
        assertEquals(MergeAction.DELETE_LOCAL, result.action)
    }

    @Test
    fun aRemoteTombstoneLosesToAnEditMadeHereAfterwards() {
        val result = MergeEngine.merge(
            note(updatedAt = 5_000, syncState = SyncState.DIRTY),
            remote(deleted = true, updatedAt = 2_000),
            "f1",
            2_000
        )
        assertEquals(MergeAction.KEEP_LOCAL_PUSH, result.action)
    }

    @Test
    fun aTombstoneForANoteWeNeverHadDoesNothing() {
        val result = MergeEngine.merge(null, remote(deleted = true), "f1", 2_000)
        assertEquals(MergeAction.NOTHING, result.action)
    }

    @Test
    fun aLocalEditNewerThanTheRemoteWins() {
        val result = MergeEngine.merge(
            note(updatedAt = 9_000, syncState = SyncState.DIRTY),
            remote(updatedAt = 4_000),
            "f1",
            4_000
        )
        assertEquals(MergeAction.KEEP_LOCAL_PUSH, result.action)
        assertNull(result.conflictCopy)
    }

    @Test
    fun aNewerRemoteEditWinsAndTheLocalVersionIsKeptAsAConflictCopy() {
        val result = MergeEngine.merge(
            note(title = "Shopping", updatedAt = 4_000, syncState = SyncState.DIRTY),
            remote(title = "Shopping", updatedAt = 9_000),
            "f1",
            9_000
        )
        assertEquals(MergeAction.REMOTE_WINS_WITH_CONFLICT, result.action)
        assertEquals(9_000L, result.note?.updatedAt)
        val copy = result.conflictCopy
        assertNotNull(copy)
        assertEquals("Shopping (Conflict copy)", copy?.title)
        assertTrue("the copy needs its own id", copy?.id != "n1")
        assertEquals(SyncState.DIRTY, copy?.syncState)
        assertNull("the copy has to be pushed as a new file", copy?.remoteFileId)
    }

    @Test
    fun aConflictCopyKeepsTheLosingContentIncludingTheChecklist() {
        val local = note(title = "Packing", body = "old", updatedAt = 4_000, syncState = SyncState.DIRTY)
            .copy(checklist = listOf(ChecklistItem(id = "c1", text = "Passport", checked = true)))
        val copy = MergeEngine.conflictCopyOf(local) { "new-id" }
        assertEquals("new-id", copy.id)
        assertEquals("old", copy.body)
        assertEquals(1, copy.checklist.size)
        assertTrue(copy.checklist.first().checked)
        assertTrue(copy.title.startsWith("Packing"))
    }

    @Test
    fun anUntitledNoteStillGetsAReadableConflictTitle() {
        assertEquals("Untitled (Conflict copy)", MergeEngine.conflictTitle(""))
    }
}
