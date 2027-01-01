package com.example.nexora.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicLong

class NexoraRepository(private val context: Context) {
    private val tag = "NexoraRepo"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val idGen = AtomicLong(System.currentTimeMillis())

    @Volatile
    private var dao: NexoraDao? = null

    @Volatile
    private var useFallback = false

    private val _storageMode = MutableStateFlow("Initializing...")
    val storageMode: StateFlow<String> = _storageMode.asStateFlow()

    private val fallbackPrefs: SharedPreferences? = try {
        context.applicationContext.getSharedPreferences("nexora_local_json_store", Context.MODE_PRIVATE)
    } catch (_: Throwable) {
        null
    }

    private val _messages = MutableStateFlow<List<ChatMessageEntity>>(emptyList())
    private val _memories = MutableStateFlow<List<MemoryEntity>>(emptyList())
    private val _tasks = MutableStateFlow<List<TaskItemEntity>>(emptyList())
    private val _notes = MutableStateFlow<List<NoteEntity>>(emptyList())
    private val _aliases = MutableStateFlow<List<ContactAliasEntity>>(emptyList())
    private val _logs = MutableStateFlow<List<AutomationLogEntity>>(emptyList())
    private val _customCommands = MutableStateFlow<List<CustomCommandEntity>>(emptyList())

    val messages: Flow<List<ChatMessageEntity>> = _messages.asStateFlow()
    val memories: Flow<List<MemoryEntity>> = _memories.asStateFlow()
    val tasks: Flow<List<TaskItemEntity>> = _tasks.asStateFlow()
    val notes: Flow<List<NoteEntity>> = _notes.asStateFlow()
    val aliases: Flow<List<ContactAliasEntity>> = _aliases.asStateFlow()
    val logs: Flow<List<AutomationLogEntity>> = _logs.asStateFlow()
    val customCommands: Flow<List<CustomCommandEntity>> = _customCommands.asStateFlow()

    init {
        scope.launch {
            initializeRoomOrFallback()
        }
    }

    private fun initializeRoomOrFallback() {
        try {
            val db = NexoraDatabase.getInstance(context.applicationContext)
            val realDao = db.nexoraDao()
            dao = realDao
            _storageMode.value = "Room SQLite"
            observeRoomFlows(realDao)
        } catch (t: Throwable) {
            Log.e(tag, "Room initialization failed; switching to Safe Local Store", t)
            activateFallback()
        }
    }

    private fun activateFallback() {
        if (useFallback) return
        useFallback = true
        dao = null
        _storageMode.value = "Safe Local Store"
        loadFallbackState()
    }

    private fun observeRoomFlows(realDao: NexoraDao) {
        scope.launch {
            try {
                realDao.observeMessages().collect { _messages.value = it }
            } catch (t: Throwable) {
                Log.w(tag, "Room observeMessages failed, activating fallback", t)
                activateFallback()
            }
        }
        scope.launch {
            try {
                realDao.observeMemories().collect { _memories.value = it }
            } catch (t: Throwable) {
                Log.w(tag, "Room observeMemories failed", t)
                activateFallback()
            }
        }
        scope.launch {
            try {
                realDao.observeTasks().collect { _tasks.value = it }
            } catch (t: Throwable) {
                Log.w(tag, "Room observeTasks failed", t)
                activateFallback()
            }
        }
        scope.launch {
            try {
                realDao.observeNotes().collect { _notes.value = it }
            } catch (t: Throwable) {
                Log.w(tag, "Room observeNotes failed", t)
                activateFallback()
            }
        }
        scope.launch {
            try {
                realDao.observeAliases().collect { _aliases.value = it }
            } catch (t: Throwable) {
                Log.w(tag, "Room observeAliases failed", t)
                activateFallback()
            }
        }
        scope.launch {
            try {
                realDao.observeLogs().collect { _logs.value = it }
            } catch (t: Throwable) {
                Log.w(tag, "Room observeLogs failed", t)
                activateFallback()
            }
        }
        scope.launch {
            try {
                realDao.observeCustomCommands().collect { _customCommands.value = it }
            } catch (t: Throwable) {
                Log.w(tag, "Room observeCustomCommands failed", t)
                activateFallback()
            }
        }
    }

    private suspend fun <T> withRoom(
        fallbackBlock: () -> T,
        roomBlock: suspend (NexoraDao) -> T
    ): T = withContext(Dispatchers.IO) {
        val currentDao = dao
        if (!useFallback && currentDao != null) {
            try {
                return@withContext roomBlock(currentDao)
            } catch (t: Throwable) {
                Log.w(tag, "Room operation failed, switching to Safe Local Store", t)
                activateFallback()
            }
        }
        fallbackBlock()
    }

