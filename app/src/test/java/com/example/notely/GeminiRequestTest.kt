package com.example.notely

import com.example.notely.ai.AiAction
import com.example.notely.ai.Content
import com.example.notely.ai.GenerateRequest
import com.example.notely.ai.GeminiClient
import com.example.notely.ai.Part
import com.example.notely.ai.PromptTemplates
import com.example.notely.ai.SystemInstruction
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The request the app actually sends: the model it asks for and the thinking level it asks for.
 * Both were checked against Google's own pages on 23 Dec 2026, and both would break every call if
 * they were wrong, so they are pinned here rather than trusted.
 */
class GeminiRequestTest {

    private val json = Json { encodeDefaults = true }

    @Test
    fun theModelIsTheFastOne() {
        assertEquals("gemini-3.5-flash-lite", GeminiClient.MODEL)
    }

    @Test
    fun theRequestBodyAsksForTheLowestThinking() {
        val request = GenerateRequest(
            contents = listOf(Content(parts = listOf(Part("Rewrite this note.")))),
            systemInstruction = SystemInstruction(listOf(Part(PromptTemplates.systemPrompt(AiAction.PROFESSIONAL))))
        )
        val payload = json.encodeToString(GenerateRequest.serializer(), request)
        assertTrue(payload.contains("\"thinkingConfig\""))
        assertTrue(payload.contains("\"thinkingLevel\":\"MINIMAL\""))
    }

    @Test
    fun theLowestLevelIsTheDefaultTheAppSends() {
        val payload = json.encodeToString(GenerateRequest.serializer(), GenerateRequest(contents = emptyList()))
        assertTrue(payload.contains("\"thinkingLevel\":\"MINIMAL\""))
    }
}
