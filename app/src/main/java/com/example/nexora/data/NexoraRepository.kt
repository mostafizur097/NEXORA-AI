package com.example.nexora.data

import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

class NexoraRepository(private val dao: NexoraDao) {
    val messages: Flow<List<ChatMessageEntity>> = dao.observeMessages()
    val memories: Flow<List<MemoryEntity>> = dao.observeMemories()
    val tasks: Flow<List<TaskItemEntity>> = dao.observeTasks()
    val notes: Flow<List<NoteEntity>> = dao.observeNotes()
    val aliases: Flow<List<ContactAliasEntity>> = dao.observeAliases()
    val logs: Flow<List<AutomationLogEntity>> = dao.observeLogs()
    val customCommands: Flow<List<CustomCommandEntity>> = dao.observeCustomCommands()

    suspend fun addMessage(
        role: String,
        text: String,
        language: String = "en",
        intentTag: String = "CHAT",
        modelUsed: String = ""
    ) = dao.insertMessage(
        ChatMessageEntity(
            role = role,
            text = text,
            language = language,
            intentTag = intentTag,
            modelUsed = modelUsed
        )
    )

    suspend fun clearChatHistory() = dao.clearMessages()

    suspend fun addMemory(category: String, key: String, value: String, language: String = "en") =
        dao.insertMemory(MemoryEntity(category = category, key = key, value = value, language = language))

    suspend fun updateMemory(memory: MemoryEntity) = dao.updateMemory(memory)
    suspend fun deleteMemory(memory: MemoryEntity) = dao.deleteMemory(memory)
    suspend fun getMemoriesSnapshot(): List<MemoryEntity> = dao.getMemoriesSnapshot()

    suspend fun addTask(title: String, description: String = "", priority: String = "MEDIUM", dueLabel: String = "") =
        dao.insertTask(TaskItemEntity(title = title, description = description, priority = priority, dueLabel = dueLabel))

    suspend fun toggleTask(task: TaskItemEntity) = dao.updateTask(task.copy(isCompleted = !task.isCompleted))
    suspend fun deleteTask(task: TaskItemEntity) = dao.deleteTask(task)

    suspend fun addNote(title: String, content: String, category: String = "Personal") =
        dao.insertNote(NoteEntity(title = title, content = content, category = category))

    suspend fun deleteNote(note: NoteEntity) = dao.deleteNote(note)

    suspend fun addAlias(alias: String, contactName: String, phoneNumber: String) =
        dao.insertAlias(ContactAliasEntity(alias = alias, contactName = contactName, phoneNumber = phoneNumber))

    suspend fun deleteAlias(alias: ContactAliasEntity) = dao.deleteAlias(alias)
    suspend fun getAliasesSnapshot(): List<ContactAliasEntity> = dao.getAliasesSnapshot()

    suspend fun logAction(command: String, language: String, intent: String, status: String, detail: String) =
        dao.insertLog(
            AutomationLogEntity(
                command = command,
                language = language,
                intent = intent,
                status = status,
                detail = detail
            )
        )

    suspend fun clearLogs() = dao.clearLogs()

    suspend fun addCustomCommand(trigger: String, actionType: String, target: String) =
        dao.insertCustomCommand(
            CustomCommandEntity(triggerPhrase = trigger, actionType = actionType, targetValue = target)
        )

    suspend fun deleteCustomCommand(cmd: CustomCommandEntity) = dao.deleteCustomCommand(cmd)
    suspend fun getCustomCommandsSnapshot(): List<CustomCommandEntity> = dao.getCustomCommandsSnapshot()

    suspend fun exportMemoriesAsJson(): String {
        val memList = dao.getMemoriesSnapshot()
        val aliasList = dao.getAliasesSnapshot()
        val cmdList = dao.getCustomCommandsSnapshot()
        val root = JSONObject()
        root.put("app", "NEXORA AI")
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
        dao.clearMessages()
        dao.clearMemories()
        dao.clearLogs()
    }
}
