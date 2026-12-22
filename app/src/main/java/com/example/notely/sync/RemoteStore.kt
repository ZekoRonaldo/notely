package com.example.notely.sync

/** One file in the app data folder, as far as the sync engine cares. */
data class RemoteFile(
    val fileId: String,
    val modifiedAt: Long,
    val note: RemoteNote? = null,
    /** True when the file is in the app folder but cannot be read as a note. Never fatal. */
    val unreadable: Boolean = false,
    /** The file's name in Drive, for the repair list. */
    val name: String? = null,
    /** What Drive says the file holds. Zero means the upload wrote nothing. */
    val sizeBytes: Long = 0
)

/** One page of the change feed. */
data class ChangePage(
    val files: List<RemoteFile>,
    val removedFileIds: List<String>,
    val nextPageToken: String?,
    val newStartPageToken: String?
)

/**
 * The part of Drive the engine uses. Kept as an interface so the engine can be tested against a fake
 * store, with no network and no Google account anywhere near it.
 */
interface RemoteStore {
    /** Every note file currently in the app data folder. Used for the first sync. */
    suspend fun listAll(): List<RemoteFile>

    /** Reads and parses one note file. Null when the file is not one of ours or is unreadable. */
    suspend fun download(fileId: String): RemoteFile?

    suspend fun create(note: RemoteNote): RemoteFile

    suspend fun update(fileId: String, note: RemoteNote): RemoteFile

    suspend fun delete(fileId: String)

    /** The token a change feed starts from. */
    suspend fun startPageToken(): String

    /** Changes since [pageToken]. The store follows Drive's pages and returns them together. */
    suspend fun changes(pageToken: String): ChangePage
}
