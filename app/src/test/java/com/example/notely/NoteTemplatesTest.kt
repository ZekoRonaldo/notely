package com.example.notely

import com.example.notely.domain.NoteTemplate
import com.example.notely.domain.NoteTemplates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteTemplatesTest {

    @Test
    fun blankIsEmpty() {
        val draft = NoteTemplates.build(NoteTemplate.BLANK)
        assertTrue(draft.title.isBlank())
        assertTrue(draft.body.isBlank())
        assertTrue(draft.checklist.isEmpty())
    }

    @Test
    fun checklistTemplateStartsWithRealSteps() {
        val draft = NoteTemplates.build(NoteTemplate.CHECKLIST)
        assertTrue(draft.checklist.size >= 3)
        assertTrue(draft.checklist.all { it.text.isNotBlank() })
        assertTrue(draft.checklist.all { !it.checked })
        assertTrue("ids must be unique", draft.checklist.map { it.id }.toSet().size == draft.checklist.size)
    }

    @Test
    fun meetingTemplateHasTheHeadingsPeopleForget() {
        val body = NoteTemplates.build(NoteTemplate.MEETING).body
        listOf("Agenda", "Decisions", "Actions", "Notes").forEach {
            assertTrue("meeting note should have a $it section", body.contains(it))
        }
    }

    @Test
    fun journalTemplateAsksThreeRealQuestions() {
        val body = NoteTemplates.build(NoteTemplate.JOURNAL).body
        assertTrue(body.contains("Three things from today"))
        assertTrue(body.contains("differently"))
    }

    @Test
    fun everyTemplateIsFilledInAndDatedWhereItMatters() {
        val fixedDay = 1_700_000_000_000L
        NoteTemplate.entries.forEach { template ->
            val draft = NoteTemplates.build(template, fixedDay)
            if (template != NoteTemplate.BLANK) {
                assertTrue("$template should have a title", draft.title.isNotBlank())
            }
            assertTrue("$template should not contain placeholder lorem", !draft.body.contains("lorem", ignoreCase = true))
        }
        val meeting = NoteTemplates.build(NoteTemplate.MEETING, fixedDay)
        val journal = NoteTemplates.build(NoteTemplate.JOURNAL, fixedDay)
        assertTrue(meeting.title.contains("2023") || meeting.title.contains("Nov"))
        assertTrue(journal.title.isNotBlank())
        assertEquals(3, NoteTemplate.starters.size)
    }
}
