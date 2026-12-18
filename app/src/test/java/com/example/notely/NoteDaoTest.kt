package com.example.notely

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.notely.data.local.NoteDao
import com.example.notely.data.local.NoteEntity
import com.example.notely.data.local.NotelyDatabase
import com.example.notely.domain.ChecklistItem
import com.example.notely.domain.Note
import com.example.notely.domain.NoteColor
import com.example.notely.domain.SyncState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NoteDaoTest {

    private lateinit var database: NotelyDatabase
    private lateinit var dao: NoteDao
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            NotelyDatabase::class.java
        ).allowMainThreadQueries().build()
        dao = database.noteDao()
    }

    @After
    fun tearDown() = database.close()

    private fun note(
        id: String,
        title: String = "Title $id",
        body: String = "",
        labels: List<String> = emptyList(),
        pinned: Boolean = false,
        archived: Boolean = false,
        trashed: Boolean = false,
        updatedAt: Long = 1_000L,
        deletedAt: Long? = null,
        checklist: List<ChecklistItem> = emptyList()
    ) = NoteEntity.fromDomain(
        Note(
            id = id,
            title = title,
            body = body,
            checklist = checklist,
            color = NoteColor.SKY,
            labels = labels,
            pinned = pinned,
            archived = archived,
            trashed = trashed,
            createdAt = 1_000L,
            updatedAt = updatedAt,
            deletedAt = deletedAt,
            syncState = SyncState.DIRTY,
            remoteFileId = null,
            remoteVersion = null
        ),
        json
    )

    @Test
    fun activeNotesExcludeArchivedAndTrashed() = runTest {
        dao.upsert(note("a"))
        dao.upsert(note("b", archived = true))
        dao.upsert(note("c", trashed = true))

        val active = dao.observeActive().first()
        assertEquals(listOf("a"), active.map { it.id })
        assertEquals(listOf("b"), dao.observeArchived().first().map { it.id })
        assertEquals(listOf("c"), dao.observeTrash().first().map { it.id })
    }

    @Test
    fun pinnedNotesComeFirstThenNewest() = runTest {
        dao.upsert(note("old", updatedAt = 100L))
        dao.upsert(note("new", updatedAt = 300L))
        dao.upsert(note("pinned", pinned = true, updatedAt = 1L))

        val order = dao.observeActive().first().map { it.id }
        assertEquals(listOf("pinned", "new", "old"), order)
    }

    @Test
    fun searchMatchesTitleBodyAndLabels() = runTest {
        dao.upsert(note("a", title = "Shopping list", body = "milk and bread"))
        dao.upsert(note("b", title = "Ideas", body = "an app for the TV", labels = listOf("work")))

        assertEquals(listOf("a"), dao.search("milk").first().map { it.id })
        assertEquals(listOf("b"), dao.search("work").first().map { it.id })
        assertEquals(listOf("a"), dao.search("shopping").first().map { it.id })
        assertTrue(dao.search("nothing-matches").first().isEmpty())
    }

    @Test
    fun pendingSyncFindsOnlyUnsyncedRows() = runTest {
        dao.upsert(note("dirty"))
        val synced = note("clean").copy(syncState = SyncState.SYNCED.name)
        dao.upsert(synced)

        assertEquals(listOf("dirty"), dao.getPendingSync().map { it.id })
    }

    @Test
    fun purgeRemovesOnlyTrashOlderThanTheCutoff() = runTest {
        val old = 1_000L
        val recent = 9_000L
        dao.upsert(note("old", trashed = true, deletedAt = old))
        dao.upsert(note("recent", trashed = true, deletedAt = recent))
        dao.upsert(note("alive"))

        dao.purgeTrashedOlderThan(5_000L)

        val ids = dao.observeTrash().first().map { it.id }
        assertEquals(listOf("recent"), ids)
        assertNull(dao.getById("old"))
        assertEquals(2, dao.count())
    }

    @Test
    fun checklistAndLabelsSurviveTheRoundTrip() = runTest {
        val checklist = listOf(
            ChecklistItem(id = "1", text = "milk", checked = true),
            ChecklistItem(id = "2", text = "bread", checked = false)
        )
        dao.upsert(note("c", checklist = checklist, labels = listOf("home", "errands")))

        val stored = dao.getById("c")!!.toDomain(json)
        assertEquals(checklist, stored.checklist)
        assertEquals(listOf("home", "errands"), stored.labels)
        assertEquals(NoteColor.SKY, stored.color)
    }
}
