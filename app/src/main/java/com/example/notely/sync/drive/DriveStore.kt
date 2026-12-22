package com.example.notely.sync.drive

import com.example.notely.sync.ChangePage
import com.example.notely.sync.RemoteException
import com.example.notely.sync.RemoteFile
import com.example.notely.sync.RemoteNote
import com.example.notely.sync.RemoteStore
import com.example.notely.sync.SyncFailure
import java.io.IOException
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException

/**
 * [RemoteStore] on top of the Drive REST API. One JSON file per note, all of it inside appDataFolder,
 * which is the only place the drive.appdata scope grants access to.
 */
@Singleton
class DriveStore @Inject constructor(
    private val api: DriveApi,
    private val json: Json
) : RemoteStore {

    private val jsonType = "application/json; charset=UTF-8".toMediaType()

    override suspend fun listAll(): List<RemoteFile> {
        val all = mutableListOf<DriveFile>()
        var token: String? = null
        do {
            val page = call { api.listAppDataFiles(pageToken = token) }
            all += page.files
            token = page.nextPageToken
        } while (token != null)
        return all.mapNotNull { file -> download(file.id) }
    }

    override suspend fun download(fileId: String): RemoteFile? {
        val text = call { api.download(fileId) }.use { it.string() }
        val note = try {
            json.decodeFromString(RemoteNote.serializer(), text)
        } catch (e: SerializationException) {
            // A file in the app folder that is not one of our notes is skipped, not fatal, but it is
            // reported, so a corrupt upload can never look like an empty Drive.
            throw RemoteException(SyncFailure.CorruptFile(fileId, e.message ?: "not a note"))
        }
        val meta = call { api.getFile(fileId) }
        return RemoteFile(fileId = fileId, modifiedAt = meta.modifiedTime.toEpochMillis(), note = note)
    }

    override suspend fun create(note: RemoteNote): RemoteFile {
        val payload = json.encodeToString(RemoteNote.serializer(), note)
        // Drive wants a File resource here, not the note: without parents the upload lands outside
        // the app data folder and the listing can never see it again.
        val metadataPart = MultipartBody.Part.createFormData(
            "metadata",
            null,
            driveFileMetadata(note.id).toRequestBody(jsonType)
        )
        val mediaPart = MultipartBody.Part.createFormData("file", "note-${note.id}.json", payload.toRequestBody(jsonType))
        val created = call { api.create(metadata = metadataPart, media = mediaPart) }
        return RemoteFile(created.id, created.modifiedTime.toEpochMillis(), note)
    }


    override suspend fun update(fileId: String, note: RemoteNote): RemoteFile {
        val payload = json.encodeToString(RemoteNote.serializer(), note)
        val mediaPart = MultipartBody.Part.createFormData("file", "note-${note.id}.json", payload.toRequestBody(jsonType))
        val updated = call { api.update(fileId = fileId, media = mediaPart) }
        return RemoteFile(updated.id, updated.modifiedTime.toEpochMillis(), note)
    }

    override suspend fun delete(fileId: String) {
        val response = call { api.delete(fileId) }
        if (!response.isSuccessful && response.code() != 404) {
            throw RemoteException(SyncFailure.forHttp(response.code()))
        }
    }

    override suspend fun startPageToken(): String = call { api.startPageToken() }.startPageToken

    override suspend fun changes(pageToken: String): ChangePage {
        val files = mutableListOf<RemoteFile>()
        val removed = mutableListOf<String>()
        var token: String? = pageToken
        var newStart: String? = null
        while (token != null) {
            val current = token
            val page = call { api.changes(pageToken = current) }
            for (change in page.changes) {
                val id = change.fileId ?: change.file?.id
                if (id == null) continue
                if (change.removed) {
                    removed += id
                } else {
                    download(id)?.let { files += it }
                }
            }
            newStart = page.newStartPageToken ?: newStart
            token = page.nextPageToken
        }
        return ChangePage(files = files, removedFileIds = removed, nextPageToken = null, newStartPageToken = newStart)
    }

    /** Turns Retrofit's HTTP failures into the failure the engine and the UI understand. */
    private suspend fun <T> call(block: suspend () -> T): T = try {
        block()
    } catch (e: HttpException) {
        throw RemoteException(
            SyncFailure.forHttp(e.code(), e.message(), e.response()?.headers()?.get("Retry-After"))
        )
    } catch (e: IOException) {
        throw e
    }

    private fun String?.toEpochMillis(): Long =
        this?.let { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() } ?: 0L
}

/**
 * The File resource Drive needs for a note: a name and the app data folder as its parent. Without the
 * parent, Drive accepts the upload and puts the file where this app can never list it again.
 */
internal fun driveFileMetadata(noteId: String): String =
    """{"name":"note-$noteId.json","parents":["appDataFolder"],"mimeType":"application/json"}"""
