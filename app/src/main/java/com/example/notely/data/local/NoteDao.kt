package com.example.notely.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {

    @Query("SELECT * FROM notes WHERE trashed = 0 AND archived = 0 ORDER BY pinned DESC, updatedAt DESC")
    fun observeActive(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE trashed = 0 AND archived = 1 ORDER BY updatedAt DESC")
    fun observeArchived(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE trashed = 1 ORDER BY deletedAt DESC")
    fun observeTrash(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE id = :id")
    fun observeById(id: String): Flow<NoteEntity?>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun getById(id: String): NoteEntity?

    @Query(
        "SELECT * FROM notes WHERE trashed = 0 AND archived = 0 AND " +
            "(title LIKE '%' || :query || '%' OR body LIKE '%' || :query || '%' OR labels LIKE '%' || :query || '%') " +
            "ORDER BY pinned DESC, updatedAt DESC"
    )
    fun search(query: String): Flow<List<NoteEntity>>

    /**
     * A note that believes it is on the server but whose file the folder listing did not return:
     * the file is gone, so the note has to go up again. This is what stops the app reporting
     * "up to date" against an empty folder.
     */
    @Query(
        "UPDATE notes SET syncState = 'DIRTY' " +
            "WHERE syncState = 'SYNCED' AND (remoteFileId IS NULL OR remoteFileId NOT IN (:remoteIds))"
    )
    suspend fun markDirtyWhereRemoteMissing(remoteIds: List<String>): Int

    /** The file this note points at is gone: put the note back in the queue, do not delete it. */
    @Query("UPDATE notes SET syncState = 'DIRTY' WHERE remoteFileId = :fileId")
    suspend fun markDirtyByRemoteFileId(fileId: String): Int

    @Query("UPDATE notes SET syncState = 'DIRTY' WHERE syncState = 'SYNCED'")
    suspend fun markAllSyncedDirty(): Int

    @Query("SELECT * FROM notes WHERE syncState != 'SYNCED'")
    suspend fun getPendingSync(): List<NoteEntity>

    @Query("SELECT * FROM notes WHERE remoteFileId IS NOT NULL")
    suspend fun getWithRemoteFile(): List<NoteEntity>

    @Query("SELECT * FROM notes WHERE remoteFileId = :fileId LIMIT 1")
    suspend fun getByRemoteFileId(fileId: String): NoteEntity?

    @Query("SELECT * FROM notes")
    suspend fun getAll(): List<NoteEntity>

    @Query("SELECT labels FROM notes WHERE trashed = 0 AND archived = 0")
    fun observeLabelRows(): Flow<List<String>>

    @Query("SELECT * FROM notes WHERE trashed = 1 AND deletedAt IS NOT NULL AND deletedAt < :cutoff")
    suspend fun getTrashedOlderThan(cutoff: Long): List<NoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: NoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(notes: List<NoteEntity>)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM notes WHERE trashed = 1 AND deletedAt IS NOT NULL AND deletedAt < :cutoff")
    suspend fun purgeTrashedOlderThan(cutoff: Long)

    @Query("SELECT COUNT(*) FROM notes")
    suspend fun count(): Int
}
