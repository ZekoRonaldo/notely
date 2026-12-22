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
 * His exact sequence: two notes go up from one install, then the app is uninstalled and reinstalled,
 * and the fresh install has to bring both notes down with their text.
 *
 * The fake Drive behaves like the real one: files.list returns what is in the folder now, while
 * changes.list from a token only reports what happened after that token was issued. That difference
 * is the whole point: a fresh install has no token, so it must list, and a listing that comes back
 * empty has to mean the folder is empty.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FirstSyncPullTest {

    private lateinit var database: NotelyDatabase
    private lateinit var notes: NotesRepository
    private lateinit var drive: RealisticDrive
    private lateinit var state: State

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            NotelyDatabase::class.java
        ).allowMainThreadQueries().build()
        notes = NotesRepository(database.noteDao(), json)
        drive = RealisticDrive()
        state = State()
    }

    @After
    fun tearDown() = database.close()

    private fun engine(store: DriveStore = DriveStore(drive, json)) = SyncEngine(
        notes = notes,
        remote = store,
        state = state,
        config = SyncConfig(),
        clock = object : TimeSource {
            override fun now(): Long = 10_000L
        }
    )

    @Test
    fun aNoteUploadedFromThisInstallIsStoredWithItsBytesInTheAppFolder() = runBlocking {
        val store = DriveStore(drive, json)
        store.create(RemoteNote(id = "n1", title = "Roof repair", body = "Call the roofer about the leak"))

        val storedId = drive.ids().single()
        assertTrue("the upload must put the file in appDataFolder", drive.isInAppDataFolder(storedId))
        val bytes = drive.bytesOf(storedId)
        assertTrue("the media part must carry the note, not an empty body", bytes.length > 20)
        assertTrue("the body must be the note itself", bytes.contains("Call the roofer about the leak"))
    }

    @Test
    fun aFreshInstallPullsBothNotesThatWereUploadedBefore() = runBlocking {
        // One install: two notes go up, and it records where the change feed had got to.
        val first = DriveStore(drive, json)
        first.create(RemoteNote(id = "n1", title = "Roof repair", body = "Call the roofer about the leak"))
        first.create(RemoteNote(id = "n2", title = "Trip", body = "Pack the charger"))
        assertEquals("both notes are in the app folder", 2, drive.ids().size)

        // Uninstall and reinstall: a new database, a new store, and no stored page token.
        database.close()
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            NotelyDatabase::class.java
        ).allowMainThreadQueries().build()
        notes = NotesRepository(database.noteDao(), json)
        state = State()
        assertEquals("a fresh install has no page token", null, state.current.pageToken)

        val outcome = engine(DriveStore(drive, json)).sync()

        assertTrue("the first sync has to succeed: $outcome", outcome is SyncOutcome.Success)
        assertEquals("both notes have to come down", 2, (outcome as SyncOutcome.Success).pulled)
        assertEquals("the listing has to see both files", 2, outcome.listed)
        assertEquals(2, notes.all().size)
        assertEquals("Call the roofer about the leak", notes.get("n1")?.body)
        assertEquals("Pack the charger", notes.get("n2")?.body)
    }

    @Test
    fun afterTheFirstSyncAStoredTokenUsesTheChangeFeedForNewFiles() = runBlocking {
        val store = DriveStore(drive, json)
        engine(store).sync()
        val token = state.current.pageToken
        assertTrue("the first sync stores a page token", !token.isNullOrBlank())

        // A file that appears after that token was issued: only the feed can report it.
        store.create(RemoteNote(id = "n3", title = "Later note", body = "written after the token"))

        val outcome = engine(store).sync()

        assertTrue(outcome is SyncOutcome.Success)
        assertEquals("the incremental pull finds the new note", 1, (outcome as SyncOutcome.Success).pulled)
        assertEquals("written after the token", notes.get("n3")?.body)
    }

    // ---- a fake Drive with the real folder and feed semantics ------------------------------------

    private class Stored(val bytes: String, val inAppDataFolder: Boolean, val version: Long)

    private class RealisticDrive : DriveApi {
        private val files = LinkedHashMap<String, Stored>()
        private var version = 0L
        /** The version the feed had reached when the last token was handed out. */
        private val tokens = mutableMapOf<String, Long>()
        private var nextFile = 1

        fun ids(): List<String> = files.keys.toList()
        fun bytesOf(id: String): String = files.getValue(id).bytes
        fun isInAppDataFolder(id: String): Boolean = files.getValue(id).inAppDataFolder

        override suspend fun listAppDataFiles(
            spaces: String,
            fields: String,
            pageSize: Int,
            pageToken: String?
        ): DriveFileList {
            // files.list shows the folder as it is now, whatever the feed has or has not seen.
            val visible = files.filterValues { it.inAppDataFolder }
            return DriveFileList(visible.keys.map { meta(it) })
        }

        override suspend fun getFile(fileId: String, fields: String): DriveFile = meta(fileId)

        override suspend fun download(fileId: String, alt: String): ResponseBody =
            files.getValue(fileId).bytes.toResponseBody("application/json".toMediaType())

        override suspend fun create(uploadType: String, fields: String, body: RequestBody): DriveFile {
            val buffer = Buffer()
            body.writeTo(buffer)
            val raw = buffer.readUtf8()
            val type = body.contentType().toString()
            assertTrue("Drive needs multipart/related, not $type", type.startsWith("multipart/related"))
            val boundary = body.contentType()?.parameter("boundary") ?: error("no boundary")
            val parts = raw.split("--$boundary")
                .map { it.removePrefix("\r\n").removeSuffix("\r\n") }
                .filter { it.isNotBlank() && it != "--" }
            val metadata = parts[0].substringAfter("\r\n\r\n", "")
            val media = parts[1].substringAfter("\r\n\r\n", "")
            val id = "file-${nextFile++}"
            // A file only lands in appDataFolder if the metadata part said so.
            files[id] = Stored(media, metadata.contains("\"appDataFolder\""), ++version)
            return meta(id)
        }

        override suspend fun update(fileId: String, uploadType: String, fields: String, body: RequestBody): DriveFile {
            val buffer = Buffer()
            body.writeTo(buffer)
            val raw = buffer.readUtf8()
            val boundary = body.contentType()?.parameter("boundary") ?: error("no boundary")
            val parts = raw.split("--$boundary")
                .map { it.removePrefix("\r\n").removeSuffix("\r\n") }
                .filter { it.isNotBlank() && it != "--" }
            val media = parts[1].substringAfter("\r\n\r\n", "")
            val existing = files.getValue(fileId)
            files[fileId] = Stored(media, existing.inAppDataFolder, ++version)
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
            // Only what happened after the token was issued, exactly like Drive.
            val since = tokens[pageToken] ?: 0L
            val changed = files.filterValues { it.version > since && it.inAppDataFolder }
            return DriveChangeList(
                changes = changed.keys.map { DriveChange(fileId = it, file = meta(it)) },
                newStartPageToken = "token-$version"
            )
        }

        private fun meta(id: String): DriveFile = DriveFile(
            id = id,
            name = "note-$id.json",
            mimeType = "application/json",
            modifiedTime = "2026-12-22T12:00:00Z"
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
