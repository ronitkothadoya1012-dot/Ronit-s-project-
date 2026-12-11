package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "speech_history")
data class SpeechHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val text: String,
    val voiceId: String,
    val voiceName: String,
    val stylePresetId: String,
    val styleSummary: String,
    val customStyle: String,
    val languageId: String,
    val languageLabel: String,
    val audioFilePath: String,
    val durationMs: Long,
    val byteSize: Long,
    val chunkCount: Int,
    val createdAt: Long = System.currentTimeMillis()
)
