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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The sync engine against a real database and a fake Drive: what gets pushed, what gets pulled, how
 * conflicts and tombstones land, and what happens when Google says no. No account and no network.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SyncEngineTest {

    private lateinit var database: NotelyDatabase
    private lateinit var notes: NotesRepository
    private lateinit var remote: FakeRemoteStore
    private lateinit var state: InMemorySyncStateStore
    private lateinit var engine: SyncEngine

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            NotelyDatabase::class.java
        ).allowMainThreadQueries().build()
        notes = NotesRepository(database.noteDao(), json)
        remote = FakeRemoteStore()
        state = InMemorySyncStateStore()
        engine = engine(configured = true)
    }

    @After
    fun tearDown() = database.close()

    private fun engine(configured: Boolean): SyncEngine {
        val config = object : SyncConfig() {
            override val webClientId: String = if (configured) "test-client-id.apps.googleusercontent.com" else ""
            override val driveScope: String = "https://www.googleapis.com/auth/drive.appdata"
        }
        return SyncEngine(notes, remote, state, config, object : TimeSource {
            override fun now(): Long = 50_000L
        })
    }

    @Test
    fun theFirstSyncPushesEveryNoteAndStoresAPageToken() = runBlocking {
        notes.create(title = "One", body = "first")
        notes.create(title = "Two", body = "second")

        val outcome = engine.sync()

        assertTrue(outcome is SyncOutcome.Success)
        assertEquals(2, (outcome as SyncOutcome.Success).pushed)
        assertEquals(2, remote.files.size)
        val stored = notes.all()
        assertEquals(2, stored.size)
        assertTrue("every note should now be clean", stored.all { it.syncState == SyncState.SYNCED })
        assertTrue("every note should know its file", stored.all { it.remoteFileId != null })
        assertEquals("token-0", state.current.pageToken)
    }

    @Test
    fun theFirstSyncPullsNotesThatOnlyExistInDrive() = runBlocking {
        remote.put(RemoteNote(id = "remote-1", title = "From the other phone", body = "hello", updatedAt = 900), 900)

        val outcome = engine.sync()

        assertTrue(outcome is SyncOutcome.Success)
        val pulled = notes.get("remote-1")
        assertNotNull(pulled)
        assertEquals("From the other phone", pulled?.title)
        assertEquals(SyncState.SYNCED, pulled?.syncState)
    }

    @Test
    fun aNoteKnownOnBothSidesIsNotDuplicated() = runBlocking {
        notes.create(title = "Shared", body = "old").let { created ->
            notes.markSynced(created.id, "file-shared", "900")
            // The other device edited it after this one last did.
            val remoteTime = notes.get(created.id)!!.updatedAt + 60_000
            remote.put(RemoteNote(id = created.id, title = "Shared", body = "newer", updatedAt = remoteTime), remoteTime)
            remote.renameFile("file-shared")
        }

        engine.sync()

        assertEquals("one note, not two", 1, notes.all().size)
        assertEquals("newer", notes.all().first().body)
    }

    @Test
    fun aNewerRemoteEditWinsAndTheLocalVersionSurvivesAsAConflictCopy() = runBlocking {
        val local = notes.create(title = "Groceries", body = "my list")
        notes.markSynced(local.id, "file-g", "900")
        // Edited here, but the other device was later still.
        val dirty = notes.get(local.id)!!.copy(body = "my list, edited", updatedAt = 2_000, syncState = SyncState.DIRTY)
        notes.upsert(dirty)
        remote.put(RemoteNote(id = local.id, title = "Groceries", body = "their list", updatedAt = 9_000), 9_000)
        remote.renameFile("file-g")

        engine.sync()

        val all = notes.all()
        assertEquals("the note plus the conflict copy", 2, all.size)
        assertEquals("their list", notes.get(local.id)!!.body)
        val copy = all.first { it.id != local.id }
        assertTrue(copy.title.endsWith("(Conflict copy)"))
        assertEquals("my list, edited", copy.body)
        assertTrue("the conflict copy is pushed too", remote.files.size >= 2)
    }

    @Test
    fun aLocalEditNewerThanTheRemoteIsPushedInstead() = runBlocking {
        val local = notes.create(title = "Groceries", body = "my list")
        notes.markSynced(local.id, "file-g", "900")
        notes.upsert(notes.get(local.id)!!.copy(body = "mine, and later", updatedAt = 9_000, syncState = SyncState.DIRTY))
        remote.put(RemoteNote(id = local.id, title = "Groceries", body = "theirs", updatedAt = 2_000), 2_000)
        remote.renameFile("file-g")

        engine.sync()

        assertEquals(1, notes.all().size)
        assertEquals("mine, and later", remote.files["file-g"]?.note?.body)
    }

    @Test
    fun aRemoteTombstoneDeletesACleanLocalNote() = runBlocking {
        val local = notes.create(title = "Old", body = "gone")
        notes.markSynced(local.id, "file-old", "900")
        remote.put(RemoteNote(id = local.id, title = "Old", deleted = true, updatedAt = 4_000), 4_000)

        engine.sync()

        assertNull(notes.get(local.id))
    }

    @Test
    fun aRemoteDeleteLosesToAnEditMadeHereAfterwards() = runBlocking {
        val local = notes.create(title = "Keep me", body = "still here")
        notes.markSynced(local.id, "file-k", "900")
        notes.upsert(notes.get(local.id)!!.copy(body = "edited after the delete", updatedAt = 9_000, syncState = SyncState.DIRTY))
        remote.put(RemoteNote(id = local.id, title = "Keep me", deleted = true, updatedAt = 4_000), 4_000)
        remote.renameFile("file-k")

        engine.sync()

        val kept = notes.get(local.id)
        assertNotNull(kept)
        assertEquals("edited after the delete", kept?.body)
        assertEquals(false, remote.files["file-k"]?.note?.deleted)
    }

    @Test
    fun deletingANotePushesATombstoneAndRemovesItHere() = runBlocking {
        val local = notes.create(title = "Throw away", body = "x")
        engine.sync()
        val fileId = notes.get(local.id)!!.remoteFileId!!

        notes.trash(local.id)
        engine.sync()

        assertNull(notes.get(local.id))
        assertTrue("the file stays as a tombstone", remote.files.containsKey(fileId))
        assertEquals(true, remote.files[fileId]?.note?.deleted)
    }

    @Test
    fun everyRunLooksAtTheWholeFolderAndAsksForChangesWhenItHasAToken() = runBlocking {
        notes.create(title = "One", body = "first")
        engine.sync()
        engine.sync()

        // The listing is the authority on what exists: a feed alone can never report a file that
        // was deleted behind the app's back. The feed is asked as well, for removals.
        assertEquals("every run lists the folder", 2, remote.listAllCalls)
        assertTrue("a stored token means the feed is asked too", remote.changesCalls >= 1)
    }

    @Test
    fun oneNoteFailingLeavesItDirtyAndDoesNotStopTheRest() = runBlocking {
        val good = notes.create(title = "Fine", body = "a")
        val bad = notes.create(title = "Fails", body = "b")
        remote.failOnNoteId = bad.id

        val outcome = engine.sync()

        assertTrue(outcome is SyncOutcome.PartlyDone)
        assertEquals(SyncState.SYNCED, notes.get(good.id)?.syncState)
        assertEquals("the failed note stays dirty for the next run", SyncState.DIRTY, notes.get(bad.id)?.syncState)
    }

    @Test
    fun aRateLimitedAnswerIsReportedAndNothingIsLost() = runBlocking {
        notes.create(title = "Waiting", body = "c")
        remote.failNext = SyncFailure.RateLimited(retryAfterSeconds = 30L)

        val outcome = engine.sync()

        assertTrue(outcome is SyncOutcome.Failed)
        assertEquals(SyncFailure.RateLimited(30L), (outcome as SyncOutcome.Failed).failure)
        assertEquals(SyncState.DIRTY, notes.all().first().syncState)
    }

    @Test
    fun anUnconfiguredBuildDoesNothingAtAll() = runBlocking {
        notes.create(title = "Local only", body = "d")
        val unconfigured = engine(configured = false)

        val outcome = unconfigured.sync()

        assertEquals(SyncOutcome.NotConfigured, outcome)
        assertEquals(0, remote.listAllCalls)
        assertTrue(remote.files.isEmpty())
        assertEquals(SyncState.DIRTY, notes.all().first().syncState)
    }

    // ---- fakes ---------------------------------------------------------------------------------

    private class Stored(var note: RemoteNote, var modifiedAt: Long)

    private class FakeRemoteStore : RemoteStore {
        val files = LinkedHashMap<String, Stored>()
        var failNext: SyncFailure? = null
        var failOnNoteId: String? = null
        var listAllCalls = 0
        var changesCalls = 0
        private var clock = 1_000L
        private var lastFileId: String? = null

        fun put(note: RemoteNote, modifiedAt: Long, fileId: String = "file-${note.id}") {
            files[fileId] = Stored(note, modifiedAt)
            lastFileId = fileId
        }

        fun renameFile(newId: String) {
            val previous = lastFileId ?: return
            val stored = files.remove(previous) ?: return
            files[newId] = stored
            lastFileId = newId
        }

        private fun guard() {
            failNext?.let { failure ->
                failNext = null
                throw RemoteException(failure)
            }
        }

        override suspend fun listAll(): List<RemoteFile> {
            listAllCalls++
            guard()
            return files.map { (id, stored) -> RemoteFile(id, stored.modifiedAt, stored.note) }
        }

        override suspend fun download(fileId: String): RemoteFile? {
            guard()
            val stored = files[fileId] ?: return null
            return RemoteFile(fileId, stored.modifiedAt, stored.note)
        }

        override suspend fun create(note: RemoteNote): RemoteFile {
            guard()
            if (note.id == failOnNoteId) throw RemoteException(SyncFailure.ServerError(500, "nope"))
            val id = "file-${files.size + 1}-${note.id}"
            val at = ++clock
            files[id] = Stored(note, at)
            return RemoteFile(id, at, note)
        }

        override suspend fun update(fileId: String, note: RemoteNote): RemoteFile {
            guard()
            if (note.id == failOnNoteId) throw RemoteException(SyncFailure.ServerError(500, "nope"))
            val at = ++clock
            files[fileId] = Stored(note, at)
            return RemoteFile(fileId, at, note)
        }

        override suspend fun delete(fileId: String) {
            guard()
            files.remove(fileId)
        }

        override suspend fun startPageToken(): String = "token-0"

        override suspend fun changes(pageToken: String): ChangePage {
            changesCalls++
            guard()
            return ChangePage(
                files = files.map { (id, stored) -> RemoteFile(id, stored.modifiedAt, stored.note) },
                removedFileIds = emptyList(),
                nextPageToken = null,
                newStartPageToken = "token-$changesCalls"
            )
        }
    }

    private class InMemorySyncStateStore : SyncStateStore {
        var current = com.example.notely.sync.SyncState()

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
