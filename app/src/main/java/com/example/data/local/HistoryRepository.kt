package com.example.data.local

import com.example.audio.AudioFileManager
import com.example.model.GeneratedSpeechAudio
import com.example.model.SpeakingStylePreset
import com.example.model.SpeechLanguage
import com.example.model.VoiceProfile
import kotlinx.coroutines.flow.Flow

class HistoryRepository(
    private val historyDao: SpeechHistoryDao,
    private val audioFileManager: AudioFileManager
) {
    val allHistory: Flow<List<SpeechHistoryEntity>> = historyDao.observeAll()

    fun searchHistory(query: String): Flow<List<SpeechHistoryEntity>> {
        val trimmed = query.trim()
        return if (trimmed.isEmpty()) {
            historyDao.observeAll()
        } else {
            historyDao.search(trimmed)
        }
    }

    suspend fun recordGeneratedSpeech(
        rawText: String,
        voice: VoiceProfile,
        stylePreset: SpeakingStylePreset,
        customStyle: String,
        language: SpeechLanguage,
        audio: GeneratedSpeechAudio
    ): SpeechHistoryEntity {
        val entity = SpeechHistoryEntity(
            text = rawText.trim(),
            voiceId = voice.id,
            voiceName = voice.displayName,
            stylePresetId = stylePreset.id,
            styleSummary = audio.styleSummary,
            customStyle = customStyle.trim(),
            languageId = language.id,
            languageLabel = language.label,
            audioFilePath = audio.filePath,
            durationMs = audio.durationMs,
            byteSize = audio.byteSize,
            chunkCount = audio.chunkCount
        )
        val insertedId = historyDao.insert(entity)
        return entity.copy(id = insertedId)
    }

    suspend fun deleteEntry(entry: SpeechHistoryEntity) {
        historyDao.deleteById(entry.id)
        audioFileManager.deleteAudioFile(entry.audioFilePath)
    }

    suspend fun clearAll() {
        historyDao.deleteAll()
        audioFileManager.clearPersistentHistoryAudio()
    }
}
