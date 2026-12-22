package com.example.notely

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.notely.data.local.NotelyDatabase
import com.example.notely.data.repository.NotesRepository
import com.example.notely.domain.Note
import com.example.notely.domain.SyncState
import com.example.notely.sync.ChangePage
import com.example.notely.sync.RemoteException
import com.example.notely.sync.RemoteFile
import com.example.notely.sync.RemoteNote
import com.example.notely.sync.RemoteStore
import com.example.notely.sync.SyncConfig
import com.example.notely.sync.SyncEngine
import com.example.notely.sync.SyncFailure
import com.example.notely.sync.SyncOutcome
import com.example.notely.sync.SyncStateStore
import com.example.notely.sync.TimeSource
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The state a phone carries into an upgrade, run through this build's sync: two notes 0.13 uploaded
 * and marked SYNCED, each pointing at a file in Drive that 0.13 wrote empty, and the page token 0.13
 * stored. That is exactly the state that was on his phone when 0.14 crashed, and none of it may
 * throw: the run has to come back as a plain failure he can read, with his notes still there.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UpgradeFrom013Test {

    private lateinit var database: NotelyDatabase
    private lateinit var notes: NotesRepository
    private lateinit var state: OldStateStore

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            NotelyDatabase::class.java
        ).allowMainThreadQueries().build()
        notes = NotesRepository(database.noteDao(), json)
        state = OldStateStore()
    }

    @After
    fun tearDown() {
        database.close()
    }

    /** The two notes 0.13 left behind, already synced to files that hold nothing. */
    private fun seedNotesFrom013() = runBlocking {
        notes.upsert(
            Note(
                id = "n1", title = "Roof repair", body = "Call the roofer about the leak",
                checklist = emptyList(), labels = emptyList(), pinned = false, archived = false,
                trashed = false, deletedAt = null,
                syncState = SyncState.SYNCED, remoteFileId = "file-empty-1", remoteVersion = "1000",
                createdAt = 1000, updatedAt = 2000
            )
        )
        notes.upsert(
            Note(
                id = "n2", title = "Trip", body = "Pack the charger",
                checklist = emptyList(), labels = emptyList(), pinned = false, archived = false,
                trashed = false, deletedAt = null,
                syncState = SyncState.SYNCED, remoteFileId = "file-empty-2", remoteVersion = "1000",
                createdAt = 1000, updatedAt = 2000
            )
        )
    }

    private fun engine() = SyncEngine(
        notes = notes,
        remote = EmptyFileRemote(),
        state = state,
        config = SyncConfig(),
        clock = object : TimeSource {
            override fun now(): Long = 5_000L
        }
    )

    @Test
    fun theFirstSyncAfterTheUpgradeFailsCleanlyAndKeepsBothNotes() = runBlocking {
        seedNotesFrom013()

        val outcome = engine().sync()

        assertTrue("a corrupt file must come back as a failure, not an exception", outcome is SyncOutcome.Failed)
        val failure = (outcome as SyncOutcome.Failed).failure
        assertTrue("the failure names the file that could not be read", failure is SyncFailure.CorruptFile)
        assertEquals(2, notes.all().size)
        assertEquals("Roof repair", notes.get("n1")?.title)
        assertEquals("Call the roofer about the leak", notes.get("n1")?.body)
        assertEquals("Pack the charger", notes.get("n2")?.body)
        assertEquals("a failed run must not stamp a last-synced time", 0L, state.current.lastSyncAt)
    }

    @Test
    fun theStoredPageTokenPathFailsCleanlyToo() = runBlocking {
        seedNotesFrom013()
        // 0.13 stored a page token, so this build takes the change-feed path, not the first-sync path.
        state.current = state.current.copy(pageToken = "token-from-0.13")

        val outcome = engine().sync()

        assertTrue(outcome is SyncOutcome.Failed)
        assertTrue((outcome as SyncOutcome.Failed).failure is SyncFailure.CorruptFile)
        assertEquals(2, notes.all().size)
        assertEquals(0L, state.current.lastSyncAt)
    }

    @Test
    fun aStoredPageTokenIsNotReplacedWhenTheRunFails() = runBlocking {
        seedNotesFrom013()
        state.current = state.current.copy(pageToken = "token-from-0.13")

        engine().sync()

        assertEquals("a failed pull must keep the token it started with", "token-from-0.13", state.current.pageToken)
    }

    /** Drive as 0.13 left it: every file it wrote is empty, so reading one cannot produce a note. */
    private class EmptyFileRemote : RemoteStore {
        private fun corrupt(fileId: String) = RemoteException(
            SyncFailure.CorruptFile(fileId, "Expected start of the object '{', but had 'EOF' instead")
        )

        override suspend fun listAll(): List<RemoteFile> {
            // The real DriveStore downloads each file and reports the empty one; nothing escapes.
            throw corrupt("file-empty-1")
        }

        override suspend fun download(fileId: String): RemoteFile? = throw corrupt(fileId)

        override suspend fun create(note: RemoteNote): RemoteFile = error("nothing to create here")

        override suspend fun update(fileId: String, note: RemoteNote): RemoteFile = error("nothing to update here")

        override suspend fun delete(fileId: String) = Unit

        override suspend fun startPageToken(): String = "token-new"

        override suspend fun changes(pageToken: String): ChangePage = throw corrupt("file-empty-1")
    }

    /** The state 0.13 stored: an account, a page token, a last run. */
    private class OldStateStore : SyncStateStore {
        var current = com.example.notely.sync.SyncState(
            accountEmail = "zeko@example.com",
            pageToken = null,
            lastSyncAt = 0L,
            lastOutcome = "ok"
        )

        override suspend fun read(): com.example.notely.sync.SyncState = current

        override suspend fun setAccount(email: String?) {
            current = current.copy(accountEmail = email)
        }

        override suspend fun setPageToken(token: String?) {
            current = current.copy(pageToken = token)
        }

        override suspend fun recordRun(finishedAt: Long, outcome: String) {
            current = current.copy(lastSyncAt = finishedAt, lastOutcome = outcome)
        }

        override suspend fun resetForNewAccount(email: String) {
            current = com.example.notely.sync.SyncState(accountEmail = email)
        }
    }
}
