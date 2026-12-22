package com.example.notely.sync.drive

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The fields of a Drive file this app uses. */
@Serializable
data class DriveFile(
    val id: String,
    val name: String? = null,
    val mimeType: String? = null,
    val modifiedTime: String? = null,
    val trashed: Boolean = false,
    /** Drive reports the size as a string of bytes. Zero is a file with nothing in it. */
    val size: String? = null
)

@Serializable
data class DriveFileList(
    val files: List<DriveFile> = emptyList(),
    val nextPageToken: String? = null
)

@Serializable
data class StartPageToken(val startPageToken: String)

@Serializable
data class DriveChange(
    val fileId: String? = null,
    val removed: Boolean = false,
    val file: DriveFile? = null,
    @SerialName("time") val time: String? = null
)

@Serializable
data class DriveChangeList(
    val changes: List<DriveChange> = emptyList(),
    val nextPageToken: String? = null,
    val newStartPageToken: String? = null
)