    suspend fun addMessage(
        role: String,
        text: String,
        language: String = "en",
        intentTag: String = "CHAT",
        modelUsed: String = ""
    ): Long {
        val entity = ChatMessageEntity(
            role = role,
            text = text,
            language = language,
            intentTag = intentTag,
            modelUsed = modelUsed
        )
        return withRoom(
            fallbackBlock = {
                val withId = entity.copy(id = idGen.incrementAndGet())
                _messages.value = _messages.value + withId
                saveFallbackMessages()
                withId.id
            },
            roomBlock = { it.insertMessage(entity) }
        )
    }

    suspend fun clearChatHistory() {
        withRoom(
            fallbackBlock = {
                _messages.value = emptyList()
                saveFallbackMessages()
            },
            roomBlock = { it.clearMessages() }
        )
    }

    suspend fun addMemory(category: String, key: String, value: String, language: String = "en"): Long {
        val entity = MemoryEntity(category = category, key = key, value = value, language = language)
        return withRoom(
            fallbackBlock = {
                val withId = entity.copy(id = idGen.incrementAndGet())
                _memories.value = listOf(withId) + _memories.value
                saveFallbackMemories()
                withId.id
            },
            roomBlock = { it.insertMemory(entity) }
        )
    }

    suspend fun updateMemory(memory: MemoryEntity) {
        withRoom(
            fallbackBlock = {
                _memories.value = _memories.value.map { if (it.id == memory.id) memory else it }
                saveFallbackMemories()
            },
            roomBlock = { it.updateMemory(memory) }
        )
    }

    suspend fun deleteMemory(memory: MemoryEntity) {
        withRoom(
            fallbackBlock = {
                _memories.value = _memories.value.filterNot { it.id == memory.id }
                saveFallbackMemories()
            },
            roomBlock = { it.deleteMemory(memory) }
        )
    }

    suspend fun getMemoriesSnapshot(): List<MemoryEntity> = withRoom(
        fallbackBlock = { _memories.value },
        roomBlock = { it.getMemoriesSnapshot() }
    )

    suspend fun addTask(title: String, description: String = "", priority: String = "MEDIUM", dueLabel: String = ""): Long {
        val entity = TaskItemEntity(title = title, description = description, priority = priority, dueLabel = dueLabel)
        return withRoom(
            fallbackBlock = {
                val withId = entity.copy(id = idGen.incrementAndGet())
                _tasks.value = listOf(withId) + _tasks.value
                saveFallbackTasks()
                withId.id
            },
            roomBlock = { it.insertTask(entity) }
        )
    }

    suspend fun toggleTask(task: TaskItemEntity) {
        val updated = task.copy(isCompleted = !task.isCompleted)
        withRoom(
            fallbackBlock = {
                _tasks.value = _tasks.value.map { if (it.id == task.id) updated else it }
                saveFallbackTasks()
            },
            roomBlock = { it.updateTask(updated) }
        )
    }

    suspend fun deleteTask(task: TaskItemEntity) {
        withRoom(
            fallbackBlock = {
                _tasks.value = _tasks.value.filterNot { it.id == task.id }
                saveFallbackTasks()
            },
            roomBlock = { it.deleteTask(task) }
        )
    }

    suspend fun addNote(title: String, content: String, category: String = "Personal"): Long {
        val entity = NoteEntity(title = title, content = content, category = category)
        return withRoom(
            fallbackBlock = {
                val withId = entity.copy(id = idGen.incrementAndGet())
                _notes.value = listOf(withId) + _notes.value
                saveFallbackNotes()
                withId.id
            },
            roomBlock = { it.insertNote(entity) }
        )
    }

    suspend fun deleteNote(note: NoteEntity) {
        withRoom(
            fallbackBlock = {
                _notes.value = _notes.value.filterNot { it.id == note.id }
                saveFallbackNotes()
            },
            roomBlock = { it.deleteNote(note) }
        )
    }

    suspend fun addAlias(alias: String, contactName: String, phoneNumber: String): Long {
        val entity = ContactAliasEntity(alias = alias, contactName = contactName, phoneNumber = phoneNumber)
        return withRoom(
            fallbackBlock = {
                val withId = entity.copy(id = idGen.incrementAndGet())
                _aliases.value = (_aliases.value + withId).sortedBy { it.alias.lowercase() }
                saveFallbackAliases()
                withId.id
            },
            roomBlock = { it.insertAlias(entity) }
        )
    }

    suspend fun deleteAlias(alias: ContactAliasEntity) {
        withRoom(
            fallbackBlock = {
                _aliases.value = _aliases.value.filterNot { it.id == alias.id }
                saveFallbackAliases()
            },
            roomBlock = { it.deleteAlias(alias) }
        )
    }

    suspend fun getAliasesSnapshot(): List<ContactAliasEntity> = withRoom(
        fallbackBlock = { _aliases.value },
        roomBlock = { it.getAliasesSnapshot() }
    )

