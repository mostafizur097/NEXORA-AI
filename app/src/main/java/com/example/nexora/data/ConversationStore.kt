package com.example.nexora.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class ChatThread(
    val id: String,
    val title: String,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val isTemporary: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val messages: List<ChatMessageEntity> = emptyList()
)

data class UsageStats(
    val totalPrompts: Int = 0,
    val totalAiReplies: Int = 0,
    val totalVoicePrompts: Int = 0,
    val totalStudioRuns: Int = 0,
    val totalAttachmentsAnalyzed: Int = 0
)

/**
 * Lightweight, zero-migration-risk JSON store for V2.0 multi-conversation threads
 * and usage analytics. Works seamlessly alongside existing Room storage.
 */
class ConversationStore(context: Context) {
    private val prefs: SharedPreferences? = runCatching {
        context.applicationContext.getSharedPreferences("bhabona_v2_conversations", Context.MODE_PRIVATE)
    }.getOrNull()

    private val _threads: MutableStateFlow<List<ChatThread>>
    val threads: StateFlow<List<ChatThread>>

    private val _activeThreadId: MutableStateFlow<String>
    val activeThreadId: StateFlow<String>

    private val _stats = MutableStateFlow(loadStats())
    val stats: StateFlow<UsageStats> = _stats.asStateFlow()

    init {
        val loaded = loadThreads()
        val hasActive = loaded.firstOrNull { !it.isArchived }
        val finalThreads = if (hasActive != null) {
            loaded
        } else {
            val welcome = ChatThread(
                id = UUID.randomUUID().toString(),
                title = "Welcome Chat",
                isTemporary = false
            )
            val next = listOf(welcome) + loaded
            persistThreads(next)
            next
        }
        val initialActiveId = finalThreads.first { !it.isArchived }.id
        _threads = MutableStateFlow(finalThreads)
        threads = _threads.asStateFlow()
        _activeThreadId = MutableStateFlow(initialActiveId)
        activeThreadId = _activeThreadId.asStateFlow()
    }

    fun getActiveThread(): ChatThread {
        val id = _activeThreadId.value
        return _threads.value.firstOrNull { it.id == id }
            ?: _threads.value.firstOrNull()
            ?: createNewThread(title = "New Chat", isTemporary = false)
    }

    fun seedFromLegacyMessagesIfEmpty(legacy: List<ChatMessageEntity>) {
        if (legacy.isEmpty()) return
        val active = getActiveThread()
        if (active.messages.isNotEmpty() || active.isTemporary) return
        val firstUserTitle = legacy.firstOrNull { it.role == "user" }?.text?.take(34) ?: "Conversation"
        val updated = active.copy(
            title = firstUserTitle,
            messages = legacy,
            updatedAt = legacy.lastOrNull()?.timestamp ?: System.currentTimeMillis()
        )
        updateThread(updated)
    }

    fun createNewThread(title: String = "New Chat", isTemporary: Boolean = false): ChatThread {
        val thread = ChatThread(
            id = UUID.randomUUID().toString(),
            title = title,
            isTemporary = isTemporary
        )
        val next = listOf(thread) + _threads.value
        _threads.value = next
        _activeThreadId.value = thread.id
        persistThreads(next)
        return thread
    }

    fun selectThread(id: String) {
        if (_threads.value.any { it.id == id }) {
            _activeThreadId.value = id
        }
    }

    fun appendMessage(threadId: String, message: ChatMessageEntity) {
        val next = _threads.value.map { t ->
            if (t.id != threadId) t
            else {
                val shouldAutoTitle = t.messages.none { it.role == "user" } &&
                    message.role == "user" &&
                    (t.title == "New Chat" || t.title == "Welcome Chat" || t.title == "Temporary Chat")
                val autoTitle = if (shouldAutoTitle) {
                    message.text.trim().replace("\n", " ").take(36).ifBlank { t.title }
                } else t.title
                t.copy(
                    title = autoTitle,
                    messages = t.messages + message,
                    updatedAt = System.currentTimeMillis()
                )
            }
        }.sortedWith(compareByDescending<ChatThread> { it.isPinned }.thenByDescending { it.updatedAt })
        _threads.value = next
        persistThreads(next)
    }

    fun renameThread(id: String, newTitle: String) {
        val clean = newTitle.trim().take(60)
        if (clean.isBlank()) return
        val next = _threads.value.map { if (it.id == id) it.copy(title = clean, updatedAt = System.currentTimeMillis()) else it }
        _threads.value = next
        persistThreads(next)
    }

    fun togglePin(id: String) {
        val next = _threads.value.map { if (it.id == id) it.copy(isPinned = !it.isPinned) else it }
            .sortedWith(compareByDescending<ChatThread> { it.isPinned }.thenByDescending { it.updatedAt })
        _threads.value = next
        persistThreads(next)
    }

    fun toggleArchive(id: String) {
        val next = _threads.value.map { if (it.id == id) it.copy(isArchived = !it.isArchived) else it }
        _threads.value = next
        persistThreads(next)
    }

    fun deleteThread(id: String) {
        val filtered = _threads.value.filterNot { it.id == id }
        _threads.value = filtered
        if (_activeThreadId.value == id) {
            val fallback = filtered.firstOrNull { !it.isArchived } ?: createNewThread()
            _activeThreadId.value = fallback.id
        }
        persistThreads(_threads.value)
    }

