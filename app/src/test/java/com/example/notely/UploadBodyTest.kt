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
import okhttp3.RequestBody
import okhttp3.ResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

/**
 * The upload request, pinned to its exact bytes. A fake Drive that parses the body forgivingly
 * accepted a body Google rejected by storing nothing, so this test does not parse anything: it
 * asserts the literal framing Drive requires, part headers, CRLFs and closing boundary included.
 */
class UploadBodyTest {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private class RecordingDrive : DriveApi {
        var sent: String? = null
        var uploadType: String? = null

        override suspend fun listAppDataFiles(
            spaces: String,
            fields: String,
            pageSize: Int,
            pageToken: String?
        ): DriveFileList = DriveFileList()

        override suspend fun getFile(fileId: String, fields: String): DriveFile = DriveFile(fileId)

        override suspend fun download(fileId: String, alt: String): ResponseBody = error("not used")

        override suspend fun create(uploadType: String, fields: String, body: RequestBody): DriveFile {
            this.uploadType = uploadType
            val buffer = Buffer()
            body.writeTo(buffer)
            sent = buffer.readUtf8()
            return DriveFile("file-1", "note.json", "application/json", "2026-12-22T12:00:00Z", false, "0")
        }

        override suspend fun update(fileId: String, uploadType: String, fields: String, body: RequestBody): DriveFile {
            this.uploadType = uploadType
            val buffer = Buffer()
            body.writeTo(buffer)
            sent = buffer.readUtf8()
            return DriveFile(fileId)
        }

        override suspend fun delete(fileId: String): Response<Unit> = Response.success(Unit)

        override suspend fun startPageToken(spaces: String): StartPageToken = StartPageToken("t")

        override suspend fun changes(
            pageToken: String,
            spaces: String,
            includeRemoved: Boolean,
            pageSize: Int,
            fields: String
        ): DriveChangeList = DriveChangeList()
    }

    @Test
    fun theCreateRequestIsMultipartRelatedWithTheExactFramingDriveNeeds() = runBlocking {
        val drive = RecordingDrive()
        DriveStore(drive, json).create(RemoteNote(id = "n1", title = "T", body = "B"))

        val body = drive.sent ?: error("nothing was sent")
        assertEquals("the upload endpoint only reads a multipart body when it is told the type", "multipart", drive.uploadType)

        val boundary = Regex("^--([^\\r\\n]+)\\r\\n").find(body)?.groupValues?.get(1)
            ?: error("the body has to start with a boundary line")
        val metadata = """{"name":"note-n1.json","parents":["appDataFolder"],"mimeType":"application/json"}"""
        val expected = "--$boundary\r\n" +
            "Content-Type: application/json; charset=UTF-8\r\n" +
            "\r\n" +
            metadata + "\r\n" +
            "--$boundary\r\n" +
            "Content-Type: application/json; charset=UTF-8\r\n" +
            "\r\n" +
            json.encodeToString(RemoteNote.serializer(), RemoteNote(id = "n1", title = "T", body = "B")) + "\r\n" +
            "--$boundary--\r\n"
        assertEquals(expected, body)
    }

    @Test
    fun theMediaPartCarriesTheNoteItself() = runBlocking {
        val drive = RecordingDrive()
        val note = RemoteNote(id = "n2", title = "Roof repair", body = "Call the roofer about the leak")
        DriveStore(drive, json).create(note)

        val body = drive.sent ?: error("nothing was sent")
        val boundary = Regex("^--([^\\r\\n]+)\\r\\n").find(body)!!.groupValues[1]
        assertTrue("there has to be a closing boundary", body.endsWith("--$boundary--\r\n"))
        val parts = body.split("--$boundary")
        val media = parts[2]
        assertTrue(
            "the media part must have its own headers",
            media.startsWith("\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n")
        )
        val payload = media.substringAfter("\r\n\r\n").removeSuffix("\r\n")
        assertEquals(json.encodeToString(RemoteNote.serializer(), note), payload)
        assertTrue(payload.contains("Call the roofer about the leak"))
        assertTrue("the media part must not be empty", payload.length > 100)
    }
}
