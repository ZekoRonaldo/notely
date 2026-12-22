package com.example.notely.sync

import com.example.notely.data.repository.NotesRepository
import com.example.notely.domain.Note
import com.example.notely.domain.SyncState
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The whole sync, in one place, in an order that can be interrupted at any point without losing a
 * note: pull first so a remote change is never overwritten by a stale push, then push what is dirty,
 * then finish the deletes whose tombstones have been written.
 *
 * Everything that talks to the network sits behind [RemoteStore], so this class is exercised by the
 * tests against a fake store rather than against Google.
 */
@Singleton
class SyncEngine @Inject constructor(
    private val notes: NotesRepository,
    private val remote: RemoteStore,
    private val state: SyncStateStore,
    private val config: SyncConfig,
    private val clock: TimeSource
) {

    suspend fun sync(): SyncOutcome {
        if (!config.isConfigured) return SyncOutcome.NotConfigured

        var pulled = 0
        var pushed = 0
        var deleted = 0
        var conflicts = 0
        var failed = 0
        var skipped = 0
        var listed = 0
        var firstFailure: SyncFailure? = null

        try {
            val pageToken = state.read().pageToken
            if (pageToken.isNullOrBlank()) {
                val files = remote.listAll()
                listed = files.size
                for (file in files) {
                    if (file.unreadable) {
                        skipped++
                        continue
                    }
                    val note = file.note ?: continue
                    val counts = applyRemote(note, file)
                    pulled += counts.pulled
                    deleted += counts.deleted
                    conflicts += counts.conflicts
                }
                state.setPageToken(remote.startPageToken())
            } else {
                var token: String? = pageToken
                while (token != null) {
                    val page = remote.changes(token)
                    listed += page.files.size
                    for (fileId in page.removedFileIds) {
                        if (applyRemoval(fileId)) deleted++
                    }
                    for (file in page.files) {
                        if (file.unreadable) {
                            skipped++
                            continue
                        }
                        val note = file.note ?: continue
                        val counts = applyRemote(note, file)
                        pulled += counts.pulled
                        deleted += counts.deleted
                        conflicts += counts.conflicts
                    }
                    token = page.nextPageToken
                    if (token == null) state.setPageToken(page.newStartPageToken)
                }
            }
        } catch (e: RemoteException) {
            return SyncOutcome.Failed(e.failure)
        } catch (e: IOException) {
            return SyncOutcome.Failed(SyncFailure.Offline)
        }

        for (note in notes.pendingSync()) {
            try {
                when {
                    note.syncState == SyncState.PENDING_DELETE -> {
                        pushTombstone(note)
                        deleted++
                    }

                    note.trashed -> {
                        pushTombstone(note)
                        deleted++
                    }

                    else -> {
                        pushNote(note)
                        pushed++
                    }
                }
            } catch (e: RemoteException) {
                failed++
                if (firstFailure == null) firstFailure = e.failure
                if (e.failure is SyncFailure.NeedsSignIn) break
            } catch (e: IOException) {
                failed++
                if (firstFailure == null) firstFailure = e.failureOrOffline()
            }
        }

        val finishedAt = clock.now()
        val failure = firstFailure
        return if (failed > 0 && failure != null) {
            // A run that failed to move anything does not get a last-synced stamp: the stamp is a
            // claim that the round trip happened, and a failed one did not.
            SyncOutcome.PartlyDone(pushed, pulled, failed, failure, finishedAt, skipped)
        } else {
            state.recordRun(finishedAt, "ok")
            SyncOutcome.Success(pushed, pulled, deleted, conflicts, finishedAt, skipped, listed)
        }
    }

    /** Files in the app folder that cannot be read as notes, so the UI can offer to remove them. */
    suspend fun unreadableFiles(): List<String> =
        remote.listAll().filter { it.unreadable }.map { it.fileId }

    /** Removes one file from the app folder. Used only by the repair action. */
    suspend fun deleteFile(fileId: String) = remote.delete(fileId)

    private fun Throwable.failureOrOffline(): SyncFailure =
        if (this is RemoteException) failure else SyncFailure.Offline

    private data class Counts(val pulled: Int = 0, val deleted: Int = 0, val conflicts: Int = 0)

    private suspend fun applyRemote(remoteNote: RemoteNote, file: RemoteFile): Counts {
        val local = notes.get(remoteNote.id)
        val result = MergeEngine.merge(local, remoteNote, file.fileId, file.modifiedAt)
        return when (result.action) {
            MergeAction.INSERT_LOCAL, MergeAction.UPDATE_LOCAL -> {
                notes.upsert(result.note!!)
                Counts(pulled = 1)
            }

            MergeAction.DELETE_LOCAL -> {
                local?.let { notes.deleteForever(it.id) }
                Counts(deleted = 1)
            }

            MergeAction.REMOTE_WINS_WITH_CONFLICT -> {
                notes.upsert(result.note!!)
                result.conflictCopy?.let { notes.upsert(it) }
                Counts(pulled = 1, conflicts = 1)
            }

            // The local edit stays dirty and goes out in the push phase of this same run.
            MergeAction.KEEP_LOCAL_PUSH -> Counts()
            MergeAction.NOTHING -> Counts()
        }
    }

    /** A file that vanished from the change feed: honour it unless this device edited the note since. */
    private suspend fun applyRemoval(fileId: String): Boolean {
        val local = notes.byRemoteFileId(fileId) ?: return false
        if (local.syncState == SyncState.DIRTY) return false
        notes.deleteForever(local.id)
        return true
    }

    private suspend fun pushNote(note: Note) {
        val payload = RemoteNote.from(note)
        val stored = if (note.remoteFileId == null) {
            remote.create(payload)
        } else {
            remote.update(note.remoteFileId, payload)
        }
        notes.markSynced(note.id, stored.fileId, stored.modifiedAt.toString())
    }

    private suspend fun pushTombstone(note: Note) {
        if (note.remoteFileId != null) {
            remote.update(note.remoteFileId, RemoteNote.tombstone(note))
        }
        notes.deleteForever(note.id)
    }
}