    fun clearThreadMessages(id: String) {
        val next = _threads.value.map {
            if (it.id == id) it.copy(messages = emptyList(), updatedAt = System.currentTimeMillis()) else it
        }
        _threads.value = next
        persistThreads(next)
    }

    fun clearAllThreads() {
        _threads.value = emptyList()
        val fresh = createNewThread(title = "New Chat")
        _activeThreadId.value = fresh.id
        persistThreads(_threads.value)
    }

    fun exportThreadMarkdown(id: String): String {
        val thread = _threads.value.firstOrNull { it.id == id } ?: return ""
        val sb = StringBuilder()
        sb.appendLine("# ${thread.title}")
        sb.appendLine()
        thread.messages.forEach { m ->
            val speaker = if (m.role == "user") "**You**" else "**Bhabona AI**"
            sb.appendLine("$speaker: ${m.text}")
            sb.appendLine()
        }
        return sb.toString()
    }

    fun recordPrompt(fromVoice: Boolean) {
        val s = _stats.value
        val next = s.copy(
            totalPrompts = s.totalPrompts + 1,
            totalVoicePrompts = s.totalVoicePrompts + if (fromVoice) 1 else 0
        )
        _stats.value = next
        persistStats(next)
    }

    fun recordAiReply() {
        val next = _stats.value.copy(totalAiReplies = _stats.value.totalAiReplies + 1)
        _stats.value = next
        persistStats(next)
    }

    fun recordStudioRun(withAttachment: Boolean = false) {
        val s = _stats.value
        val next = s.copy(
            totalStudioRuns = s.totalStudioRuns + 1,
            totalAttachmentsAnalyzed = s.totalAttachmentsAnalyzed + if (withAttachment) 1 else 0
        )
        _stats.value = next
        persistStats(next)
    }

    fun recordAttachmentAnalyzed() {
        val next = _stats.value.copy(totalAttachmentsAnalyzed = _stats.value.totalAttachmentsAnalyzed + 1)
        _stats.value = next
        persistStats(next)
    }

    private fun updateThread(updated: ChatThread) {
        val next = _threads.value.map { if (it.id == updated.id) updated else it }
        _threads.value = next
        persistThreads(next)
    }

    private fun loadThreads(): List<ChatThread> {
        val raw = prefs?.getString("threads_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    if (o.optBoolean("isTemporary", false)) continue
                    val msgArr = o.optJSONArray("messages") ?: JSONArray()
                    val msgs = buildList {
                        for (j in 0 until msgArr.length()) {
                            val mo = msgArr.getJSONObject(j)
                            add(
                                ChatMessageEntity(
                                    id = mo.optLong("id", j.toLong()),
                                    role = mo.optString("role", "model"),
                                    text = mo.optString("text", ""),
                                    language = mo.optString("language", "en"),
                                    intentTag = mo.optString("intentTag", "CHAT"),
                                    modelUsed = mo.optString("modelUsed", ""),
                                    timestamp = mo.optLong("timestamp", 0L)
                                )
                            )
                        }
                    }
                    add(
                        ChatThread(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            title = o.optString("title", "Chat"),
                            isPinned = o.optBoolean("isPinned", false),
                            isArchived = o.optBoolean("isArchived", false),
                            isTemporary = false,
                            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                            updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                            messages = msgs
                        )
                    )
                }
            }.sortedWith(compareByDescending<ChatThread> { it.isPinned }.thenByDescending { it.updatedAt })
        }.getOrDefault(emptyList())
    }

    private fun persistThreads(list: List<ChatThread>) {
        runCatching {
            val arr = JSONArray()
            list.filterNot { it.isTemporary }.take(40).forEach { t ->
                val msgArr = JSONArray()
                t.messages.takeLast(120).forEach { m ->
                    msgArr.put(
                        JSONObject()
                            .put("id", m.id)
                            .put("role", m.role)
                            .put("text", m.text)
                            .put("language", m.language)
                            .put("intentTag", m.intentTag)
                            .put("modelUsed", m.modelUsed)
                            .put("timestamp", m.timestamp)
                    )
                }
                arr.put(
                    JSONObject()
                        .put("id", t.id)
                        .put("title", t.title)
                        .put("isPinned", t.isPinned)
                        .put("isArchived", t.isArchived)
                        .put("isTemporary", false)
                        .put("createdAt", t.createdAt)
                        .put("updatedAt", t.updatedAt)
                        .put("messages", msgArr)
                )
            }
            prefs?.edit()?.putString("threads_json", arr.toString())?.apply()
        }
    }

    private fun loadStats(): UsageStats {
        val p = prefs ?: return UsageStats()
        return UsageStats(
            totalPrompts = p.getInt("stat_prompts", 0),
            totalAiReplies = p.getInt("stat_replies", 0),
            totalVoicePrompts = p.getInt("stat_voice", 0),
            totalStudioRuns = p.getInt("stat_studio", 0),
            totalAttachmentsAnalyzed = p.getInt("stat_attach", 0)
        )
    }

    private fun persistStats(s: UsageStats) {
        runCatching {
            prefs?.edit()
                ?.putInt("stat_prompts", s.totalPrompts)
                ?.putInt("stat_replies", s.totalAiReplies)
                ?.putInt("stat_voice", s.totalVoicePrompts)
                ?.putInt("stat_studio", s.totalStudioRuns)
                ?.putInt("stat_attach", s.totalAttachmentsAnalyzed)
                ?.apply()
        }
    }
}
