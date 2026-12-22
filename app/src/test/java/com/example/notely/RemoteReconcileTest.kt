package com.example.notely

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.notely.data.local.NotelyDatabase
import com.example.notely.data.repository.NotesRepository
import com.example.notely.domain.Note
import com.example.notely.domain.SyncState
import com.example.notely.sync.SyncConfig
import com.example.notely.sync.SyncEngine
import com.example.notely.sync.SyncOutcome
import com.example.notely.sync.SyncStateStore
import com.example.notely.sync.TimeSource
import com.example.notely.sync.drive.DriveApi
import com.example.notely.sync.drive.DriveChange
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
import okio.Buffer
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
 * His 18:52 state: the app folder is empty, the local notes still say they are synced, and the run
 * says "Everything is already up to date". A run has to notice that the files it believes in are
 * gone and put them back.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RemoteReconcileTest {

    private lateinit var database: NotelyDatabase
    private lateinit var notes: NotesRepository
    private lateinit var drive: Folder
    private lateinit var state: State

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            NotelyDatabase::class.java
        ).allowMainThreadQueries().build()
        notes = NotesRepository(database.noteDao(), json)
        drive = Folder()
        state = State()
    }

    @After
    fun tearDown() = database.close()

    private fun engine() = SyncEngine(
        notes = notes,
        remote = DriveStore(drive, json),
        state = state,
        config = SyncConfig(),
        clock = object : TimeSource {
            override fun now(): Long = 20_000L
        }
    )

    private fun seedLocalNote(id: String, title: String, body: String) = runBlocking {
        notes.upsert(
            Note(
                id = id, title = title, body = body,
                checklist = emptyList(), labels = emptyList(), pinned = false, archived = false,
                trashed = false, deletedAt = null,
                syncState = SyncState.DIRTY, remoteFileId = null, remoteVersion = null,
                createdAt = 1_000, updatedAt = 2_000
            )
        )
    }

    @Test
    fun filesDeletedBehindTheAppsBackAreUploadedAgainOnTheNextRun() = runBlocking {
        seedLocalNote("n1", "Roof repair", "Call the roofer about the leak")
        seedLocalNote("n2", "Trip", "Pack the charger")

        val first = engine().sync()
        assertTrue(first is SyncOutcome.Success)
        assertEquals(2, (first as SyncOutcome.Success).pushed)
        assertEquals(2, drive.fileCount())
        assertTrue("the files have real bytes: ${drive.sizes()}", drive.sizes().all { it > 100 })

        // Everything he uploaded is gone from the folder, and the notes still believe they are up.
        drive.wipe()
        assertEquals(0, drive.fileCount())
        assertEquals(SyncState.SYNCED, notes.get("n1")?.syncState)

        val second = engine().sync()

        assertTrue("the run has to succeed: $second", second is SyncOutcome.Success)
        assertEquals("both notes have to go up again", 2, (second as SyncOutcome.Success).pushed)
        assertEquals(2, drive.fileCount())
        assertTrue("the files come back with their bytes", drive.sizes().all { it > 100 })
        assertEquals(SyncState.SYNCED, notes.get("n1")?.syncState)
        assertTrue(
            "the file holds the note text",
            drive.contents().any { it.contains("Call the roofer about the leak") }
        )
    }

    @Test
    fun anEmptyFolderWithNoLocalNotesKeepsNoPageToken() = runBlocking {
        engine().sync()

        assertEquals("an empty folder has no position worth keeping", null, state.current.pageToken)
    }

    @Test
    fun aRunThatUploadsNotesStoresAPositionAgain() = runBlocking {
        seedLocalNote("n1", "Roof repair", "Call the roofer about the leak")
        engine().sync()

        assertTrue(
            "the folder is not empty after the upload, so its position is worth keeping",
            !state.current.pageToken.isNullOrBlank()
        )
    }

    @Test
    fun anEmptyFolderWithNothingLocalStaysQuiet() = runBlocking {
        val outcome = engine().sync()
        assertTrue(outcome is SyncOutcome.Success)
        assertEquals(0, (outcome as SyncOutcome.Success).pushed)
        assertEquals(0, outcome.listed)
    }

    /** A Drive folder that behaves like the real one for the calls sync makes. */
    private class Folder : DriveApi {
        private val files = LinkedHashMap<String, String>()
        private val versions = mutableMapOf<String, Long>()
        private var version = 0L
        private val tokens = mutableMapOf<String, Long>()
        private var next = 1

        fun fileCount() = files.size
        fun sizes(): List<Int> = files.values.map { it.length }
        fun contents(): List<String> = files.values.toList()

        fun wipe() {
            files.clear()
            versions.clear()
            version++
        }

        override suspend fun listAppDataFiles(
            spaces: String,
            fields: String,
            pageSize: Int,
            pageToken: String?
        ): DriveFileList = DriveFileList(files.keys.map { meta(it) })

        override suspend fun getFile(fileId: String, fields: String): DriveFile = meta(fileId)

        override suspend fun download(fileId: String, alt: String): ResponseBody =
            (files[fileId] ?: "").toResponseBody("application/json".toMediaType())

        override suspend fun create(uploadType: String, fields: String, body: RequestBody): DriveFile {
            assertEquals("multipart", uploadType)
            val id = "file-${next++}"
            files[id] = media(body)
            versions[id] = ++version
            return meta(id)
        }

        override suspend fun update(
            fileId: String,
            uploadType: String,
            fields: String,
            body: RequestBody
        ): DriveFile {
            files[fileId] = media(body)
            versions[fileId] = ++version
            return meta(fileId)
        }

        override suspend fun delete(fileId: String): Response<Unit> {
            files.remove(fileId)
            version++
            return Response.success(Unit)
        }

        override suspend fun startPageToken(spaces: String): StartPageToken {
            val token = "token-$version"
            tokens[token] = version
            return StartPageToken(token)
        }

        override suspend fun changes(
            pageToken: String,
            spaces: String,
            includeRemoved: Boolean,
            pageSize: Int,
            fields: String
        ): DriveChangeList {
            val since = tokens[pageToken] ?: 0L
            val changed = files.filterKeys { (versions[it] ?: 0L) > since }
            return DriveChangeList(
                changes = changed.keys.map { DriveChange(fileId = it, file = meta(it)) },
                newStartPageToken = "token-$version"
            )
        }

        private fun media(body: RequestBody): String {
            val buffer = Buffer()
            body.writeTo(buffer)
            val raw = buffer.readUtf8()
            val boundary = body.contentType()?.parameter("boundary") ?: error("no boundary")
            val parts = raw.split("--$boundary")
                .map { it.removePrefix("\r\n").removeSuffix("\r\n") }
                .filter { it.isNotBlank() && it != "--" }
            return parts[1].substringAfter("\r\n\r\n", "")
        }

        private fun meta(id: String): DriveFile = DriveFile(
            id = id,
            name = "note-$id.json",
            mimeType = "application/json",
            modifiedTime = "2026-12-22T12:00:00Z",
            trashed = false,
            size = (files[id]?.length ?: 0).toString()
        )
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
