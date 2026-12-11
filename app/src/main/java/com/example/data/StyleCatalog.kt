package com.example.data

import com.example.model.SpeakingStylePreset

object StyleCatalog {
    val presets: List<SpeakingStylePreset> = listOf(
        SpeakingStylePreset(
            id = "natural",
            label = "Natural and conversational",
            instruction = "natural, conversational, relaxed everyday speech"
        ),
        SpeakingStylePreset(
            id = "professional",
            label = "Professional narration",
            instruction = "clear, poised, professional studio narration"
        ),
        SpeakingStylePreset(
            id = "calm",
            label = "Calm and gentle",
            instruction = "calm, gentle, soothing, unhurried pace"
        ),
        SpeakingStylePreset(
            id = "energetic",
            label = "Energetic",
            instruction = "energetic, upbeat, enthusiastic, lively delivery"
        ),
        SpeakingStylePreset(
            id = "storytelling",
            label = "Storytelling",
            instruction = "engaging, expressive storytelling with natural pauses"
        ),
        SpeakingStylePreset(
            id = "news",
            label = "News presenter",
            instruction = "crisp, authoritative broadcast news anchor delivery"
        ),
        SpeakingStylePreset(
            id = "friendly",
            label = "Friendly and expressive",
            instruction = "warm, friendly, smiling, expressive tone"
        )
    )

    fun findById(id: String): SpeakingStylePreset {
        return presets.firstOrNull { it.id == id } ?: presets.first()
    }

    fun buildPromptForTranscript(
        transcript: String,
        preset: SpeakingStylePreset,
        customStyle: String
    ): String {
        val customTrimmed = customStyle.trim()
        val combinedStyle = when {
            customTrimmed.isNotEmpty() && preset.id != "natural" ->
                "${preset.instruction}; $customTrimmed"
            customTrimmed.isNotEmpty() ->
                customTrimmed
            preset.id == "natural" ->
                return transcript
            else ->
                preset.instruction
        }
        return "[Director's note: Deliver the transcript below verbatim in this speaking style: $combinedStyle. Speak only the transcript words.]\n$transcript"
    }
}
