package com.example.notely.domain

import kotlinx.serialization.Serializable

/** One checklist row inside a note. */
@Serializable
data class ChecklistItem(
    val id: String,
    val text: String,
    val checked: Boolean = false
)

enum class SyncState {
    DIRTY,
    SYNCED,
    PENDING_DELETE
}

enum class NoteSort(val label: String) {
    UPDATED("Updated"),
    CREATED("Created"),
    TITLE("Title")
}

data class Note(
    val id: String,
    val title: String,
    val body: String,
    val checklist: List<ChecklistItem>,
    /**
     * The old palette ordinal and the old style ordinal. Nothing draws with them any more; they are
     * carried so that a note written by an older build keeps its values through a save and through
     * sync instead of being silently rewritten.
     */
    val color: Int = 0,
    val style: Int = 0,
    /** One of the thirteen style ids, or null when the app chooses. */
    val cardStyle: String? = null,
    /** JSON for the few extra fields a style prints: a book's author, a rating, a week of days. */
    val styleMeta: String? = null,
    /**
     * JSON for the note's formatting, schema 1, or null when the note is plain text. The characters
     * live in [body]; this only says how they are drawn, so search, sync and previews keep reading
     * [body] exactly as before.
     */
    val richSpans: String? = null,
    val labels: List<String>,
    val pinned: Boolean,
    val archived: Boolean,
    val trashed: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState,
    val remoteFileId: String?,
    val remoteVersion: String?
) {
    val isEmpty: Boolean get() = title.isBlank() && body.isBlank() && checklist.isEmpty()

    fun preview(): String = when {
        body.isNotBlank() -> body
        checklist.isNotEmpty() -> checklist.joinToString("  ") { (if (it.checked) "[x] " else "[ ] ") + it.text }
        else -> ""
    }

    fun wordCount(): Int = (title + " " + body).trim().split(Regex("\\s+")).count { it.isNotBlank() }
    fun charCount(): Int = title.length + body.length
}
