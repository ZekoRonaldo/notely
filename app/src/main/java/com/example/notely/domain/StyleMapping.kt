package com.example.notely.domain

/**
 * Which style a note gets when it has none of its own. The rules are the spec's: match the note's
 * category or a tag, case-insensitively, in English or Arabic, and otherwise fall back to a style
 * chosen from a hash of the note id so the same note always looks the same.
 */
object StyleMapping {

    private data class Rule(val style: NoteStyleId, val words: List<String>)

    private val rules = listOf(
        Rule(
            NoteStyleId.FROSTED_GLASS,
            listOf("travel", "trip", "plans abroad", "abroad", "سفر", "رحلات", "رحله", "السفر")
        ),
        Rule(
            NoteStyleId.GLASS_DAWN,
            listOf("daily plan", "plan", "checklist", "checklists", "to-do", "todo", "tasks", "خطة", "خطه", "مهام", "قائمة")
        ),
        Rule(
            NoteStyleId.GLASS_VOICE,
            listOf("voice", "audio", "recording", "صوت", "تسجيل")
        ),
        Rule(
            NoteStyleId.EDITORIAL_MAGAZINE,
            listOf("writing", "essay", "essays", "article", "articles", "مقال", "مقالات", "كتابة")
        ),
        Rule(
            NoteStyleId.BOOK_REVIEW,
            listOf("reading", "books", "book", "قراءة", "كتب", "كتاب")
        ),
        Rule(
            NoteStyleId.AURORA_DARK,
            listOf("focus", "projects", "project", "work", "تركيز", "عمل", "مشروع", "مشاريع")
        ),
        Rule(
            NoteStyleId.AURORA_RING,
            listOf("goals", "goal", "progress", "أهداف", "هدف", "تقدم")
        ),
        Rule(
            NoteStyleId.DREAM_JOURNAL,
            listOf("dreams", "dream", "sleep", "journal", "أحلام", "حلم", "نوم", "مذكرات")
        ),
        Rule(
            NoteStyleId.HABIT_STREAK,
            listOf("habits", "habit", "routines", "routine", "عادات", "عادة", "روتين")
        ),
        Rule(
            NoteStyleId.TERMINAL,
            listOf("code", "commands", "snippets", "snippet", "كود", "برمجة", "أوامر")
        ),
        Rule(
            NoteStyleId.LOGCAT,
            listOf("debug", "logs", "log", "dev", "تصحيح", "سجلات")
        ),
        Rule(
            NoteStyleId.TICKET,
            listOf("reminders", "reminder", "events", "event", "تذكير", "مواعيد", "حدث")
        ),
        Rule(
            NoteStyleId.BOARDING_PASS,
            listOf("flights", "flight", "boarding", "طيران", "رحلة طيران")
        )
    )

    /** The styles the fallback hash spreads over, in the spec's order. */
    private val fallbackOrder = NoteStyleId.entries

    /**
     * [categories] is the note's labels, first one first. [hasAudio] marks a note that carries an
     * audio attachment, which the voice style claims before any category does.
     */
    fun automatic(categories: List<String>, hasAudio: Boolean, noteId: String): NoteStyleId {
        if (hasAudio) return NoteStyleId.GLASS_VOICE
        val text = categories.joinToString(" ").lowercase()
        if (text.isNotBlank()) {
            rules.forEach { rule ->
                if (rule.words.any { word -> text.contains(word.lowercase()) }) return rule.style
            }
        }
        return fallbackFor(noteId)
    }

    /** Deterministic by note id, so a note never changes style between two draws. */
    fun fallbackFor(noteId: String): NoteStyleId {
        val index = Math.floorMod(noteId.hashCode(), fallbackOrder.size)
        return fallbackOrder[index]
    }

    /** The style a note draws with: its own if it has one, otherwise the automatic choice. */
    fun resolve(
        stored: String?,
        categories: List<String>,
        hasAudio: Boolean,
        noteId: String,
        mode: StyleMode,
        single: NoteStyleId
    ): NoteStyleId {
        NoteStyleId.fromId(stored)?.let { return it }
        return when (mode) {
            StyleMode.SINGLE -> single
            StyleMode.AUTOMATIC -> automatic(categories, hasAudio, noteId)
        }
    }
}
