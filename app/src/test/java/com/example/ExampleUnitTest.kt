package com.example

import com.example.audio.AudioPayload
import com.example.audio.TextChunker
import com.example.audio.WavCodec
import com.example.data.LanguageCatalog
import com.example.data.StyleCatalog
import com.example.data.VoiceCatalog
import com.example.tts.GeminiTtsClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.UnknownHostException
import java.nio.ByteBuffer
import java.nio.ByteOrder

class ExampleUnitTest {

    @Test
    fun `wav codec combines raw pcm chunks into valid riff wav`() {
        val pcm1 = ByteArray(4800) { 1 }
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
    fun `wav codec handles streaming wav header with unknown data chunk size`() {
        val pcm = ByteArray(1600) { 7 }
        val wav = WavCodec.combineToWavBytes(listOf(AudioPayload(pcm, 24000, 1, 16)))
        // Overwrite data chunk size at offset 40 with -1 (0xFFFFFFFF streaming placeholder)
        ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN).putInt(40, -1)

        val reparsed = WavCodec.parseModelAudio(wav, "audio/wav")
        assertEquals(1600, reparsed.pcmBytes.size)
        assertEquals(24000, reparsed.sampleRate)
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
    fun `voice style and language catalogs match requirements`() {
        assertEquals(30, VoiceCatalog.allVoices.size)
        assertEquals(30, VoiceCatalog.allVoices.map { it.id }.toSet().size)
        assertEquals(7, StyleCatalog.presets.size)
        assertTrue(LanguageCatalog.languages.any { it.bcp47Code == "hi-IN" })
        assertTrue(LanguageCatalog.languages.any { it.bcp47Code == "mr-IN" })
    }

    @Test
    fun `style catalog keeps original transcript intact`() {
        val transcript = "Hello world, this exact transcript must stay intact."
        val naturalPrompt = StyleCatalog.buildPromptForTranscript(
            transcript = transcript,
            preset = StyleCatalog.findById("natural"),
            customStyle = ""
        )
        assertEquals(transcript, naturalPrompt)

        val styledPrompt = StyleCatalog.buildPromptForTranscript(
            transcript = transcript,
            preset = StyleCatalog.findById("energetic"),
            customStyle = "bright morning radio"
        )
        assertTrue(styledPrompt.endsWith(transcript))
    }

    @Test
    fun `gemini error mapper distinguishes network errors from app check and unexpected errors`() {
        val client = GeminiTtsClient()

        val dnsError = client.mapReadableError(RuntimeException("Something unexpected happened.", UnknownHostException("firebase.googleapis.com")))
        assertTrue(dnsError.contains("network", ignoreCase = true))

        val appCheckCause = client.mapReadableError(RuntimeException("Something unexpected happened.", RuntimeException("App attestation failed 403")))
        assertTrue(appCheckCause.contains("App Check", ignoreCase = true))
        assertFalse(appCheckCause.contains("check your connection", ignoreCase = true))

        val nonNetworkError = client.mapReadableError(IllegalStateException("Model gemini-3.8-flash-tts rejected request"))
        assertTrue(nonNetworkError.contains("Model gemini-3.8-flash-tts rejected request"))
        assertFalse(nonNetworkError.contains("check your connection", ignoreCase = true))
    }
}
