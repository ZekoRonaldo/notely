package com.example.notely.sync.drive

import com.example.notely.sync.ChangePage
import com.example.notely.sync.RemoteException
import com.example.notely.sync.RemoteFile
import com.example.notely.sync.RemoteNote
import com.example.notely.sync.RemoteStore
import com.example.notely.sync.SyncFailure
import java.io.IOException
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody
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
        // One unreadable file must never stop the rest of the folder from syncing.
        return all.mapNotNull { file ->
            try {
                download(file.id)
            } catch (e: RemoteException) {
                val failure = e.failure
                if (failure is SyncFailure.CorruptFile) {
                    RemoteFile(
                        fileId = file.id,
                        modifiedAt = 0L,
                        note = null,
                        unreadable = true,
                        name = file.name,
                        sizeBytes = file.size?.toLongOrNull() ?: 0L
                    )
                } else {
                    throw e
                }
            }
        }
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
        return RemoteFile(
            fileId = fileId,
            modifiedAt = meta.modifiedTime.toEpochMillis(),
            note = note,
            name = meta.name,
            sizeBytes = meta.size?.toLongOrNull() ?: text.length.toLong()
        )
    }

    override suspend fun create(note: RemoteNote): RemoteFile {
        val payload = json.encodeToString(RemoteNote.serializer(), note)
        val body = relatedBody(driveFileMetadata(note.id), payload)
        val created = call { api.create(body = body) }
        return RemoteFile(created.id, created.modifiedTime.toEpochMillis(), note)
    }

    override suspend fun update(fileId: String, note: RemoteNote): RemoteFile {
        val payload = json.encodeToString(RemoteNote.serializer(), note)
        // The metadata part of an update can be empty: the file already has its name and parent.
        val body = relatedBody("{}", payload)
        val updated = call { api.update(fileId = fileId, body = body) }
        return RemoteFile(updated.id, updated.modifiedTime.toEpochMillis(), note)
    }

    /**
     * Drive's multipart upload, built by hand: multipart/related with a JSON metadata part and then
     * the media part, each with its own content type. OkHttp's MultipartBody writes
     * multipart/form-data, and Drive answers that by accepting the metadata and storing an empty file.
     */
    internal fun relatedBody(metadataJson: String, mediaJson: String): RequestBody {
        val boundary = "notely-" + UUID.randomUUID().toString().replace("-", "")
        val text = buildString {
            append("--").append(boundary).append("\r\n")
            append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
            append(metadataJson).append("\r\n")
            append("--").append(boundary).append("\r\n")
            append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
            append(mediaJson).append("\r\n")
            append("--").append(boundary).append("--\r\n")
        }
        return text.toRequestBody("multipart/related; boundary=$boundary".toMediaType())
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
                    try {
                        download(id)?.let { files += it }
                    } catch (e: RemoteException) {
                        val failure = e.failure
                        if (failure is SyncFailure.CorruptFile) {
                            files += RemoteFile(
                                fileId = id,
                                modifiedAt = 0L,
                                note = null,
                                unreadable = true,
                                name = null,
                                sizeBytes = 0L
                            )
                        } else {
                            throw e
                        }
                    }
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
