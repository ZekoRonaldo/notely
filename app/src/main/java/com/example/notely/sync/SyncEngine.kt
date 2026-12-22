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
            // Always look at the whole folder first. The change feed can only say what happened
            // since its token, so on its own it can never tell us that a file we believe in is
            // gone, and a fresh install would hear nothing at all about files that already exist.
            val stored = state.read()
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

            // Removals since the last run, from the feed. A stale token is not worth failing over:
            // the listing above has already told us what exists.
            if (!stored.pageToken.isNullOrBlank()) {
                try {
                    for (fileId in remote.changes(stored.pageToken).removedFileIds) {
                        if (applyRemoval(fileId)) deleted++
                    }
                } catch (e: RemoteException) {
                    // Ignore: the full listing is the authority.
                }
            }

            // A note that thinks it is uploaded but whose file is not in the folder has to go up
            // again. Without this the app reports "already up to date" against an empty folder.
            notes.reconcileWithRemote(files.map { it.fileId }.toSet())

            // An empty folder has no position worth remembering.
            state.setPageToken(if (files.isEmpty()) null else remote.startPageToken())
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

        // Remember where the folder is now, after this run's own uploads. A folder that is still
        // empty has no position worth keeping, so a stale token cannot outlive the files it saw.
        state.setPageToken(if (listed == 0 && pushed == 0 && deleted == 0) null else remote.startPageToken())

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
    suspend fun unreadableFiles(): List<RemoteFile> =
        remote.listAll().filter { it.unreadable }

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
