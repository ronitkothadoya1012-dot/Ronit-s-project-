package com.example.audio

import android.content.Context
import android.net.Uri
import com.example.model.SaveFilenameMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AudioFileManager(context: Context) {
    private val appContext = context.applicationContext
    private val generatedDir = File(appContext.cacheDir, "vox_generated").apply { mkdirs() }
    private val previewDir = File(appContext.cacheDir, "vox_previews").apply { mkdirs() }
    private val historyDir = File(appContext.filesDir, "vox_history").apply { mkdirs() }

    suspend fun writeTempSpeechWav(wavBytes: ByteArray): File = withContext(Dispatchers.IO) {
        generatedDir.mkdirs()
        // Keep cache tidy by replacing previous generated speech files
        generatedDir.listFiles()?.forEach { existing ->
            if (existing.isFile && existing.name.startsWith("vox_speech_")) {
                existing.delete()
            }
        }
        val file = File(generatedDir, "vox_speech_${System.currentTimeMillis()}.wav")
        file.outputStream().use { stream ->
            stream.write(wavBytes)
            stream.flush()
        }
        file
    }

    suspend fun writePersistentHistoryWav(wavBytes: ByteArray): File = withContext(Dispatchers.IO) {
        historyDir.mkdirs()
        val uniqueSuffix = java.util.UUID.randomUUID().toString().take(8)
        val file = File(historyDir, "vox_speech_${System.currentTimeMillis()}_${uniqueSuffix}.wav")
        file.outputStream().use { stream ->
            stream.write(wavBytes)
            stream.flush()
        }
        file
    }

    fun getCachedPreviewFile(voiceId: String): File? {
        val file = File(previewDir, "preview_${voiceId.lowercase(Locale.ROOT)}.wav")
        return if (file.exists() && file.length() > 44L) file else null
    }

    suspend fun writePreviewWav(voiceId: String, wavBytes: ByteArray): File = withContext(Dispatchers.IO) {
        previewDir.mkdirs()
        val file = File(previewDir, "preview_${voiceId.lowercase(Locale.ROOT)}.wav")
        file.outputStream().use { stream ->
            stream.write(wavBytes)
            stream.flush()
        }
        file
    }

    suspend fun saveWavToUri(sourceFilePath: String, destinationUri: Uri): Result<Long> =
        withContext(Dispatchers.IO) {
            runCatching {
                val sourceFile = File(sourceFilePath)
                if (!sourceFile.exists() || sourceFile.length() == 0L) {
                    throw IOException("Generated audio file is no longer available. Please generate speech again.")
                }
                val outputStream = appContext.contentResolver.openOutputStream(destinationUri)
                    ?: throw IOException("Unable to open the selected destination for writing.")

                outputStream.use { out ->
                    sourceFile.inputStream().use { input ->
                        input.copyTo(out)
                    }
                    out.flush()
                }
                sourceFile.length()
            }
        }

    fun buildDefaultFilename(mode: SaveFilenameMode, now: Date = Date()): String {
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now)
        return when (mode) {
            SaveFilenameMode.DATE_ONLY -> "VOX_Audio_${dateStr}.wav"
            SaveFilenameMode.DATE_AND_TIME -> {
                val timeStr = SimpleDateFormat("HHmm", Locale.US).format(now)
                "VOX_Audio_${dateStr}_${timeStr}.wav"
            }
        }
    }

    fun clearTempAudio() {
        generatedDir.listFiles()?.forEach { it.delete() }
    }

    suspend fun deleteAudioFile(filePath: String): Boolean = withContext(Dispatchers.IO) {
        val file = File(filePath)
        if (file.exists()) file.delete() else false
    }

    suspend fun clearPersistentHistoryAudio() = withContext(Dispatchers.IO) {
        historyDir.listFiles()?.forEach { it.delete() }
    }
}
