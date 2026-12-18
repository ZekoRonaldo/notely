package com.example.notely

import com.example.notely.domain.ChecklistItem
import com.example.notely.domain.Note
import com.example.notely.domain.NoteColor
import com.example.notely.domain.SyncState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteModelTest {

    private fun note(
        title: String = "",
        body: String = "",
        checklist: List<ChecklistItem> = emptyList()
    ) = Note(
        id = "1",
        title = title,
        body = body,
        checklist = checklist,
        color = NoteColor.DEFAULT,
        labels = emptyList(),
        pinned = false,
        archived = false,
        trashed = false,
        createdAt = 0,
        updatedAt = 0,
        deletedAt = null,
        syncState = SyncState.DIRTY,
        remoteFileId = null,
        remoteVersion = null
    )

    @Test
    fun aNoteWithNothingInItIsEmpty() {
        assertTrue(note().isEmpty)
        assertFalse(note(title = "x").isEmpty)
        assertFalse(note(body = "y").isEmpty)
        assertFalse(note(checklist = listOf(ChecklistItem("1", "z"))).isEmpty)
    }

    @Test
    fun previewFallsBackFromBodyToChecklist() {
        assertEquals("some body", note(body = "some body").preview())
        val withChecklist = note(checklist = listOf(ChecklistItem("1", "milk", true), ChecklistItem("2", "bread")))
        assertEquals("[x] milk  [ ] bread", withChecklist.preview())
        assertEquals("", note().preview())
    }

    @Test
    fun wordAndCharacterCountsIgnoreExtraWhitespace() {
        val n = note(title = "Two words", body = "  three   more  ")
        assertEquals(4, n.wordCount())
        assertEquals("Two words".length + "  three   more  ".length, n.charCount())
    }
}
