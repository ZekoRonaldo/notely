package com.example.notely

import com.example.notely.ai.AiAction
import com.example.notely.ai.PromptTemplates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The actions the AI panel offers, and the words each one sends to the model. */
class AiActionsTest {

    @Test
    fun everyActionHasALabelAndAnInstruction() {
        AiAction.entries.forEach { action ->
            assertTrue(action.label.isNotBlank())
            assertTrue(action.shortLabel.isNotBlank())
            assertTrue(PromptTemplates.instruction(action).isNotBlank())
            assertTrue(PromptTemplates.systemPrompt(action).isNotBlank())
        }
    }

    @Test
    fun theFourActionsHeNamedAreThere() {
        val labels = AiAction.entries.map { it.label.lowercase() }
        assertTrue(labels.any { it.contains("official email") })
        assertTrue(labels.any { it.contains("proofread") })
        assertTrue(labels.any { it.contains("grammar") })
        assertTrue(labels.any { it.contains("friendly") })
    }

    @Test
    fun officialEmailKeepsTheFactsAndAsksForAGreetingAndSignOff() {
        val system = PromptTemplates.systemPrompt(AiAction.OFFICIAL_EMAIL)
        assertTrue(system.contains("greeting"))
        assertTrue(system.contains("sign-off"))
        val instruction = PromptTemplates.instruction(AiAction.OFFICIAL_EMAIL)
        assertTrue(instruction.contains("official email"))
        assertTrue(instruction.contains("Do not invent"))
    }

    @Test
    fun grammarOnlyDoesNotAskForARewrite() {
        val instruction = PromptTemplates.instruction(AiAction.GRAMMAR_ONLY)
        assertTrue(instruction.contains("grammar"))
        assertTrue(instruction.contains("Do not reword"))
    }

    @Test
    fun friendlyAsksForToneWithoutLosingDetail() {
        val instruction = PromptTemplates.instruction(AiAction.FRIENDLY)
        assertTrue(instruction.contains("friendly"))
        assertTrue(instruction.contains("without losing any detail"))
    }

    @Test
    fun onlyWritingWorksWithoutTextInTheNote() {
        assertFalse(AiAction.WRITE.needsNoteText)
        AiAction.entries.filter { it != AiAction.WRITE }.forEach { assertTrue(it.needsNoteText) }
    }

    @Test
    fun theWritePromptCarriesTheInstruction() {
        val prompt = PromptTemplates.userPrompt(AiAction.WRITE, "Remind me to call the roofer on Thursday")
        assertTrue(prompt.contains("Write a note from this instruction"))
        assertTrue(prompt.contains("Remind me to call the roofer on Thursday"))
    }

    @Test
    fun theTranslateInstructionCarriesTheLanguage() {
        assertEquals(
            true,
            PromptTemplates.instruction(AiAction.TRANSLATE, "Arabic").contains("Arabic")
        )
    }
}
