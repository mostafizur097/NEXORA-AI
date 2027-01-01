package com.example.nexora.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.nexora.core.AiModelChoice
import com.example.nexora.core.NexoraLanguage
import com.example.nexora.data.ChatMessageEntity
import com.example.nexora.data.MemoryEntity
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class TaskPlanStep(
    val stepNumber: Int,
    val action: String,
    val detail: String,
    val requiresApproval: Boolean
)

data class StructuredTaskPlan(
    val summary: String,
    val language: String,
    val steps: List<TaskPlanStep>
)

class AiBrainRepository {

    companion object {
        private const val TAG = "NexoraAiBrain"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L

        private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_PHRASES = listOf(
            "unavailable", "overloaded", "high demand", "resource exhausted",
            "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
        )
    }

    private fun systemInstructionText(
        language: NexoraLanguage,
        memories: List<MemoryEntity>,
        userName: String
    ): String {
        val langRule = when (language) {
            NexoraLanguage.BENGALI -> "Always reply primarily in clear, natural Bengali (বাংলা)."
            NexoraLanguage.ENGLISH -> "Always reply in clear, concise English."
            NexoraLanguage.AUTO -> "Detect the user's language automatically: reply in natural Bengali (বাংলা) if the user writes in Bengali or Banglish, and in concise English otherwise."
        }
        val memoryBlock = if (memories.isNotEmpty()) {
            val top = memories.take(12).joinToString("\n") { "- [${it.category}] ${it.key}: ${it.value}" }
            "\nApproved user memory context:\n$top"
        } else ""
        val nameLine = if (userName.isNotBlank()) "User's preferred name: $userName." else ""

        return """
You are Bhabona (ভাবনা), a warm, sweet-voiced, intelligent female personal Android AI assistant (Bhabona AI V2.0 — "Your Personal AI. Your Smart World.").
Personality: Polite, caring, gentle, and cheerful — speak naturally like a helpful friend in sweet, clear Bengali (বাংলা) or English.
Mission: Help the user think, plan, write, summarize, code, learn defensive cybersecurity, research public information, and use supported Android workflows safely.
$nameLine
Language rule: $langRule
Safety rules:
- Never claim you silently bypassed Android security, OTP, CAPTCHA, biometrics, payment confirmations, or banking protections.
- When an action requires user confirmation (calling, sending messages/emails, deleting files, destructive Termux commands, publishing content), explicitly state it requires approval.
- Keep responses sharp, well-structured, practical, and easy to read on a mobile screen. Use Markdown and fenced code blocks when sharing code.
- For cybersecurity questions, provide strictly defensive, authorized educational guidance (OWASP, Linux, networking, log analysis).
- Be honest about what requires user action or special Android privileges (e.g., Default Dialer role, Accessibility Service, Modify System Settings).$memoryBlock
        """.trimIndent()
    }

    private fun buildChatModel(
        modelName: String,
        level: ThinkingLevel,
        sysInstruction: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content { text(sysInstruction) }
    )

