package com.example.notely.sync

import com.example.notely.domain.Note
import com.example.notely.domain.SyncState
import java.util.UUID

/** What to do with one remote note once the local side has been looked at. */
enum class MergeAction {
    /** A note this device has never seen. Store it. */
    INSERT_LOCAL,

    /** The remote copy is newer and the local one had no unsaved edits. Take the remote one. */
    UPDATE_LOCAL,

    /** The note was deleted elsewhere and nothing was edited here since. Remove it locally. */
    DELETE_LOCAL,

    /** The local copy is ahead, or was edited after a remote delete. Push it. */
    KEEP_LOCAL_PUSH,

    /** Both sides changed and the remote is newer: take the remote, keep the local as a conflict copy. */
    REMOTE_WINS_WITH_CONFLICT,

    /** Nothing to do. */
    NOTHING
}

data class MergeResult(
    val action: MergeAction,
    /** The note to store locally, when the action stores one. */
    val note: Note? = null,
    /** The losing side of a conflict, stored as its own note. */
    val conflictCopy: Note? = null,
    val explanation: String = ""
)

/**
 * Last-write-wins merging, kept free of Android, Drive and the database so it can be tested directly.
 *
 * Rules, in the order they apply:
 *  - A remote tombstone removes a clean local note, but loses to an edit made here afterwards; that
 *    edit wins and the note is pushed back so it comes back on the other device too.
 *  - A note this device does not have is inserted.
 *  - A clean local note is replaced by the remote one when the remote is newer.
 *  - A locally edited note wins when it is at least as new as the remote one.
 *  - When the remote one is newer, the remote wins and the local edit is kept as a Conflict copy
 *    instead of being thrown away.
 */
object MergeEngine {

    fun merge(
        local: Note?,
        remote: RemoteNote,
        remoteFileId: String,
        remoteModifiedAt: Long,
        newId: () -> String = { UUID.randomUUID().toString() }
    ): MergeResult {
        if (remote.deleted) {
            return when {
                local == null -> MergeResult(
                    MergeAction.NOTHING,
                    explanation = "a tombstone for a note this device never had"
                )

                local.syncState == SyncState.DIRTY -> MergeResult(
                    MergeAction.KEEP_LOCAL_PUSH,
                    explanation = "deleted on another device but edited here afterwards; the edit wins"
                )

                else -> MergeResult(
                    MergeAction.DELETE_LOCAL,
                    explanation = "deleted on another device"
                )
            }
        }

        val incoming = remote.toNote(fileId = remoteFileId, modifiedAt = remoteModifiedAt)

        if (local == null) {
            return MergeResult(MergeAction.INSERT_LOCAL, incoming, explanation = "new from another device")
        }

        if (local.syncState != SyncState.DIRTY) {
            return if (incoming.updatedAt > local.updatedAt) {
                MergeResult(MergeAction.UPDATE_LOCAL, incoming, explanation = "the remote copy is newer")
            } else {
                MergeResult(MergeAction.NOTHING, explanation = "already up to date")
            }
        }

        return if (local.updatedAt >= incoming.updatedAt) {
            MergeResult(MergeAction.KEEP_LOCAL_PUSH, explanation = "the local edit is newer, so it wins")
        } else {
            MergeResult(
                MergeAction.REMOTE_WINS_WITH_CONFLICT,
                note = incoming,
                conflictCopy = conflictCopyOf(local, newId),
                explanation = "the remote edit is newer; the local version is kept as a conflict copy"
            )
        }
    }

    /** The losing local note, re-identified so it can be stored and pushed as a note of its own. */
    fun conflictCopyOf(local: Note, newId: () -> String = { UUID.randomUUID().toString() }): Note = local.copy(
        id = newId(),
        title = conflictTitle(local.title),
        pinned = false,
        archived = false,
        trashed = false,
        deletedAt = null,
        syncState = SyncState.DIRTY,
        remoteFileId = null,
        remoteVersion = null
    )

    fun conflictTitle(title: String): String {
        val base = title.ifBlank { "Untitled" }
        return "$base (Conflict copy)"
    }
}
