package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AudioFileManager
import com.example.audio.AudioPayload
import com.example.audio.TextChunker
import com.example.audio.WavCodec
import com.example.data.LanguageCatalog
import com.example.data.StyleCatalog
import com.example.data.VoiceCatalog
import com.example.data.local.HistoryRepository
import com.example.data.local.VoxDatabase
import com.example.model.GeneratedSpeechAudio
import com.example.model.SaveFilenameMode
import com.example.tts.ConnectivityChecker
import com.example.tts.SpeechSynthesizer
import com.example.tts.TtsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context matches VOX`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("VOX", appName)
    }

    @Test
    fun `wav codec combines raw pcm chunks into valid riff wav`() {
        val pcm1 = ByteArray(4800) { 1 } // 100ms at 24kHz 16-bit mono
        val pcm2 = ByteArray(4800) { 2 }
        val payload1 = WavCodec.parseModelAudio(pcm1, "audio/L16;codec=pcm;rate=24000")
        val payload2 = WavCodec.parseModelAudio(pcm2, "audio/L16;codec=pcm;rate=24000")

        val combinedWav = WavCodec.combineToWavBytes(listOf(payload1, payload2))
        assertEquals(44 + 9600, combinedWav.size)
        assertEquals("RIFF", String(combinedWav, 0, 4, Charsets.US_ASCII))
        assertEquals("WAVE", String(combinedWav, 8, 4, Charsets.US_ASCII))

        val reparsed = WavCodec.parseModelAudio(combinedWav, "audio/wav")
        assertEquals(9600, reparsed.pcmBytes.size)
        assertEquals(24000, reparsed.sampleRate)
        assertEquals(200L, WavCodec.estimateDurationMs(reparsed))
    }

    @Test
    fun `text chunker splits long text without losing content`() {
        val sentence = "This is a sample sentence for testing multi-part speech synthesis. "
        val longText = sentence.repeat(35)
        val chunks = TextChunker.chunk(longText, maxChunkChars = 1000)

        assertTrue(chunks.size >= 3)
        assertTrue(chunks.all { it.length <= 1000 })
        val rejoinedWords = chunks.joinToString(" ").split(Regex("\\s+")).filter { it.isNotEmpty() }
        val originalWords = longText.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        assertEquals(originalWords, rejoinedWords)
    }

    @Test
    fun `text chunker handles Hindi and Marathi Devanagari sentence delimiters`() {
        val hindiParagraph = "नमस्ते, आप कैसे हैं। आज मौसम बहुत सुहावना है। ".repeat(30)
        val chunks = TextChunker.chunk(hindiParagraph, maxChunkChars = 500)
        assertTrue(chunks.size >= 2)
        assertTrue(chunks.all { it.length <= 500 })
    }

    @Test
    fun `voice catalog contains all 30 unique prebuilt gemini voices`() {
        assertEquals(30, VoiceCatalog.allVoices.size)
        assertEquals(30, VoiceCatalog.allVoices.map { it.id }.toSet().size)
        assertEquals(7, StyleCatalog.presets.size)
        assertTrue(LanguageCatalog.languages.any { it.bcp47Code == "hi-IN" })
        assertTrue(LanguageCatalog.languages.any { it.bcp47Code == "mr-IN" })
    }

    @Test
    fun `tts repository handles empty, oversized, offline, and multi-chunk synthesis`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val fileManager = AudioFileManager(context)
        var synthCalls = 0
        val fakeSynthesizer = object : SpeechSynthesizer {
            override suspend fun synthesizeChunk(
                prompt: String,
                voiceId: String,
                languageCode: String?
            ): AudioPayload {
                synthCalls++
                return AudioPayload(ByteArray(4800), 24000, 1, 16)
            }
        }
        var online = false
        val connectivity = object : ConnectivityChecker {
            override fun isOnline(): Boolean = online
        }

        val repo = TtsRepository(fakeSynthesizer, fileManager, connectivity)
        val voice = VoiceCatalog.findById("Kore")
        val style = StyleCatalog.findById("storytelling")
        val lang = LanguageCatalog.findById("auto")

        // Empty input
        val emptyResult = repo.generateSpeech("   ", voice, style, "", lang)
        assertTrue(emptyResult is TtsRepository.GenerationResult.Failure)

        // Excessively long input
        val oversized = "a".repeat(TextChunker.MAX_INPUT_CHARACTERS + 1)
        val oversizedResult = repo.generateSpeech(oversized, voice, style, "", lang)
        assertTrue(oversizedResult is TtsRepository.GenerationResult.Failure)

        // Offline state
        val offlineResult = repo.generateSpeech("Hello world", voice, style, "", lang)
        assertTrue(offlineResult is TtsRepository.GenerationResult.Failure)
        assertTrue((offlineResult as TtsRepository.GenerationResult.Failure).message.contains("internet", ignoreCase = true))

        // Online multi-chunk synthesis producing valid combined WAV file
        online = true
        val longTranscript = "Sentence one for testing multi-chunk WAV audio synthesis. ".repeat(30)
        val successResult = repo.generateSpeech(longTranscript, voice, style, "warm", lang)
        assertTrue(successResult is TtsRepository.GenerationResult.Success)
        val audio = (successResult as TtsRepository.GenerationResult.Success).audio
        assertTrue(synthCalls >= 2)
        assertEquals(synthCalls, audio.chunkCount)
        assertTrue(File(audio.filePath).exists())
        assertEquals(44L + (synthCalls * 4800L), audio.byteSize)

        val filename = fileManager.buildDefaultFilename(SaveFilenameMode.DATE_ONLY)
        assertTrue(filename.startsWith("VOX_Audio_") && filename.endsWith(".wav"))
    }

    @Test
    fun `room history repository persists searches and cleans up local wav files`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, VoxDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val fileManager = AudioFileManager(context)
            val historyRepo = HistoryRepository(db.speechHistoryDao(), fileManager)

            val wavBytes1 = WavCodec.combineToWavBytes(listOf(AudioPayload(ByteArray(2400), 24000, 1, 16)))
            val file1 = fileManager.writePersistentHistoryWav(wavBytes1)
            val entry1 = historyRepo.recordGeneratedSpeech(
                rawText = "Good morning, welcome to VOX studio.",
                voice = VoiceCatalog.findById("Kore"),
                stylePreset = StyleCatalog.findById("natural"),
                customStyle = "",
                language = LanguageCatalog.findById("en-US"),
                audio = GeneratedSpeechAudio(
                    filePath = file1.absolutePath,
                    durationMs = 50L,
                    voiceName = "Kore",
                    styleSummary = "Natural and conversational",
                    languageLabel = "English (US)",
                    chunkCount = 1,
                    byteSize = file1.length()
                )
            )

            val wavBytes2 = WavCodec.combineToWavBytes(listOf(AudioPayload(ByteArray(4800), 24000, 1, 16)))
            val file2 = fileManager.writePersistentHistoryWav(wavBytes2)
            val entry2 = historyRepo.recordGeneratedSpeech(
                rawText = "नमस्ते भारत, यह एक परीक्षण है।",
                voice = VoiceCatalog.findById("Charon"),
                stylePreset = StyleCatalog.findById("news"),
                customStyle = "",
                language = LanguageCatalog.findById("hi-IN"),
                audio = GeneratedSpeechAudio(
                    filePath = file2.absolutePath,
                    durationMs = 100L,
                    voiceName = "Charon",
                    styleSummary = "News presenter",
                    languageLabel = "Hindi",
                    chunkCount = 1,
                    byteSize = file2.length()
                )
            )

            val all = historyRepo.allHistory.first()
            assertEquals(2, all.size)
            assertTrue(File(entry1.audioFilePath).exists())
            assertTrue(File(entry2.audioFilePath).exists())

            val searchCharon = historyRepo.searchHistory("Charon").first()
            assertEquals(1, searchCharon.size)
            assertEquals(entry2.id, searchCharon.first().id)

            historyRepo.deleteEntry(entry1)
            assertFalse(File(entry1.audioFilePath).exists())
            assertEquals(1, historyRepo.allHistory.first().size)

            historyRepo.clearAll()
            assertFalse(File(entry2.audioFilePath).exists())
            assertTrue(historyRepo.allHistory.first().isEmpty())
        } finally {
            db.close()
        }
    }
}