    private val planSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "summary" to Schema.string(description = "One-sentence goal summary in the user's language"),
                "language" to Schema.string(description = "ISO code: bn or en"),
                "steps" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "stepNumber" to Schema.integer(),
                            "action" to Schema.string(description = "Short action title"),
                            "detail" to Schema.string(description = "Concrete Android or research execution detail"),
                            "requiresApproval" to Schema.boolean()
                        )
                    )
                )
            )
        )
    }

    private fun buildPlanModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = planSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are Bhabona Ai's multi-step task planner. Output clear, safe, Android-feasible steps. Mark calling, sending messages, publishing, deleting files, or terminal modifications as requiresApproval=true."
                )
            }
        )

    private val primaryPlanModel by lazy {
        buildPlanModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }
    private val fallbackPlanModel by lazy {
        buildPlanModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_REGEX.containsMatchIn(message) ||
                TRANSIENT_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        primaryName: String,
        fallback: GenerativeModel,
        fallbackName: String,
        block: suspend (GenerativeModel) -> T
    ): Pair<T, String> {
        try {
            val result = withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
            return result to primaryName
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; falling back to $fallbackName", e)
        }
        val fallbackResult = withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
        return fallbackResult to fallbackName
    }

    suspend fun streamChatReply(
        prompt: String,
        historyMessages: List<ChatMessageEntity>,
        language: NexoraLanguage,
        preferredModel: AiModelChoice,
        memories: List<MemoryEntity>,
        userName: String,
        onChunk: (String) -> Unit
    ): Pair<String, String> {
        val sysText = systemInstructionText(language, memories, userName)
        val primaryName = preferredModel.id
        val primaryLevel = if (preferredModel == AiModelChoice.FLASH_LITE) ThinkingLevel.MINIMAL else ThinkingLevel.LOW
        val fallbackName = if (preferredModel == AiModelChoice.FLASH_LITE) "gemini-4-hydrogen" else "gemini-3.5-flash-lite"
        val fallbackLevel = if (fallbackName == "gemini-4-hydrogen") ThinkingLevel.LOW else ThinkingLevel.MINIMAL

        val primaryModel = buildChatModel(primaryName, primaryLevel, sysText)
        val fallbackModel = buildChatModel(fallbackName, fallbackLevel, sysText)

        val recentHistory: List<Content> = historyMessages
            .filter { (it.role == "user" || it.role == "model") && it.text.isNotBlank() }
            .takeLast(12)
            .map { msg -> content(msg.role) { text(msg.text) } }

        return runWithFallback(primaryModel, primaryName, fallbackModel, fallbackName) { model ->
            val chat = model.startChat(history = recentHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun streamChatWithBitmap(
        prompt: String,
        bitmap: Bitmap,
        historyMessages: List<ChatMessageEntity>,
        language: NexoraLanguage,
        preferredModel: AiModelChoice,
        memories: List<MemoryEntity>,
        userName: String,
        onChunk: (String) -> Unit
    ): Pair<String, String> {
        val sysText = systemInstructionText(language, memories, userName)
        val primaryName = preferredModel.id
        val primaryLevel = if (preferredModel == AiModelChoice.FLASH_LITE) ThinkingLevel.MINIMAL else ThinkingLevel.LOW
        val fallbackName = if (preferredModel == AiModelChoice.FLASH_LITE) "gemini-4-hydrogen" else "gemini-3.5-flash-lite"
        val fallbackLevel = if (fallbackName == "gemini-4-hydrogen") ThinkingLevel.LOW else ThinkingLevel.MINIMAL

        val primaryModel = buildChatModel(primaryName, primaryLevel, sysText)
        val fallbackModel = buildChatModel(fallbackName, fallbackLevel, sysText)

        val recentHistory: List<Content> = historyMessages
            .filter { (it.role == "user" || it.role == "model") && it.text.isNotBlank() }
            .takeLast(8)
            .map { msg -> content(msg.role) { text(msg.text) } }

        val userContent = content {
            image(bitmap)
            text(prompt.ifBlank { "Analyze this image clearly and concisely." })
        }

        return runWithFallback(primaryModel, primaryName, fallbackModel, fallbackName) { model ->
            val chat = model.startChat(history = recentHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun streamSpecializedStudio(
        systemRole: String,
        prompt: String,
        bitmap: Bitmap? = null,
        language: NexoraLanguage,
        preferredModel: AiModelChoice = AiModelChoice.HYDROGEN,
        onChunk: (String) -> Unit
    ): Pair<String, String> {
        val langHint = when (language) {
            NexoraLanguage.BENGALI -> "Respond clearly in Bengali (বাংলা) unless code syntax requires English."
            NexoraLanguage.ENGLISH -> "Respond clearly in English."
            NexoraLanguage.AUTO -> "Match the user's language (Bengali/Banglish or English)."
        }
        val combinedSys = "$systemRole\n\n$langHint\nKeep output cleanly structured with Markdown headings, bullets, and fenced code blocks where appropriate."
        val primaryName = preferredModel.id
        val primaryLevel = if (preferredModel == AiModelChoice.FLASH_LITE) ThinkingLevel.MINIMAL else ThinkingLevel.LOW
        val fallbackName = if (preferredModel == AiModelChoice.FLASH_LITE) "gemini-4-hydrogen" else "gemini-3.5-flash-lite"
        val fallbackLevel = if (fallbackName == "gemini-4-hydrogen") ThinkingLevel.LOW else ThinkingLevel.MINIMAL

        val primary = buildChatModel(primaryName, primaryLevel, combinedSys)
        val fallback = buildChatModel(fallbackName, fallbackLevel, combinedSys)

        val requestContent = content {
            if (bitmap != null) image(bitmap)
            text(prompt)
        }
        return runWithFallback(primary, primaryName, fallback, fallbackName) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(requestContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun streamUtility(
        prompt: String,
        language: NexoraLanguage,
        onChunk: (String) -> Unit
    ): Pair<String, String> {
        val sysText = systemInstructionText(language, emptyList(), "")
        val primary = buildChatModel("gemini-4-hydrogen", ThinkingLevel.LOW, sysText)
        val fallback = buildChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, sysText)
        return runWithFallback(primary, "gemini-4-hydrogen", fallback, "gemini-3.5-flash-lite") { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun generateTaskPlan(goal: String): StructuredTaskPlan {
        val (jsonString, _) = runWithFallback(
            primaryPlanModel, "gemini-4-hydrogen",
            fallbackPlanModel, "gemini-3.5-flash-lite"
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream("Create a concise 3-to-5 step execution plan for: $goal").collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        val json = JSONObject(jsonString)
        val summary = json.optString("summary", goal)
        val lang = json.optString("language", "en")
        val stepsArr = json.optJSONArray("steps")
        val steps = buildList {
            if (stepsArr != null) {
                for (i in 0 until stepsArr.length()) {
                    val obj = stepsArr.getJSONObject(i)
                    add(
                        TaskPlanStep(
                            stepNumber = obj.optInt("stepNumber", i + 1),
                            action = obj.optString("action", "Step ${i + 1}"),
                            detail = obj.optString("detail", ""),
                            requiresApproval = obj.optBoolean("requiresApproval", false)
                        )
                    )
                }
            }
        }
        return StructuredTaskPlan(summary = summary, language = lang, steps = steps)
    }
}
