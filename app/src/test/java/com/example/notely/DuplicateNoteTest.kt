package com.example.notely

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.notely.data.local.NotelyDatabase
import com.example.notely.data.repository.NotesRepository
import com.example.notely.sync.RemoteNote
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
 * The same note can exist in the folder more than once: two devices pushing it, or a re-upload
 * after a repair. A pull has to match on the note's own id inside the file, keep the newest copy and
 * make one note, not one note per file.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DuplicateNoteTest {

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
            override fun now(): Long = 40_000L
        }
    )

    @Test
    fun twoFilesWithTheSameNoteIdMakeOneNoteAndTheNewerContentWins() = runBlocking {
        drive.put(RemoteNote(id = "n1", title = "Roof repair", body = "old text"), "file-old", at = 1_000)
        drive.put(RemoteNote(id = "n1", title = "Roof repair", body = "new text"), "file-new", at = 5_000)

        val outcome = engine().sync()

        assertTrue("the run has to succeed: $outcome", outcome is SyncOutcome.Success)
        assertEquals("one note, not two", 1, notes.all().size)
        assertEquals("the newest copy wins", "new text", notes.get("n1")?.body)
        assertEquals("the note points at the newest file", "file-new", notes.get("n1")?.remoteFileId)
    }

    @Test
    fun twoIdenticalFilesDoNotMakeAConflictCopy() = runBlocking {
        val note = RemoteNote(id = "n1", title = "Trip", body = "Pack the charger")
        drive.put(note, "file-a", at = 1_000)
        drive.put(note, "file-b", at = 2_000)

        engine().sync()

        assertEquals("one note", 1, notes.all().size)
        assertTrue(
            "no conflict copy",
            notes.all().none { it.title.contains("Conflict", ignoreCase = true) }
        )
        assertEquals("Pack the charger", notes.get("n1")?.body)
    }

    @Test
    fun theOlderCopyIsOfferedForRepairAndDeletingItLeavesTheNoteAlone() = runBlocking {
        drive.put(RemoteNote(id = "n1", title = "Roof repair", body = "old text"), "file-old", at = 1_000)
        drive.put(RemoteNote(id = "n1", title = "Roof repair", body = "new text"), "file-new", at = 5_000)
        val engine = engine()
        engine.sync()

        val redundant = engine.unreadableFiles()
        assertEquals("the older copy is the redundant file", listOf("file-old"), redundant.map { it.fileId })

        redundant.forEach { engine.deleteFile(it.fileId) }

        assertEquals("only the newest file is left", listOf("file-new"), drive.ids())
        assertEquals("the note is untouched", "new text", notes.get("n1")?.body)
    }

    private class Folder : DriveApi {
        private class Stored(val body: String, val modifiedAt: Long)

        private val files = LinkedHashMap<String, Stored>()
        private var next = 1

        fun ids(): List<String> = files.keys.toList()

        fun put(note: RemoteNote, fileId: String, at: Long) {
            files[fileId] = Stored(
                Json { encodeDefaults = true }.encodeToString(RemoteNote.serializer(), note),
                at
            )
        }

        override suspend fun listAppDataFiles(
            spaces: String,
            fields: String,
            pageSize: Int,
            pageToken: String?
        ): DriveFileList = DriveFileList(files.keys.map { meta(it) })

        override suspend fun getFile(fileId: String, fields: String): DriveFile = meta(fileId)

        override suspend fun download(fileId: String, alt: String): ResponseBody =
            (files[fileId]?.body ?: "").toResponseBody("application/json".toMediaType())

        override suspend fun create(uploadType: String, fields: String, body: RequestBody): DriveFile {
            val id = "file-new-${next++}"
            files[id] = Stored(media(body), 9_000)
            return meta(id)
        }

        override suspend fun update(
            fileId: String,
            uploadType: String,
            fields: String,
            body: RequestBody
        ): DriveFile {
            files[fileId] = Stored(media(body), 9_000)
            return meta(fileId)
        }

        override suspend fun delete(fileId: String): Response<Unit> {
            files.remove(fileId)
            return Response.success(Unit)
        }

        override suspend fun startPageToken(spaces: String): StartPageToken = StartPageToken("token-1")

        override suspend fun changes(
            pageToken: String,
            spaces: String,
            includeRemoved: Boolean,
            pageSize: Int,
            fields: String
        ): DriveChangeList = DriveChangeList(newStartPageToken = "token-2")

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

        private fun meta(id: String): DriveFile {
            val stored = files.getValue(id)
            return DriveFile(
                id = id,
                name = "note-$id.json",
                mimeType = "application/json",
                modifiedTime = "2026-12-22T10:00:" +
                    (stored.modifiedAt / 1_000).toString().padStart(2, '0') + "Z",
                trashed = false,
                size = stored.body.length.toString()
            )
        }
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
