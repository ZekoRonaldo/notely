package com.example.notely.ai

import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response

sealed class AiError(message: String) : Exception(message) {
    class NoKey : AiError("No Gemini API key is saved on this phone.")
    class InvalidKey : AiError("Google rejected the API key. Check it in Settings, or create a new one in AI Studio.")
    class Quota : AiError("The key has hit its rate limit or quota. Wait a minute and try again.")
    class Offline : AiError("No internet connection. The note is safe; try again when you are back online.")
    class Timeout : AiError("The request took too long and was cancelled. Try again.")
    class Blocked(reason: String) : AiError("Gemini refused this request: $reason")
    class Empty : AiError("Gemini returned nothing. Try again, or reword the note.")
    class Server(code: Int, body: String) : AiError("Gemini returned HTTP $code. $body")
}

@Serializable
internal data class Part(val text: String? = null)

@Serializable
internal data class Content(val role: String = "user", val parts: List<Part> = emptyList())

@Serializable
internal data class SystemInstruction(val parts: List<Part> = emptyList())

/**
 * How hard the model is allowed to think before answering. Rewrites and new notes want an answer in
 * a second or two, so the app asks for LOW rather than taking the model's default of HIGH.
 * The five levels are MINIMAL, LOW, MEDIUM, HIGH and XHIGH; the field names are Google's own.
 */
@Serializable
internal data class ThinkingConfig(val thinkingLevel: String = "LOW")

@Serializable
internal data class GenerationConfig(
    val temperature: Double = 0.4,
    val topP: Double = 0.95,
    val thinkingConfig: ThinkingConfig = ThinkingConfig()
)

@Serializable
internal data class GenerateRequest(
    val contents: List<Content>,
    @SerialName("systemInstruction") val systemInstruction: SystemInstruction? = null,
    val generationConfig: GenerationConfig = GenerationConfig()
)

@Serializable
internal data class Candidate(val content: Content? = null, @SerialName("finishReason") val finishReason: String? = null)

@Serializable
internal data class PromptFeedback(@SerialName("blockReason") val blockReason: String? = null)

@Serializable
internal data class StreamChunk(
    val candidates: List<Candidate> = emptyList(),
    @SerialName("promptFeedback") val promptFeedback: PromptFeedback? = null
)

/**
 * Talks to the Gemini API with the user's own key. Nothing is stored or logged: the key is read
 * from the encrypted store for each call and never written into a request log.
 */
@Singleton
class GeminiClient @Inject constructor(
    private val client: OkHttpClient,
    private val json: Json
) {

    /** Streams the answer as text deltas. Cancelling the collector cancels the HTTP call. */
    fun stream(
        apiKey: String,
        model: String,
        action: AiAction,
        text: String,
        language: String? = null
    ): Flow<String> = flow {
        if (apiKey.isBlank()) throw AiError.NoKey()
        val body = GenerateRequest(
            contents = listOf(Content(parts = listOf(Part(PromptTemplates.userPrompt(action, text, language))))),
            systemInstruction = SystemInstruction(listOf(Part(PromptTemplates.systemPrompt(action))))
        )
        val payload = json.encodeToString(GenerateRequest.serializer(), body)
        val request = Request.Builder()
            .url("$BASE_URL/models/$model:streamGenerateContent?alt=sse")
            .addHeader("x-goog-api-key", apiKey)
            .addHeader("Content-Type", "application/json")
            .post(payload.toRequestBody(JSON_MEDIA))
            .build()

        val response: Response = try {
            client.newCall(request).execute()
        } catch (io: IOException) {
            throw AiError.Offline()
        }

        response.use { res ->
            if (!res.isSuccessful) {
                val text = runCatching { res.body?.string().orEmpty() }.getOrDefault("")
                throw when (res.code) {
                    401, 403 -> AiError.InvalidKey()
                    429 -> AiError.Quota()
                    408, 504 -> AiError.Timeout()
                    else -> AiError.Server(res.code, text.take(300))
                }
            }
            val source = res.body?.source() ?: throw AiError.Empty()
            var produced = false
            while (!source.exhausted()) {
                val line = source.readUtf8Line() ?: break
                if (!line.startsWith("data:")) continue
                val data = line.removePrefix("data:").trim()
                if (data.isEmpty() || data == "[DONE]") continue
                val chunk = runCatching { json.decodeFromString(StreamChunk.serializer(), data) }.getOrNull() ?: continue
                chunk.promptFeedback?.blockReason?.let { throw AiError.Blocked(it) }
                val delta = chunk.candidates.firstOrNull()?.content?.parts?.mapNotNull { it.text }.orEmpty().joinToString("")
                if (delta.isNotEmpty()) {
                    produced = true
                    emit(delta)
                }
            }
            if (!produced) throw AiError.Empty()
        }
    }.flowOn(Dispatchers.IO)

    companion object {
        /**
         * The model the app asks for, fixed rather than a setting: Google's model page lists it as
         * `gemini-helium`, available on the free tier, and it takes the thinking level above.
         */
        const val MODEL = "gemini-helium"

        private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
        val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    }
}
package com.example.notely.ai

