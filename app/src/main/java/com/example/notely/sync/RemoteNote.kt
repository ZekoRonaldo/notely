package com.example.notely.sync

import com.example.notely.domain.ChecklistItem
import com.example.notely.domain.Note
import com.example.notely.domain.SyncState
import kotlinx.serialization.Serializable

/**
 * The JSON that lives in one file in the Drive app data folder. It carries the note's own id, so a
 * note is matched across devices by identity rather than by file name, which is what keeps the first
 * sync from producing duplicates.
 */
@Serializable
data class RemoteNote(
    val schemaVersion: Int = CURRENT_SCHEMA,
    val id: String,
    val title: String = "",
    val body: String = "",
    val checklist: List<ChecklistItem> = emptyList(),
    val color: Int = 0,
    val style: Int = 0,
    val cardStyle: String? = null,
    val styleMeta: String? = null,
    /** The note's formatting, schema 1. Absent in files written before it existed. */
    val richSpans: String? = null,
    val labels: List<String> = emptyList(),
    val pinned: Boolean = false,
    val archived: Boolean = false,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    /** A tombstone: the note was deleted on the device that wrote this. */
    val deleted: Boolean = false
) {
    fun toNote(fileId: String, modifiedAt: Long): Note = Note(
        id = id,
        title = title,
        body = body,
        checklist = checklist,
        color = color,
        style = style,
        cardStyle = cardStyle,
        styleMeta = styleMeta,
        richSpans = richSpans,
        labels = labels,
        pinned = pinned,
        archived = archived,
        trashed = deleted,
        createdAt = if (createdAt > 0L) createdAt else modifiedAt,
        updatedAt = if (updatedAt > 0L) updatedAt else modifiedAt,
        deletedAt = if (deleted) modifiedAt else null,
        syncState = SyncState.SYNCED,
        remoteFileId = fileId,
        remoteVersion = modifiedAt.toString()
    )

    companion object {
        const val CURRENT_SCHEMA = 1

        fun from(note: Note): RemoteNote = RemoteNote(
            id = note.id,
            title = note.title,
            body = note.body,
            checklist = note.checklist,
            color = note.color,
            style = note.style,
            cardStyle = note.cardStyle,
            styleMeta = note.styleMeta,
            richSpans = note.richSpans,
            labels = note.labels,
            pinned = note.pinned,
            archived = note.archived,
            createdAt = note.createdAt,
            updatedAt = note.updatedAt,
            deleted = note.trashed
        )

        /** The tombstone written when a note is deleted here. */
        fun tombstone(note: Note): RemoteNote = from(note).copy(deleted = true)
    }
}
