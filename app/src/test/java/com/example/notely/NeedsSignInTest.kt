package com.example.notely

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.notely.data.local.NotelyDatabase
import com.example.notely.data.repository.NotesRepository
import com.example.notely.domain.Note
import com.example.notely.domain.SyncState
import com.example.notely.sync.RemoteStore
import com.example.notely.sync.SyncConfig
import com.example.notely.sync.SyncEngine
import com.example.notely.sync.SyncFailure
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
import retrofit2.HttpException
import retrofit2.Response

/**
 * A token that has expired or been revoked: Google answers 401. That has to arrive at the engine as
 * NeedsSignIn, a state the app can show, and never as an exception that escapes a thread.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NeedsSignInTest {

    private lateinit var database: NotelyDatabase
    private lateinit var notes: NotesRepository
    private lateinit var state: State

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            NotelyDatabase::class.java
        ).allowMainThreadQueries().build()
        notes = NotesRepository(database.noteDao(), json)
        state = State()
    }

    @After
    fun tearDown() = database.close()

    private fun engine(remote: RemoteStore) = SyncEngine(
        notes = notes,
        remote = remote,
        state = state,
        config = SyncConfig(),
        clock = object : TimeSource {
            override fun now(): Long = 7_000L
        }
    )

    @Test
    fun aRejectedTokenIsAFailureTheUiCanShowNotAnException() = runBlocking {
        notes.upsert(
            Note(
                id = "n1", title = "Roof repair", body = "Call the roofer",
                checklist = emptyList(), labels = emptyList(), pinned = false, archived = false,
                trashed = false, deletedAt = null,
                syncState = SyncState.DIRTY, remoteFileId = null, remoteVersion = null,
                createdAt = 1_000, updatedAt = 2_000
            )
        )

        val outcome = engine(DriveStore(UnauthorizedDrive(), json)).sync()

        assertTrue("the engine has to come back with an outcome: $outcome", outcome is SyncOutcome.Failed)
        assertEquals(SyncFailure.NeedsSignIn, (outcome as SyncOutcome.Failed).failure)
        assertEquals("the note stays on the phone, still waiting to go up", 1, notes.all().size)
        assertEquals(SyncState.DIRTY, notes.get("n1")?.syncState)
        assertEquals("a failed run must not stamp a last-synced time", 0L, state.current.lastSyncAt)
    }

    /** Google answering 401 to every request, which is what a revoked or expired token looks like. */
    private class UnauthorizedDrive : DriveApi {
        private fun reject(): Nothing = throw HttpException(
            Response.error<Any>(401, """{"error":"unauthorized"}""".toResponseBody("application/json".toMediaType()))
        )

        override suspend fun listAppDataFiles(
            spaces: String,
            fields: String,
            pageSize: Int,
            pageToken: String?
        ): DriveFileList = reject()

        override suspend fun getFile(fileId: String, fields: String): DriveFile = reject()

        override suspend fun download(fileId: String, alt: String): ResponseBody = reject()

        override suspend fun create(uploadType: String, fields: String, body: RequestBody): DriveFile = reject()

        override suspend fun update(fileId: String, uploadType: String, fields: String, body: RequestBody): DriveFile = reject()

        override suspend fun delete(fileId: String): Response<Unit> = reject()

        override suspend fun startPageToken(spaces: String): StartPageToken = reject()

        override suspend fun changes(
            pageToken: String,
            spaces: String,
            includeRemoved: Boolean,
            pageSize: Int,
            fields: String
        ): DriveChangeList = reject()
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