import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response

sealed class AiError(message: String) : Exception(message) {
    class NoKey : AiError("No Gemini API key is saved on this phone.")
    class InvalidKey : AiError("Google rejected the API key. Check it in Settings, or create a new one in AI Studio.")
    class Quota : AiError("The key has hit its rate limit or quota. Wait a minute and try again.")
    class Offline : AiError("No internet connection. The note is safe; try again when you are back online.")
    class Timeout : AiError("The request took too long and was cancelled. Try again.")
    class Blocked(reason: String) : AiError("Gemini refused this request: $reason")
    class Empty : AiError("Gemini returned nothing. Try again, or reword the note.")
    class Server(code: Int, body: String) : AiError("Gemini returned HTTP $code. $body")
}

@Serializable
internal data class Part(val text: String? = null)

@Serializable
internal data class Content(val role: String = "user", val parts: List<Part> = emptyList())

@Serializable
internal data class SystemInstruction(val parts: List<Part> = emptyList())

@Serializable
internal data class GenerationConfig(val temperature: Double = 0.4, val topP: Double = 0.95)

@Serializable
internal data class GenerateRequest(
    val contents: List<Content>,
    @SerialName("systemInstruction") val systemInstruction: SystemInstruction? = null,
    val generationConfig: GenerationConfig = GenerationConfig()
)

@Serializable
internal data class Candidate(val content: Content? = null, @SerialName("finishReason") val finishReason: String? = null)

@Serializable
internal data class PromptFeedback(@SerialName("blockReason") val blockReason: String? = null)

@Serializable
internal data class StreamChunk(
    val candidates: List<Candidate> = emptyList(),
    @SerialName("promptFeedback") val promptFeedback: PromptFeedback? = null
)

/**
 * Talks to the Gemini API with the user's own key. Nothing is stored or logged: the key is read
 * from the encrypted store for each call and never written into a request log.
 */
@Singleton
class GeminiClient @Inject constructor(
    private val client: OkHttpClient,
    private val json: Json
) {

    /** Streams the answer as text deltas. Cancelling the collector cancels the HTTP call. */
    fun stream(
        apiKey: String,
        model: String,
        action: AiAction,
        text: String,
        language: String? = null
    ): Flow<String> = flow {
        if (apiKey.isBlank()) throw AiError.NoKey()
        val body = GenerateRequest(
            contents = listOf(Content(parts = listOf(Part(PromptTemplates.userPrompt(action, text, language))))),
            systemInstruction = SystemInstruction(listOf(Part(PromptTemplates.systemPrompt(action))))
        )
        val payload = json.encodeToString(GenerateRequest.serializer(), body)
        val request = Request.Builder()
            .url("$BASE_URL/models/$model:streamGenerateContent?alt=sse")
            .addHeader("x-goog-api-key", apiKey)
            .addHeader("Content-Type", "application/json")
            .post(payload.toRequestBody(JSON_MEDIA))
            .build()

        val response: Response = try {
            client.newCall(request).execute()
        } catch (io: IOException) {
            throw AiError.Offline()
        }

        response.use { res ->
            if (!res.isSuccessful) {
                val text = runCatching { res.body?.string().orEmpty() }.getOrDefault("")
                throw when (res.code) {
                    401, 403 -> AiError.InvalidKey()
                    429 -> AiError.Quota()
                    408, 504 -> AiError.Timeout()
                    else -> AiError.Server(res.code, text.take(300))
                }
            }
            val source = res.body?.source() ?: throw AiError.Empty()
            var produced = false
            while (!source.exhausted()) {
                val line = source.readUtf8Line() ?: break
                if (!line.startsWith("data:")) continue
                val data = line.removePrefix("data:").trim()
                if (data.isEmpty() || data == "[DONE]") continue
                val chunk = runCatching { json.decodeFromString(StreamChunk.serializer(), data) }.getOrNull() ?: continue
                chunk.promptFeedback?.blockReason?.let { throw AiError.Blocked(it) }
                val delta = chunk.candidates.firstOrNull()?.content?.parts?.mapNotNull { it.text }.orEmpty().joinToString("")
                if (delta.isNotEmpty()) {
                    produced = true
                    emit(delta)
                }
            }
            if (!produced) throw AiError.Empty()
        }
    }.flowOn(Dispatchers.IO)

    private companion object {
        const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
        val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    }
}
