package com.example.notely.domain

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/** A starting point for a new note. [BLANK] is the ordinary empty note. */
enum class NoteTemplate(val label: String, val blurb: String) {
    BLANK("Blank", "Start with an empty note"),
    CHECKLIST("Checklist", "A task broken into steps"),
    MEETING("Meeting note", "Agenda, decisions, and who does what"),
    JOURNAL("Journal entry", "A few honest lines about today");

    companion object {
        /** The three starters offered next to a blank note. */
        val starters: List<NoteTemplate> get() = listOf(CHECKLIST, MEETING, JOURNAL)
    }
}

data class NoteDraft(
    val title: String,
    val body: String,
    val checklist: List<ChecklistItem> = emptyList()
)

/**
 * The words a template starts with. Each one is a real skeleton someone can type into, with the
 * headings they would otherwise have to invent, and nothing that has to be deleted first.
 */
object NoteTemplates {

    private val MEETING_BODY = """
        Date:
        People:

        Agenda
        1.
        2.

        Decisions
        -

        Actions
        - Owner, what, by when

        Notes
    """.trimIndent()

    private val JOURNAL_BODY = """
        Three things from today
        1.
        2.
        3.

        What I would do differently

        Something I am looking forward to
    """.trimIndent()

    fun build(template: NoteTemplate, today: Long = System.currentTimeMillis()): NoteDraft =
        when (template) {
            NoteTemplate.BLANK -> NoteDraft(title = "", body = "")

            NoteTemplate.CHECKLIST -> NoteDraft(
                title = "Checklist",
                body = "",
                checklist = listOf(
                    "Say what done looks like",
                    "Do the first step now, however small",
                    "Ask for whatever I am missing",
                    "Check it once before calling it finished"
                ).map { ChecklistItem(id = UUID.randomUUID().toString(), text = it) }
            )

            NoteTemplate.MEETING -> NoteDraft(
                title = "Meeting, " + date(today),
                body = MEETING_BODY
            )

            NoteTemplate.JOURNAL -> NoteDraft(
                title = "Journal, " + date(today),
                body = JOURNAL_BODY
            )
        }

    private fun date(millis: Long): String =
        SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(millis))
}
