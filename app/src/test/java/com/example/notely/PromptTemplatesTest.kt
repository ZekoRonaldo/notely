package com.example.notely

import com.example.notely.ai.AiAction
import com.example.notely.ai.PromptTemplates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PromptTemplatesTest {

    @Test
    fun everyActionHasAnInstructionAndASystemPrompt() {
        AiAction.entries.forEach { action ->
            assertTrue("${action.name} has no instruction", PromptTemplates.instruction(action).isNotBlank())
            assertTrue("${action.name} has no system prompt", PromptTemplates.systemPrompt(action).isNotBlank())
        }
    }

    @Test
    fun theUserTurnCarriesTheInstructionAndTheText() {
        val prompt = PromptTemplates.userPrompt(AiAction.PROOFREAD, "teh cat sat")
        assertTrue(prompt.contains("spelling"))
        assertTrue(prompt.endsWith("teh cat sat"))
    }

    @Test
    fun translateNamesTheTargetLanguage() {
        val prompt = PromptTemplates.userPrompt(AiAction.TRANSLATE, "hello", "Arabic")
        assertTrue(prompt.contains("Arabic"))
        assertTrue(PromptTemplates.languages.contains("Arabic"))
    }

    @Test
    fun actionItemsAskForAChecklistShape() {
        val system = PromptTemplates.systemPrompt(AiAction.EXTRACT_ACTIONS)
        assertTrue(system.contains("- [ ]"))
        assertEquals(16, AiAction.entries.size)
    }
}
package com.example.notely

import com.example.notely.ai.AiAction
import com.example.notely.ai.PromptTemplates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PromptTemplatesTest {

    @Test
    fun everyActionHasAnInstructionAndASystemPrompt() {
        AiAction.entries.forEach { action ->
            assertTrue("${action.name} has no instruction", PromptTemplates.instruction(action).isNotBlank())
            assertTrue("${action.name} has no system prompt", PromptTemplates.systemPrompt(action).isNotBlank())
        }
    }

    @Test
    fun theUserTurnCarriesTheInstructionAndTheText() {
        val prompt = PromptTemplates.userPrompt(AiAction.PROOFREAD, "teh cat sat")
        assertTrue(prompt.contains("spelling"))
        assertTrue(prompt.endsWith("teh cat sat"))
    }

    @Test
    fun translateNamesTheTargetLanguage() {
        val prompt = PromptTemplates.userPrompt(AiAction.TRANSLATE, "hello", "Arabic")
        assertTrue(prompt.contains("Arabic"))
        assertTrue(PromptTemplates.languages.contains("Arabic"))
    }

    @Test
    fun actionItemsAskForAChecklistShape() {
        val system = PromptTemplates.systemPrompt(AiAction.EXTRACT_ACTIONS)
        assertTrue(system.contains("- [ ]"))
        assertEquals(12, AiAction.entries.size)
    }
}
