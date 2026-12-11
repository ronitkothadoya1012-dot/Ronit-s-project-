package com.example.model

enum class VoiceCategory(val label: String) {
    FEMININE("Feminine"),
    MASCULINE("Masculine"),
    DISTINCTIVE("Neutral & Distinctive")
}

data class VoiceProfile(
    val id: String,
    val displayName: String,
    val characteristics: String,
    val category: VoiceCategory,
    val sampleLine: String
)

data class SpeakingStylePreset(
    val id: String,
    val label: String,
    val instruction: String
)

data class SpeechLanguage(
    val id: String,
    val label: String,
    val nativeName: String?,
    val bcp47Code: String?
)

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class SaveFilenameMode(val label: String, val example: String) {
    DATE_ONLY("Date only", "VOX_Audio_2026-12-11.wav"),
    DATE_AND_TIME("Date & time", "VOX_Audio_2026-12-11_1430.wav")
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val defaultVoiceId: String = "Kore",
    val defaultStylePresetId: String = "natural",
    val defaultPlaybackSpeed: Float = 1.0f,
    val saveFilenameMode: SaveFilenameMode = SaveFilenameMode.DATE_ONLY
)

object GeminiTtsModels {
    const val FLASH_TTS = "gemini-3.8-flash-tts"
    const val FLASH_LITE_TTS = "gemini-3.8-flash-lite-tts"
    const val DEFAULT_MODEL = FLASH_TTS
}

data class GeneratedSpeechAudio(
    val filePath: String,
    val durationMs: Long,
    val voiceName: String,
    val styleSummary: String,
    val languageLabel: String,
    val chunkCount: Int,
    val byteSize: Long
)
