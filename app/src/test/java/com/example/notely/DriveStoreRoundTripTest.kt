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
import okhttp3.RequestBody
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import retrofit2.HttpException

/**
 * A fake Drive that enforces the two rules the real one enforces and this app got wrong:
 * a file only exists in the app data folder if the upload said so, and the upload has to be
 * multipart/related with a metadata part and a non-empty media part. A multipart/form-data body,
 * which is what OkHttp's MultipartBody writes, is rejected here exactly as it produced a zero-byte
 * file on his phone.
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

    override suspend fun download(fileId: String, alt: String): ResponseBody {
        val content = files[fileId]?.second ?: error("no such file $fileId")
        return content.toResponseBody("application/json".toMediaType())
    }

    override suspend fun create(uploadType: String, fields: String, body: RequestBody): DriveFile {
        val (metadata, media) = partsOf(body)
        if (!metadata.contains("\"appDataFolder\"")) {
            throw HttpException(Response.error<Any>(400, "bad metadata".toResponseBody("text/plain".toMediaType())))
        }
        if (media.isBlank()) {
            throw HttpException(Response.error<Any>(400, "empty media".toResponseBody("text/plain".toMediaType())))
        }
        val id = "file-${next++}"
        files[id] = metadata to media
        return DriveFile(id, name(id), "application/json", "2026-01-01T00:00:00Z")
    }

    override suspend fun update(fileId: String, uploadType: String, fields: String, body: RequestBody): DriveFile {
        val (_, media) = partsOf(body)
        if (media.isBlank()) {
            throw HttpException(Response.error<Any>(400, "empty media".toResponseBody("text/plain".toMediaType())))
        }
        val existing = files[fileId] ?: error("no such file $fileId")
        files[fileId] = existing.first to media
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

    /** Reads a Drive multipart upload: multipart/related, metadata part first, then the media part. */
    private fun partsOf(body: RequestBody): Pair<String, String> {
        val type = body.contentType() ?: error("no content type on the upload")
        assertTrue("Drive needs multipart/related, not $type", type.toString().startsWith("multipart/related"))
        val boundary = type.parameter("boundary") ?: error("no boundary in $type")
        val buffer = Buffer()
        body.writeTo(buffer)
        val raw = buffer.readUtf8()
        val chunks = raw.split("--$boundary")
            .map { it.removePrefix("\r\n").removeSuffix("\r\n") }
            .filter { it.isNotBlank() && it != "--" }
        assertTrue("expected two parts, got ${chunks.size}", chunks.size >= 2)
        fun payload(chunk: String): String = chunk.substringAfter("\r\n\r\n", "")
        return payload(chunks[0]) to payload(chunks[1])
    }

    private fun name(id: String): String = "note-$id.json"
}

/** The round trip that was never proven: upload through the store, then read it back as a fresh install. */
class DriveStoreRoundTripTest {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; explicitNulls = false }

    @Test
    fun anUploadedNoteComesBackOnAFreshInstallWithItsText() = runBlocking {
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

        val notes = DriveStore(drive, json).listAll().mapNotNull { it.note }
        assertEquals(listOf("First", "Second"), notes.map { it.title }.sorted())
        assertEquals(listOf("one", "two"), notes.map { it.body }.sorted())
    }

    @Test
    fun anUpdateCarriesTheNewText() = runBlocking {
        val drive = FakeDriveApi()
        val store = DriveStore(drive, json)
        val created = store.create(RemoteNote(id = "c", title = "Old", body = "before"))
        store.update(created.fileId, RemoteNote(id = "c", title = "Old", body = "after"))

        val back = DriveStore(drive, json).listAll().single().note!!
        assertEquals("after", back.body)
    }
}