    suspend fun logAction(command: String, language: String, intent: String, status: String, detail: String): Long {
        val entity = AutomationLogEntity(
            command = command,
            language = language,
            intent = intent,
            status = status,
            detail = detail
        )
        return withRoom(
            fallbackBlock = {
                val withId = entity.copy(id = idGen.incrementAndGet())
                _logs.value = (listOf(withId) + _logs.value).take(200)
                saveFallbackLogs()
                withId.id
            },
            roomBlock = { it.insertLog(entity) }
        )
    }

    suspend fun clearLogs() {
        withRoom(
            fallbackBlock = {
                _logs.value = emptyList()
                saveFallbackLogs()
            },
            roomBlock = { it.clearLogs() }
        )
    }

    suspend fun addCustomCommand(trigger: String, actionType: String, target: String): Long {
        val entity = CustomCommandEntity(triggerPhrase = trigger, actionType = actionType, targetValue = target)
        return withRoom(
            fallbackBlock = {
                val withId = entity.copy(id = idGen.incrementAndGet())
                _customCommands.value = listOf(withId) + _customCommands.value
                saveFallbackCommands()
                withId.id
            },
            roomBlock = { it.insertCustomCommand(entity) }
        )
    }

    suspend fun deleteCustomCommand(cmd: CustomCommandEntity) {
        withRoom(
            fallbackBlock = {
                _customCommands.value = _customCommands.value.filterNot { it.id == cmd.id }
                saveFallbackCommands()
            },
            roomBlock = { it.deleteCustomCommand(cmd) }
        )
    }

    suspend fun getCustomCommandsSnapshot(): List<CustomCommandEntity> = withRoom(
        fallbackBlock = { _customCommands.value },
        roomBlock = { it.getCustomCommandsSnapshot() }
    )

    suspend fun exportMemoriesAsJson(): String {
        val memList = getMemoriesSnapshot()
        val aliasList = getAliasesSnapshot()
        val cmdList = getCustomCommandsSnapshot()
        val root = JSONObject()
        root.put("app", "Bhabona Ai")
        root.put("version", "1.1.0")
        root.put("exportedAt", System.currentTimeMillis())

        val memArr = JSONArray()
        memList.forEach { m ->
            memArr.put(
                JSONObject()
                    .put("category", m.category)
                    .put("key", m.key)
                    .put("value", m.value)
                    .put("language", m.language)
            )
        }
        root.put("memories", memArr)

        val aliasArr = JSONArray()
        aliasList.forEach { a ->
            aliasArr.put(
                JSONObject()
                    .put("alias", a.alias)
                    .put("contactName", a.contactName)
                    .put("phoneNumber", a.phoneNumber)
            )
        }
        root.put("contactAliases", aliasArr)

        val cmdArr = JSONArray()
        cmdList.forEach { c ->
            cmdArr.put(
                JSONObject()
                    .put("triggerPhrase", c.triggerPhrase)
                    .put("actionType", c.actionType)
                    .put("targetValue", c.targetValue)
            )
        }
        root.put("customCommands", cmdArr)
        return root.toString(2)
    }

    suspend fun wipePersonalData() {
        clearChatHistory()
        withRoom(
            fallbackBlock = {
                _memories.value = emptyList()
                saveFallbackMemories()
            },
            roomBlock = { it.clearMemories() }
        )
        clearLogs()
    }

