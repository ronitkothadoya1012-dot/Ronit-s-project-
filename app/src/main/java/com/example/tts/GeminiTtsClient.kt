package com.example.tts

import android.util.Log
import com.example.audio.AudioPayload
import com.example.audio.WavCodec
import com.example.model.GeminiTtsModels
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.APINotConfiguredException
import com.google.firebase.ai.type.ContentBlockedException
import com.google.firebase.ai.type.FirebaseAIException
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.InvalidAPIKeyException
import com.google.firebase.ai.type.PromptBlockedException
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ServiceDisabledException
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.UnsupportedUserLocationException
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

private const val TAG = "GeminiTtsClient"
private const val PRIMARY_TIMEOUT_MS = 30_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

interface SpeechSynthesizer {
    suspend fun synthesizeChunk(
        prompt: String,
        voiceId: String,
        languageCode: String?
    ): AudioPayload
}

class TtsSynthesisException(
    message: String,
    cause: Throwable? = null
) : Exception(message, cause)

class GeminiTtsClient(
    private val primaryModelName: String = GeminiTtsModels.DEFAULT_MODEL,
    private val fallbackModelName: String = GeminiTtsModels.FLASH_LITE_TTS
) : SpeechSynthesizer {

    @OptIn(PublicPreviewAPI::class)
    private fun createModel(
        modelName: String,
        voiceId: String,
        languageCode: String?
    ): GenerativeModel {
        val speechCfg = if (!languageCode.isNullOrBlank()) {
            SpeechConfig(voice = Voice(voiceId), languageCode = languageCode)
        } else {
            SpeechConfig(voice = Voice(voiceId))
        }
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.AUDIO)
            speechConfig = speechCfg
        }
        return Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = modelName,
            generationConfig = config
        )
    }

    override suspend fun synthesizeChunk(
        prompt: String,
        voiceId: String,
        languageCode: String?
    ): AudioPayload {
        return try {
            runWithFailover(voiceId, languageCode) { model ->
                val response = model.generateContent(prompt)
                val audioParts = response.candidates
                    .flatMap { candidate -> candidate.content.parts }
                    .filterIsInstance<InlineDataPart>()
                    .filter { part -> !part.isThought && part.inlineData.isNotEmpty() }
                    .filter { part ->
                        val mime = part.mimeType.lowercase()
                        mime.isEmpty() || mime.startsWith("audio/") || mime == "application/octet-stream"
                    }

                if (audioParts.isEmpty()) {
                    throw TtsSynthesisException(
                        "Gemini did not return playable audio for this text. Try adjusting your text or speaking style."
                    )
                }

                val payloads = audioParts.map { part ->
                    WavCodec.parseModelAudio(part.inlineData, part.mimeType)
                }

                if (payloads.size == 1) {
                    payloads.first()
                } else {
                    val combinedBytes = payloads.fold(ByteArray(0)) { acc, item -> acc + item.pcmBytes }
                    payloads.first().copy(pcmBytes = combinedBytes)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: TtsSynthesisException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Speech synthesis failed", e)
            throw TtsSynthesisException(mapReadableError(e), e)
        }
    }

    private suspend fun <T> runWithFailover(
        voiceId: String,
        languageCode: String?,
        block: suspend (GenerativeModel) -> T
    ): T {
        val primary = createModel(primaryModelName, voiceId, languageCode)
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary TTS model $primaryModelName timed out; failing over to $fallbackModelName", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e) || fallbackModelName == primaryModelName) {
                throw e
            }
            Log.w(TAG, "Primary TTS model hit transient error; failing over to $fallbackModelName", e)
        }

        val fallback = createModel(fallbackModelName, voiceId, languageCode)
        return try {
            withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            throw TtsSynthesisException(
                "Speech generation timed out. Check your connection or try shorter text.",
                e
            )
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private fun mapReadableError(error: Throwable): String {
        val rawMessage = error.message.orEmpty()
        val lower = rawMessage.lowercase()

        return when {
            error is TimeoutCancellationException || error is RequestTimeoutException || error is SocketTimeoutException ->
                "The speech request timed out. Please check your internet connection and retry."

            error is UnknownHostException || error is ConnectException ||
                hasCause<UnknownHostException>(error) || hasCause<ConnectException>(error) ||
                "unable to resolve host" in lower || "failed to connect" in lower ||
                ("network" in lower && error is IOException) ->
                "No internet connection or unable to reach the speech service. Please check your network and try again."

            error is QuotaExceededException || "429" in lower || "quota" in lower || "rate limit" in lower || "resource_exhausted" in lower ->
                "Gemini TTS rate limit or quota has been reached. Please wait a moment and try again."

            "app check" in lower || "403" in lower ->
                "Firebase App Check verification failed. Ensure the app is properly provisioned with Firebase AI Logic and try again."

            error is APINotConfiguredException || error is ServiceDisabledException || error is InvalidAPIKeyException ->
                "Firebase AI Logic is not configured or enabled for this project. Verify Firebase setup and try again."

            error is PromptBlockedException || error is ContentBlockedException ->
                "This text could not be synthesized due to safety restrictions. Please adjust the wording and retry."

            error is ResponseStoppedException ->
                "Audio generation stopped early before completing. Try splitting your text into shorter sections."

            error is UnsupportedUserLocationException ->
                "Gemini text-to-speech is not currently available in your region."

            error is ServerException ->
                "The Gemini speech service encountered a temporary error. Please retry in a moment."

            error is FirebaseAIException ->
                "Could not generate speech right now. Please check your connection and try again."

            else ->
                "Unable to generate speech. Please check your connection and try again."
        }
    }

    private inline fun <reified T : Throwable> hasCause(throwable: Throwable): Boolean {
        var current: Throwable? = throwable
        while (current != null) {
            if (current is T) return true
            current = current.cause
        }
        return false
    }
}
