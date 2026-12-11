package com.example.data

import com.example.model.SpeechLanguage

object LanguageCatalog {
    val languages: List<SpeechLanguage> = listOf(
        SpeechLanguage(
            id = "auto",
            label = "Auto-detect",
            nativeName = "Recommended",
            bcp47Code = null
        ),
        SpeechLanguage(
            id = "en-US",
            label = "English (US)",
            nativeName = "English",
            bcp47Code = "en-US"
        ),
        SpeechLanguage(
            id = "en-IN",
            label = "English (India)",
            nativeName = "English",
            bcp47Code = "en-IN"
        ),
        SpeechLanguage(
            id = "en-GB",
            label = "English (UK)",
            nativeName = "English",
            bcp47Code = "en-GB"
        ),
        SpeechLanguage(
            id = "hi-IN",
            label = "Hindi",
            nativeName = "हिन्दी",
            bcp47Code = "hi-IN"
        ),
        SpeechLanguage(
            id = "mr-IN",
            label = "Marathi",
            nativeName = "मराठी",
            bcp47Code = "mr-IN"
        ),
        SpeechLanguage(
            id = "bn-IN",
            label = "Bengali",
            nativeName = "বাংলা",
            bcp47Code = "bn-IN"
        ),
        SpeechLanguage(
            id = "ta-IN",
            label = "Tamil",
            nativeName = "தமிழ்",
            bcp47Code = "ta-IN"
        ),
        SpeechLanguage(
            id = "te-IN",
            label = "Telugu",
            nativeName = "తెలుగు",
            bcp47Code = "te-IN"
        ),
        SpeechLanguage(
            id = "es-ES",
            label = "Spanish",
            nativeName = "Español",
            bcp47Code = "es-ES"
        ),
        SpeechLanguage(
            id = "fr-FR",
            label = "French",
            nativeName = "Français",
            bcp47Code = "fr-FR"
        ),
        SpeechLanguage(
            id = "de-DE",
            label = "German",
            nativeName = "Deutsch",
            bcp47Code = "de-DE"
        ),
        SpeechLanguage(
            id = "pt-BR",
            label = "Portuguese (Brazil)",
            nativeName = "Português",
            bcp47Code = "pt-BR"
        ),
        SpeechLanguage(
            id = "it-IT",
            label = "Italian",
            nativeName = "Italiano",
            bcp47Code = "it-IT"
        ),
        SpeechLanguage(
            id = "ja-JP",
            label = "Japanese",
            nativeName = "日本語",
            bcp47Code = "ja-JP"
        ),
        SpeechLanguage(
            id = "ko-KR",
            label = "Korean",
            nativeName = "한국어",
            bcp47Code = "ko-KR"
        ),
        SpeechLanguage(
            id = "ar-XA",
            label = "Arabic",
            nativeName = "العربية",
            bcp47Code = "ar-XA"
        )
    )

    fun findById(id: String): SpeechLanguage {
        return languages.firstOrNull { it.id == id } ?: languages.first()
    }
}
