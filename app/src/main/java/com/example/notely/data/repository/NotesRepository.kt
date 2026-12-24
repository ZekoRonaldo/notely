package com.example.notely.data.repository

import com.example.notely.data.local.NoteDao
import com.example.notely.data.local.NoteEntity
import com.example.notely.domain.ChecklistItem
import com.example.notely.domain.Note
import com.example.notely.domain.NoteSort
import com.example.notely.domain.SyncState
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

/**
 * Room is the source of truth. Every write stamps updatedAt and marks the note DIRTY so the
 * sync engine can find it later; nothing here talks to the network.
 */
@Singleton
class NotesRepository @Inject constructor(
    private val dao: NoteDao,
    private val json: Json
) {

    fun observeActive(sort: NoteSort): Flow<List<Note>> =
        dao.observeActive().map { list -> sortNotes(list.map { it.toDomain(json) }, sort) }

    fun observeArchived(): Flow<List<Note>> = dao.observeArchived().map { list -> list.map { it.toDomain(json) } }

    fun observeTrash(): Flow<List<Note>> = dao.observeTrash().map { list -> list.map { it.toDomain(json) } }

    fun observeNote(id: String): Flow<Note?> = dao.observeById(id).map { it?.toDomain(json) }

    /** Every label in use on a live note, with how many notes carry it, busiest first. */
    fun observeLabels(): Flow<List<Pair<String, Int>>> = dao.observeLabelRows().map { rows ->
        rows.flatMap { it.split(",") }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .groupingBy { it }
            .eachCount()
            .toList()
            .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first.lowercase() })
    }

    fun search(query: String): Flow<List<Note>> =
        dao.search(query).map { list -> list.map { it.toDomain(json) } }

    suspend fun get(id: String): Note? = dao.getById(id)?.toDomain(json)

    suspend fun create(
        title: String = "",
        body: String = "",
        color: Int = 0,
        style: Int = 0,
        labels: List<String> = emptyList(),
        checklist: List<ChecklistItem> = emptyList()
    ): Note {
        val now = System.currentTimeMillis()
        val note = Note(
            id = UUID.randomUUID().toString(),
            title = title,
            body = body,
            checklist = checklist,
            color = color,
            style = style,
            labels = labels,
            pinned = false,
            archived = false,
            trashed = false,
            createdAt = now,
            updatedAt = now,
            deletedAt = null,
            syncState = SyncState.DIRTY,
            remoteFileId = null,
            remoteVersion = null
        )
        dao.upsert(NoteEntity.fromDomain(note, json))
        return note
    }

    /** Saves the editable parts. A note that is left completely empty is removed again. */
    suspend fun save(
        id: String,
        title: String,
        body: String,
        checklist: List<ChecklistItem>,
        color: Int,
        style: Int,
        labels: List<String>
    ) {
        val existing = dao.getById(id) ?: return
        val updated = existing.toDomain(json).copy(
            title = title,
            body = body,
            checklist = checklist,
            color = color,
            style = style,
            labels = labels,
            updatedAt = System.currentTimeMillis(),
            syncState = SyncState.DIRTY
        )
        if (updated.isEmpty) dao.deleteById(id) else dao.upsert(NoteEntity.fromDomain(updated, json))
    }

    suspend fun setPinned(id: String, pinned: Boolean) = mutate(id) { it.copy(pinned = pinned) }

    suspend fun setArchived(id: String, archived: Boolean) = mutate(id) {
        it.copy(archived = archived, pinned = if (archived) false else it.pinned)
    }

    suspend fun trash(id: String) = mutate(id) {
        it.copy(trashed = true, deletedAt = System.currentTimeMillis(), syncState = SyncState.PENDING_DELETE)
    }

    suspend fun restore(id: String) = mutate(id) {
        it.copy(trashed = false, deletedAt = null, syncState = SyncState.DIRTY)
    }

    suspend fun deleteForever(id: String) = dao.deleteById(id)

    suspend fun pendingSync(): List<Note> = dao.getPendingSync().map { it.toDomain(json) }

    suspend fun withRemoteFile(): List<Note> = dao.getWithRemoteFile().map { it.toDomain(json) }

    suspend fun upsertAll(notes: List<Note>) = dao.upsertAll(notes.map { NoteEntity.fromDomain(it, json) })

    suspend fun upsert(note: Note) = dao.upsert(NoteEntity.fromDomain(note, json))

    suspend fun all(): List<Note> = dao.getAll().map { it.toDomain(json) }

    suspend fun byRemoteFileId(fileId: String): Note? = dao.getByRemoteFileId(fileId)?.toDomain(json)

    /** Records that a note now exists in Drive, so it is no longer dirty. */
    /**
     * Marks every note that thought it was synced but whose file is not in [remoteIds] as dirty, so
     * this run pushes it again. Returns how many were put back in the queue.
     */
    /**
     * A file this note pointed at has gone from the folder. The note itself is not deleted: it goes
     * back in the queue and is uploaded again, because his text is the only copy left.
     */
    suspend fun markDirtyForRemoteFile(fileId: String): Boolean = dao.markDirtyByRemoteFileId(fileId) > 0

    suspend fun reconcileWithRemote(remoteIds: Set<String>): Int =
        if (remoteIds.isEmpty()) dao.markAllSyncedDirty() else dao.markDirtyWhereRemoteMissing(remoteIds.toList())

    suspend fun markSynced(id: String, remoteFileId: String, remoteVersion: String) {
        val existing = dao.getById(id) ?: return
        val updated = existing.toDomain(json).copy(
            syncState = SyncState.SYNCED,
            remoteFileId = remoteFileId,
            remoteVersion = remoteVersion
        )
        dao.upsert(NoteEntity.fromDomain(updated, json))
    }

    suspend fun count(): Int = dao.count()

    /** Saves the card style chosen by hand, or clears it so the app decides again. */
    suspend fun setCardStyle(id: String, styleId: String?) = mutate(id) { it.copy(cardStyle = styleId) }

    /** The plain style's own colour index. Other styles ignore it. */
    suspend fun setColor(id: String, color: Int) = mutate(id) { it.copy(color = color) }

    suspend fun setStyleMeta(id: String, json: String?) = mutate(id) { it.copy(styleMeta = json) }

    /** Stores the note formatting layer, or clears it when the value is null. */
    suspend fun setRichSpans(id: String, json: String?) = mutate(id) { it.copy(richSpans = json) }

    private suspend fun mutate(id: String, block: (Note) -> Note) {
        val existing = dao.getById(id) ?: return
        val updated = block(existing.toDomain(json)).copy(updatedAt = System.currentTimeMillis())
        dao.upsert(NoteEntity.fromDomain(updated, json))
    }

    private fun sortNotes(notes: List<Note>, sort: NoteSort): List<Note> = when (sort) {
        NoteSort.UPDATED -> notes.sortedWith(compareByDescending<Note> { it.pinned }.thenByDescending { it.updatedAt })
        NoteSort.CREATED -> notes.sortedWith(compareByDescending<Note> { it.pinned }.thenByDescending { it.createdAt })
        NoteSort.TITLE -> notes.sortedWith(compareByDescending<Note> { it.pinned }.thenBy { it.title.lowercase() })
    }
}
