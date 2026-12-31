package com.example.nexora.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // "user" or "model" or "system"
    val text: String,
    val language: String = "en",
    val intentTag: String = "CHAT",
    val modelUsed: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "memories")
data class MemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String, // Preference, Alias, Rule, Fact, Browser
    val key: String,
    val value: String,
    val language: String = "en",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "tasks")
data class TaskItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val priority: String = "MEDIUM", // HIGH, MEDIUM, LOW
    val category: String = "General",
    val dueLabel: String = "",
    val isCompleted: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val category: String = "Personal",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "contact_aliases")
data class ContactAliasEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val alias: String,
    val contactName: String,
    val phoneNumber: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "automation_logs")
data class AutomationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val command: String,
    val language: String,
    val intent: String,
    val status: String, // SUCCESS, FAILED, CANCELLED, CONFIRM_REQUIRED
    val detail: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_commands")
data class CustomCommandEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val triggerPhrase: String,
    val actionType: String, // LAUNCH_APP, OPEN_URL, OPEN_SETTINGS, AI_PROMPT
    val targetValue: String,
    val timestamp: Long = System.currentTimeMillis()
)
