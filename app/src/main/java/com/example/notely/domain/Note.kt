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

/** The palette a note card can use. The ordinal is what is stored in the database. */
enum class NoteColor(val label: String, val light: Long, val dark: Long) {
    DEFAULT("Default", 0xFFFFFBFE, 0xFF1C1B1F),
    CORAL("Coral", 0xFFFFD9D2, 0xFF4A2620),
    APRICOT("Apricot", 0xFFFFE3C4, 0xFF4A3418),
    LEMON("Lemon", 0xFFFFF4C2, 0xFF4A4016),
    SAGE("Sage", 0xFFDFF0D8, 0xFF24391F),
    MINT("Mint", 0xFFD3F2E7, 0xFF13332A),
    SKY("Sky", 0xFFD6E9FF, 0xFF132A44),
    PERIWINKLE("Periwinkle", 0xFFE0E0FF, 0xFF232348),
    LAVENDER("Lavender", 0xFFEEDDFF, 0xFF2F1B44),
    ROSE("Rose", 0xFFFFDCEB, 0xFF47182C),
    SAND("Sand", 0xFFF0E6D8, 0xFF3A2F22),
    SLATE("Slate", 0xFFE1E6EA, 0xFF232A2F);

    companion object {
        fun fromIndex(index: Int): NoteColor = entries.getOrElse(index) { DEFAULT }
    }
}

data class Note(
    val id: String,
    val title: String,
    val body: String,
    val checklist: List<ChecklistItem>,
    val color: NoteColor,
    val style: NoteStyle = NoteStyle.CLASSIC,
    /** Card style chosen by hand, or null when the app decides. */
    val cardStyle: String? = null,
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
