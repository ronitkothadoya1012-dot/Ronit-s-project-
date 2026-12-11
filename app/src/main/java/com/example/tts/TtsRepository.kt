package com.example.tts

import com.example.audio.AudioFileManager
import com.example.audio.AudioPayload
import com.example.audio.TextChunker
import com.example.audio.WavCodec
import com.example.data.LanguageCatalog
import com.example.data.StyleCatalog
import com.example.data.VoiceCatalog
import com.example.model.GeneratedSpeechAudio
import com.example.model.SpeechLanguage
import com.example.model.SpeakingStylePreset
import com.example.model.VoiceProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class TtsRepository(
    private val synthesizer: SpeechSynthesizer,
    private val audioFileManager: AudioFileManager,
    private val networkMonitor: ConnectivityChecker
) {
    sealed interface GenerationResult {
        data class Success(val audio: GeneratedSpeechAudio) : GenerationResult
        data class Failure(val message: String) : GenerationResult
    }

    suspend fun generateSpeech(
        rawText: String,
        voice: VoiceProfile,
        stylePreset: SpeakingStylePreset,
        customStyle: String,
        language: SpeechLanguage,
        persistForHistory: Boolean = true,
        onChunkProgress: (current: Int, total: Int) -> Unit = { _, _ -> }
    ): GenerationResult {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) {
            return GenerationResult.Failure("Please enter or paste some text before generating speech.")
        }
        if (rawText.length > TextChunker.MAX_INPUT_CHARACTERS) {
            return GenerationResult.Failure(
                "Text exceeds the ${TextChunker.MAX_INPUT_CHARACTERS}-character limit. Please shorten it slightly and try again."
            )
        }
        if (!networkMonitor.isOnline()) {
            return GenerationResult.Failure(
                "No internet connection detected. Connect to Wi-Fi or mobile data and try again."
            )
        }

        val chunks = TextChunker.chunk(rawText)
        if (chunks.isEmpty()) {
            return GenerationResult.Failure("Please enter readable text to synthesize.")
        }

        return try {
            val audioPayloads = mutableListOf<AudioPayload>()
            for ((index, chunkText) in chunks.withIndex()) {
                onChunkProgress(index + 1, chunks.size)
                val prompt = StyleCatalog.buildPromptForTranscript(
                    transcript = chunkText,
                    preset = stylePreset,
                    customStyle = customStyle
                )
                val payload = synthesizer.synthesizeChunk(
                    prompt = prompt,
                    voiceId = voice.id,
                    languageCode = language.bcp47Code
                )
                audioPayloads.add(payload)
            }

            val combinedWav = withContext(Dispatchers.Default) {
                WavCodec.combineToWavBytes(audioPayloads)
            }
            val totalDurationMs = audioPayloads.sumOf { WavCodec.estimateDurationMs(it) }
            val wavFile = if (persistForHistory) {
                audioFileManager.writePersistentHistoryWav(combinedWav)
            } else {
                audioFileManager.writeTempSpeechWav(combinedWav)
            }

            val styleSummary = customStyle.trim().takeIf { it.isNotEmpty() } ?: stylePreset.label

            GenerationResult.Success(
                GeneratedSpeechAudio(
                    filePath = wavFile.absolutePath,
                    durationMs = totalDurationMs,
                    voiceName = voice.displayName,
                    styleSummary = styleSummary,
                    languageLabel = language.label,
                    chunkCount = chunks.size,
                    byteSize = wavFile.length()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: TtsSynthesisException) {
            GenerationResult.Failure(e.message ?: "Unable to generate speech. Please try again.")
        } catch (e: Exception) {
            GenerationResult.Failure("Audio generation failed unexpectedly. Please try again.")
        }
    }

    suspend fun getOrGeneratePreview(voice: VoiceProfile): Result<String> {
        audioFileManager.getCachedPreviewFile(voice.id)?.let { cached ->
            return Result.success(cached.absolutePath)
        }

        if (!networkMonitor.isOnline()) {
            return Result.failure(
                TtsSynthesisException("No internet connection. Connect to preview voices.")
            )
        }

        return try {
            val payload = synthesizer.synthesizeChunk(
                prompt = voice.sampleLine,
                voiceId = voice.id,
                languageCode = "en-US"
            )
            val wavBytes = withContext(Dispatchers.Default) {
                WavCodec.combineToWavBytes(listOf(payload))
            }
            val file = audioFileManager.writePreviewWav(voice.id, wavBytes)
            Result.success(file.absolutePath)
        } catch (e: CancellationException) {
            throw e
        } catch (e: TtsSynthesisException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(TtsSynthesisException("Could not preview ${voice.displayName}. Please try again.", e))
        }
    }
}
