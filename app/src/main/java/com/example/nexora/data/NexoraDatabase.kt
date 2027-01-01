package com.example.nexora.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.RoomWarnings
import androidx.room.SkipQueryVerification

@Database(
    entities = [
        ChatMessageEntity::class,
        MemoryEntity::class,
        TaskItemEntity::class,
        NoteEntity::class,
        ContactAliasEntity::class,
        AutomationLogEntity::class,
        CustomCommandEntity::class
    ],
    version = 1,
    exportSchema = false
)
@SkipQueryVerification
@Suppress(RoomWarnings.CANNOT_CREATE_VERIFICATION_DATABASE)
abstract class NexoraDatabase : RoomDatabase() {
    abstract fun nexoraDao(): NexoraDao

    companion object {
        @Volatile
        private var INSTANCE: NexoraDatabase? = null

        fun getInstance(context: Context): NexoraDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NexoraDatabase::class.java,
                    "nexora_ai_v1.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
