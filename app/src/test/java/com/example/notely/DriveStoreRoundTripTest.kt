package com.example.notely

import com.example.notely.sync.RemoteNote
import com.example.notely.sync.drive.DriveApi
import com.example.notely.sync.drive.DriveChangeList
import com.example.notely.sync.drive.DriveFile
import com.example.notely.sync.drive.DriveFileList
import com.example.notely.sync.drive.DriveStore
import com.example.notely.sync.drive.StartPageToken
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

/**
 * A fake Drive that enforces the one rule the real one enforces and this app got wrong: a file only
 * exists in the app data folder if the upload said so. Anything else is invisible to the listing,
 * exactly as it is on Google's side.
 */
private class FakeDriveApi : DriveApi {
    private val files = LinkedHashMap<String, Pair<String, String>>()
    private var next = 1

    override suspend fun listAppDataFiles(
        spaces: String,
        fields: String,
        pageSize: Int,
        pageToken: String?
    ): DriveFileList = DriveFileList(files.keys.map { DriveFile(it, name(it), "application/json", "2026-01-01T00:00:00Z") })

    override suspend fun getFile(fileId: String, fields: String): DriveFile =
        DriveFile(fileId, name(fileId), "application/json", "2026-01-01T00:00:00Z")

    override suspend fun download(fileId: String, alt: String): ResponseBody =
        files[fileId]?.second?.toResponseBody("application/json".toMediaType())
            ?: error("no such file $fileId")

    override suspend fun create(fields: String, metadata: MultipartBody.Part, media: MultipartBody.Part): DriveFile {
        val buffer = Buffer()
        metadata.body.writeTo(buffer)
        val metadataJson = buffer.readUtf8()
        // Drive's rule: no appDataFolder parent means the file is not in the app's folder.
        if (!metadataJson.contains("\"appDataFolder\"")) {
            throw retrofit2.HttpException(
                Response.error<Any>(400, "bad metadata".toResponseBody("text/plain".toMediaType()))
            )
        }
        val mediaBuffer = Buffer()
        media.body.writeTo(mediaBuffer)
        val id = "file-${next++}"
        files[id] = metadataJson to mediaBuffer.readUtf8()
        return DriveFile(id, name(id), "application/json", "2026-01-01T00:00:00Z")
    }

    override suspend fun update(fileId: String, fields: String, media: MultipartBody.Part): DriveFile {
        val mediaBuffer = Buffer()
        media.body.writeTo(mediaBuffer)
        val existing = files[fileId] ?: error("no such file $fileId")
        files[fileId] = existing.first to mediaBuffer.readUtf8()
        return getFile(fileId, fields)
    }

    override suspend fun delete(fileId: String): Response<Unit> {
        files.remove(fileId)
        return Response.success(Unit)
    }

    override suspend fun startPageToken(spaces: String): StartPageToken = StartPageToken("start-1")

    override suspend fun changes(
        pageToken: String,
        spaces: String,
        includeRemoved: Boolean,
        pageSize: Int,
        fields: String
    ): DriveChangeList = DriveChangeList(newStartPageToken = "start-2")

    private fun name(id: String): String = "note-${files[id]?.first ?: id}.json"
}

/** The round trip that was never proven: upload through the store, then read it back as a fresh install. */
class DriveStoreRoundTripTest {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; explicitNulls = false }

    @Test
    fun anUploadedNoteComesBackOnAFreshInstall() = runBlocking {
        val drive = FakeDriveApi()
        val note = RemoteNote(id = "note-1", title = "Roof repair", body = "Call the roofer", updatedAt = 2000L)

        val uploaded = DriveStore(drive, json).create(note)
        assertTrue("the upload must return a Drive id", uploaded.fileId.isNotBlank())

        // A fresh install: a brand new store over the same Drive, with no local state at all.
        val pulled = DriveStore(drive, json).listAll()
        assertEquals(1, pulled.size)
        val back = pulled.single().note!!
        assertEquals("note-1", back.id)
        assertEquals("Roof repair", back.title)
        assertEquals("Call the roofer", back.body)
    }

    @Test
    fun aSecondUploadIsVisibleTooAndEachKeepsItsOwnContent() = runBlocking {
        val drive = FakeDriveApi()
        val store = DriveStore(drive, json)
        store.create(RemoteNote(id = "a", title = "First", body = "one"))
        store.create(RemoteNote(id = "b", title = "Second", body = "two"))

        val titles = DriveStore(drive, json).listAll().mapNotNull { it.note?.title }.sorted()
        assertEquals(listOf("First", "Second"), titles)
    }
}
