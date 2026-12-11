package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [SpeechHistoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class VoxDatabase : RoomDatabase() {
    abstract fun speechHistoryDao(): SpeechHistoryDao

    companion object {
        @Volatile
        private var instance: VoxDatabase? = null

        fun getInstance(context: Context): VoxDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    VoxDatabase::class.java,
                    "vox_database.db"
                ).build().also { instance = it }
            }
        }
    }
}
