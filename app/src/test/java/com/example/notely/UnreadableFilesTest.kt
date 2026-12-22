package com.example.notely

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.notely.data.local.NotelyDatabase
import com.example.notely.data.repository.NotesRepository
import com.example.notely.domain.Note
import com.example.notely.domain.SyncState
import com.example.notely.sync.ChangePage
import com.example.notely.sync.RemoteNote
import com.example.notely.sync.RemoteStore
import com.example.notely.sync.SyncConfig
import com.example.notely.sync.SyncEngine
import com.example.notely.sync.SyncOutcome
import com.example.notely.sync.SyncStateStore
import com.example.notely.sync.TimeSource
import com.example.notely.sync.drive.DriveApi
import com.example.notely.sync.drive.DriveChangeList
import com.example.notely.sync.drive.DriveFile
import com.example.notely.sync.drive.DriveFileList
import com.example.notely.sync.drive.DriveStore
import com.example.notely.sync.drive.StartPageToken
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import retrofit2.Response

/**
 * The state his phone is in: an app folder with two good notes and the empty files 0.14 left behind.
 * One bad file must not stop the run. The good ones come down, the dirty note goes up, the bad file
 * is counted and named, and the repair action removes only that file.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UnreadableFilesTest {

    private lateinit var database: NotelyDatabase
    private lateinit var notes: NotesRepository
    private lateinit var drive: FakeDrive
    private lateinit var store: DriveStore
    private lateinit var state: State

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            NotelyDatabase::class.java
        ).allowMainThreadQueries().build()
        notes = NotesRepository(database.noteDao(), json)
        drive = FakeDrive()
        store = DriveStore(drive, json)
        state = State()
    }

    @After
    fun tearDown() = database.close()

    private fun engine(remote: RemoteStore = store) = SyncEngine(
        notes = notes,
        remote = remote,
        state = state,
        config = SyncConfig(),
        clock = object : TimeSource {
            override fun now(): Long = 9_000L
        }
    )

    @Test
    fun oneEmptyFileIsSkippedAndTheRestOfTheRunGoesAhead() = runBlocking {
        drive.putEmpty("file-empty")
        drive.putNote(RemoteNote(id = "r1", title = "From another phone", body = "two"))
        drive.putNote(RemoteNote(id = "r2", title = "Also remote", body = "three"))
        notes.upsert(
            Note(
                id = "local1", title = "Written here", body = "one",
                checklist = emptyList(), labels = emptyList(), pinned = false, archived = false,
                trashed = false, deletedAt = null,
                syncState = SyncState.DIRTY, remoteFileId = null, remoteVersion = null,
                createdAt = 1_000, updatedAt = 2_000
            )
        )

        val outcome = engine().sync()

        assertTrue("a bad file must not fail the run: $outcome", outcome is SyncOutcome.Success)
        val success = outcome as SyncOutcome.Success
        assertEquals("the two good files came down", 2, success.pulled)
        assertEquals("the dirty note went up", 1, success.pushed)
        assertEquals("the empty file was counted, not hidden", 1, success.skipped)
        assertEquals(3, notes.all().size)
        assertEquals("Written here", notes.get("local1")?.title)
        assertEquals("From another phone", notes.get("r1")?.title)
        assertEquals("Also remote", notes.get("r2")?.title)
        assertTrue("the local note is now synced", notes.get("local1")?.remoteFileId != null)
    }

    @Test
    fun theRepairFindsOnlyTheUnreadableFileAndDeletesOnlyThat() = runBlocking {
        drive.putEmpty("file-empty")
        drive.putNote(RemoteNote(id = "r1", title = "Keep me", body = "two"))
        drive.putNote(RemoteNote(id = "r2", title = "Keep me too", body = "three"))
        val engine = engine()

        val unreadable = engine.unreadableFiles()
        assertEquals(listOf("file-empty"), unreadable.map { it.fileId })
        assertEquals("Drive reports it as an empty file", 0L, unreadable.single().sizeBytes)

        unreadable.forEach { engine.deleteFile(it.fileId) }

        val left = store.listAll()
        assertEquals("the two readable files stay", 2, left.size)
        assertEquals(listOf("Keep me", "Keep me too"), left.mapNotNull { it.note?.title }.sorted())
        assertTrue("nothing is unreadable now", left.none { it.unreadable })
        assertEquals(emptyList<String>(), engine.unreadableFiles().map { it.fileId })
    }

    @Test
    fun aRepairRunAfterTheDeletionPullsEverythingAndSkipsNothing() = runBlocking {
        drive.putEmpty("file-empty")
        drive.putNote(RemoteNote(id = "r1", title = "Only note", body = "body"))
        val engine = engine()
        engine.unreadableFiles().forEach { engine.deleteFile(it.fileId) }

        val outcome = engine.sync()

        assertTrue(outcome is SyncOutcome.Success)
        assertEquals(1, (outcome as SyncOutcome.Success).pulled)
        assertEquals(0, outcome.skipped)
    }

    // ---- fakes ---------------------------------------------------------------------------------

    private class FakeDrive : DriveApi {
        private val files = LinkedHashMap<String, String?>()
        private var next = 1

        fun putEmpty(id: String) {
            files[id] = null
        }

        fun putNote(note: RemoteNote) {
            val id = "file-${next++}"
            files[id] = Json { encodeDefaults = true }.encodeToString(RemoteNote.serializer(), note)
        }

        override suspend fun listAppDataFiles(
            spaces: String,
            fields: String,
            pageSize: Int,
            pageToken: String?
        ): DriveFileList = DriveFileList(
            files.keys.map { DriveFile(it, "note-$it.json", "application/json", "2026-01-01T00:00:00Z") }
        )

        override suspend fun getFile(fileId: String, fields: String): DriveFile =
            DriveFile(fileId, "note-$fileId.json", "application/json", "2026-01-01T00:00:00Z")

        override suspend fun download(fileId: String, alt: String): ResponseBody {
            val body = files[fileId] ?: ""
            return body.toResponseBody("application/json".toMediaType())
        }

        override suspend fun create(uploadType: String, fields: String, body: RequestBody): DriveFile {
            val id = "file-${next++}"
            files[id] = "{}"
            return getFile(id, fields)
        }

        override suspend fun update(fileId: String, uploadType: String, fields: String, body: RequestBody): DriveFile =
            getFile(fileId, fields)

        override suspend fun delete(fileId: String): Response<Unit> {
            files.remove(fileId)
            return Response.success(Unit)
        }

        override suspend fun startPageToken(spaces: String): StartPageToken = StartPageToken("start")

        override suspend fun changes(
            pageToken: String,
            spaces: String,
            includeRemoved: Boolean,
            pageSize: Int,
            fields: String
        ): DriveChangeList = DriveChangeList(newStartPageToken = "start-2")
    }

    private class State : SyncStateStore {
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
