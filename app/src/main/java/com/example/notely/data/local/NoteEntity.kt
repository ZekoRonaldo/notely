package com.example.notely.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.notely.domain.ChecklistItem
import com.example.notely.domain.Note
import com.example.notely.domain.SyncState
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

@Entity(
    tableName = "notes",
    indices = [Index("updatedAt"), Index("trashed"), Index("archived"), Index("pinned")]
)
data class NoteEntity(
    @PrimaryKey val id: String,
    val title: String,
    val body: String,
    val checklistJson: String,
    val color: Int,
    /**
     * The old style ordinal. Added in schema 2 with a SQL default of 0, so notes written by an older
     * build read back as CLASSIC. The default is declared here as well, so Room's schema check
     * agrees with the migrated table instead of rejecting the upgrade.
     */
    @ColumnInfo(defaultValue = "0")
    val style: Int = 0,
    /** Added in schema 3. Null means the note has no style of its own and the app decides. */
    val cardStyle: String? = null,
    /** Added in schema 4. JSON for the small extra fields some styles print. */
    val styleMeta: String? = null,
    /** Added in schema 7. JSON for the note's formatting; null means plain text. */
    val richSpans: String? = null,
    val labels: String,
    val pinned: Boolean,
    val archived: Boolean,
    val trashed: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: String,
    val remoteFileId: String?,
    val remoteVersion: String?
) {
    fun toDomain(json: Json): Note = Note(
        id = id,
        title = title,
        body = body,
        checklist = if (checklistJson.isBlank()) emptyList() else runCatching {
            json.decodeFromString(ListSerializer(ChecklistItem.serializer()), checklistJson)
        }.getOrElse { emptyList() },
        color = color,
        style = style,
        cardStyle = cardStyle,
        styleMeta = styleMeta,
        richSpans = richSpans,
        labels = labels.split(",").map { it.trim() }.filter { it.isNotEmpty() },
        pinned = pinned,
        archived = archived,
        trashed = trashed,
        createdAt = createdAt,
        updatedAt = updatedAt,
        deletedAt = deletedAt,
        syncState = runCatching { SyncState.valueOf(syncState) }.getOrElse { SyncState.DIRTY },
        remoteFileId = remoteFileId,
        remoteVersion = remoteVersion
    )

    companion object {
        fun fromDomain(note: Note, json: Json): NoteEntity = NoteEntity(
            id = note.id,
            title = note.title,
            body = note.body,
            checklistJson = if (note.checklist.isEmpty()) "" else json.encodeToString(
                ListSerializer(ChecklistItem.serializer()),
                note.checklist
            ),
            color = note.color,
            style = note.style,
            cardStyle = note.cardStyle,
            styleMeta = note.styleMeta,
            richSpans = note.richSpans,
            labels = note.labels.joinToString(","),
            pinned = note.pinned,
            archived = note.archived,
            trashed = note.trashed,
            createdAt = note.createdAt,
            updatedAt = note.updatedAt,
            deletedAt = note.deletedAt,
            syncState = note.syncState.name,
            remoteFileId = note.remoteFileId,
            remoteVersion = note.remoteVersion
        )
    }
}
