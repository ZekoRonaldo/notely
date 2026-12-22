package com.example.notely

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.notely.data.local.NotelyDatabase
import com.example.notely.data.repository.NotesRepository
import com.example.notely.domain.Note
import com.example.notely.domain.SyncState
import com.example.notely.sync.RemoteNote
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import retrofit2.Response

/**
 * A file disappearing from the app folder is not permission to delete the note. The feed only says
 * the cloud copy is gone: his text is still on the phone and has to go back up. Only a tombstone this
 * app wrote itself may remove a note, and that path is tested separately below.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RemoteRemovalTest {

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
            override fun now(): Long = 30_000L
        }
    )

    private fun seedSyncedNote(id: String, fileId: String, body: String) = runBlocking {
        notes.upsert(
            Note(
                id = id, title = "Roof repair", body = body,
                checklist = emptyList(), labels = emptyList(), pinned = false, archived = false,
                trashed = false, deletedAt = null,
                syncState = SyncState.SYNCED, remoteFileId = fileId, remoteVersion = "1",
                createdAt = 1_000, updatedAt = 2_000
            )
        )
    }

    @Test
    fun aRemovedFileFromTheFeedNeverDeletesTheNoteItLeavesBehind() = runBlocking {
        seedSyncedNote("n1", "file-gone", "Call the roofer about the leak")
        state.current = state.current.copy(pageToken = "token-1")
        // The file is gone from the folder, and the feed reports it as removed.
        drive.reportRemoved("file-gone")

        val outcome = engine().sync()

        assertNotNull("his note must still be here", notes.get("n1"))
        assertEquals("Call the roofer about the leak", notes.get("n1")?.body)
        assertTrue("the run has to succeed: $outcome", outcome is SyncOutcome.Success)
        assertEquals("the note is uploaded again in the same run", 1, (outcome as SyncOutcome.Success).pushed)
        assertEquals("the file is back in the folder", 1, drive.fileCount())
        assertTrue("with the note's text in it", drive.contents().single().contains("Call the roofer about the leak"))
    }

    @Test
    fun aRemovalForAFileThisDeviceDoesNotKnowChangesNothing() = runBlocking {
        seedSyncedNote("n1", "file-kept", "Something else")
        drive.putFile(RemoteNote(id = "n1", title = "Roof repair", body = "Something else"), "file-kept")
        state.current = state.current.copy(pageToken = "token-1")
        drive.reportRemoved("file-unknown")

        engine().sync()

        assertNotNull(notes.get("n1"))
        assertEquals(1, drive.fileCount())
    }

    @Test
    fun anExplicitTombstoneStillDeletesTheNote() = runBlocking {
        // A tombstone is a note this app wrote on another device to say "deleted here on purpose".
        seedSyncedNote("n1", "file-tomb", "Old note")
        drive.putFile(RemoteNote(id = "n1", title = "Old note", body = "Old note", deleted = true), "file-tomb")

        val outcome = engine().sync()

        assertNull("a deliberate delete still deletes", notes.get("n1"))
        assertTrue(outcome is SyncOutcome.Success)
    }

    /** A folder with a change feed that can report a removal. */
    private class Folder : DriveApi {
        private val files = LinkedHashMap<String, String>()
        private val removed = mutableListOf<String>()
        private var version = 0L
        private val tokens = mutableMapOf<String, Long>()
        private var next = 1

        fun fileCount() = files.size
        fun contents(): List<String> = files.values.toList()

        fun putFile(note: RemoteNote, fileId: String) {
            files[fileId] = Json { encodeDefaults = true }.encodeToString(RemoteNote.serializer(), note)
            version++
        }

        fun reportRemoved(fileId: String) {
            removed += fileId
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
            val id = "file-${next++}"
            files[id] = media(body)
            version++
            return meta(id)
        }

        override suspend fun update(
            fileId: String,
            uploadType: String,
            fields: String,
            body: RequestBody
        ): DriveFile {
            files[fileId] = media(body)
            version++
            return meta(fileId)
        }

        override suspend fun delete(fileId: String): Response<Unit> {
            files.remove(fileId)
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
        ): DriveChangeList = DriveChangeList(
            changes = removed.map { DriveChange(fileId = it, removed = true) },
            newStartPageToken = "token-$version"
        )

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