    private fun loadFallbackState() {
        val p = fallbackPrefs ?: return
        runCatching {
            val arr = JSONArray(p.getString("messages", "[]"))
            _messages.value = List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                ChatMessageEntity(
                    id = o.optLong("id", i.toLong()),
                    role = o.optString("role", "model"),
                    text = o.optString("text", ""),
                    language = o.optString("language", "en"),
                    intentTag = o.optString("intentTag", "CHAT"),
                    modelUsed = o.optString("modelUsed", ""),
                    timestamp = o.optLong("timestamp", 0L)
                )
            }
        }
        runCatching {
            val arr = JSONArray(p.getString("memories", "[]"))
            _memories.value = List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                MemoryEntity(
                    id = o.optLong("id", i.toLong()),
                    category = o.optString("category", "Preference"),
                    key = o.optString("key", ""),
                    value = o.optString("value", ""),
                    language = o.optString("language", "en"),
                    timestamp = o.optLong("timestamp", 0L)
                )
            }
        }
        runCatching {
            val arr = JSONArray(p.getString("tasks", "[]"))
            _tasks.value = List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                TaskItemEntity(
                    id = o.optLong("id", i.toLong()),
                    title = o.optString("title", ""),
                    description = o.optString("description", ""),
                    priority = o.optString("priority", "MEDIUM"),
                    category = o.optString("category", "General"),
                    dueLabel = o.optString("dueLabel", ""),
                    isCompleted = o.optBoolean("isCompleted", false),
                    timestamp = o.optLong("timestamp", 0L)
                )
            }
        }
        runCatching {
            val arr = JSONArray(p.getString("notes", "[]"))
            _notes.value = List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                NoteEntity(
                    id = o.optLong("id", i.toLong()),
                    title = o.optString("title", ""),
                    content = o.optString("content", ""),
                    category = o.optString("category", "Personal"),
                    timestamp = o.optLong("timestamp", 0L)
                )
            }
        }
        runCatching {
            val arr = JSONArray(p.getString("aliases", "[]"))
            _aliases.value = List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                ContactAliasEntity(
                    id = o.optLong("id", i.toLong()),
                    alias = o.optString("alias", ""),
                    contactName = o.optString("contactName", ""),
                    phoneNumber = o.optString("phoneNumber", ""),
                    timestamp = o.optLong("timestamp", 0L)
                )
            }
        }
        runCatching {
            val arr = JSONArray(p.getString("logs", "[]"))
            _logs.value = List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                AutomationLogEntity(
                    id = o.optLong("id", i.toLong()),
                    command = o.optString("command", ""),
                    language = o.optString("language", "en"),
                    intent = o.optString("intent", ""),
                    status = o.optString("status", ""),
                    detail = o.optString("detail", ""),
                    timestamp = o.optLong("timestamp", 0L)
                )
            }
        }
        runCatching {
            val arr = JSONArray(p.getString("commands", "[]"))
            _customCommands.value = List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                CustomCommandEntity(
                    id = o.optLong("id", i.toLong()),
                    triggerPhrase = o.optString("triggerPhrase", ""),
                    actionType = o.optString("actionType", ""),
                    targetValue = o.optString("targetValue", ""),
                    timestamp = o.optLong("timestamp", 0L)
                )
            }
        }
    }

    private fun saveFallbackMessages() = runCatching {
        val arr = JSONArray()
        _messages.value.takeLast(300).forEach { m ->
            arr.put(JSONObject().put("id", m.id).put("role", m.role).put("text", m.text).put("language", m.language).put("intentTag", m.intentTag).put("modelUsed", m.modelUsed).put("timestamp", m.timestamp))
        }
        fallbackPrefs?.edit()?.putString("messages", arr.toString())?.apply()
    }

    private fun saveFallbackMemories() = runCatching {
        val arr = JSONArray()
        _memories.value.forEach { m ->
            arr.put(JSONObject().put("id", m.id).put("category", m.category).put("key", m.key).put("value", m.value).put("language", m.language).put("timestamp", m.timestamp))
        }
        fallbackPrefs?.edit()?.putString("memories", arr.toString())?.apply()
    }

    private fun saveFallbackTasks() = runCatching {
        val arr = JSONArray()
        _tasks.value.forEach { t ->
            arr.put(JSONObject().put("id", t.id).put("title", t.title).put("description", t.description).put("priority", t.priority).put("category", t.category).put("dueLabel", t.dueLabel).put("isCompleted", t.isCompleted).put("timestamp", t.timestamp))
        }
        fallbackPrefs?.edit()?.putString("tasks", arr.toString())?.apply()
    }

    private fun saveFallbackNotes() = runCatching {
        val arr = JSONArray()
        _notes.value.forEach { n ->
            arr.put(JSONObject().put("id", n.id).put("title", n.title).put("content", n.content).put("category", n.category).put("timestamp", n.timestamp))
        }
        fallbackPrefs?.edit()?.putString("notes", arr.toString())?.apply()
    }

    private fun saveFallbackAliases() = runCatching {
        val arr = JSONArray()
        _aliases.value.forEach { a ->
            arr.put(JSONObject().put("id", a.id).put("alias", a.alias).put("contactName", a.contactName).put("phoneNumber", a.phoneNumber).put("timestamp", a.timestamp))
        }
        fallbackPrefs?.edit()?.putString("aliases", arr.toString())?.apply()
    }

    private fun saveFallbackLogs() = runCatching {
        val arr = JSONArray()
        _logs.value.take(200).forEach { l ->
            arr.put(JSONObject().put("id", l.id).put("command", l.command).put("language", l.language).put("intent", l.intent).put("status", l.status).put("detail", l.detail).put("timestamp", l.timestamp))
        }
        fallbackPrefs?.edit()?.putString("logs", arr.toString())?.apply()
    }

    private fun saveFallbackCommands() = runCatching {
        val arr = JSONArray()
        _customCommands.value.forEach { c ->
            arr.put(JSONObject().put("id", c.id).put("triggerPhrase", c.triggerPhrase).put("actionType", c.actionType).put("targetValue", c.targetValue).put("timestamp", c.timestamp))
        }
        fallbackPrefs?.edit()?.putString("commands", arr.toString())?.apply()
    }
}
