package com.example.data

import com.example.model.VoiceCategory
import com.example.model.VoiceProfile

object VoiceCatalog {
    val allVoices: List<VoiceProfile> = listOf(
        // Feminine-sounding voices
        VoiceProfile(
            id = "Kore",
            displayName = "Kore",
            characteristics = "Firm, balanced, studio-clear",
            category = VoiceCategory.FEMININE,
            sampleLine = "Hello! I'm Kore. My voice is steady, clear, and well suited for narration."
        ),
        VoiceProfile(
            id = "Aoede",
            displayName = "Aoede",
            characteristics = "Breezy, warm, effortless",
            category = VoiceCategory.FEMININE,
            sampleLine = "Hi there, I'm Aoede. Let's bring your words to life with a breezy, natural cadence."
        ),
        VoiceProfile(
            id = "Leda",
            displayName = "Leda",
            characteristics = "Youthful, crisp, articulate",
            category = VoiceCategory.FEMININE,
            sampleLine = "Hey, I'm Leda! I sound bright, crisp, and energetic for everyday reading."
        ),
        VoiceProfile(
            id = "Callirrhoe",
            displayName = "Callirrhoe",
            characteristics = "Easy-going, relaxed, approachable",
            category = VoiceCategory.FEMININE,
            sampleLine = "Hi, I'm Callirrhoe. I keep things relaxed, easy-going, and comfortable to listen to."
        ),
        VoiceProfile(
            id = "Autonoe",
            displayName = "Autonoe",
            characteristics = "Bright, polished, confident",
            category = VoiceCategory.FEMININE,
            sampleLine = "Hello, I'm Autonoe. Expect a bright, polished delivery for announcements and guides."
        ),
        VoiceProfile(
            id = "Despina",
            displayName = "Despina",
            characteristics = "Smooth, melodic, composed",
            category = VoiceCategory.FEMININE,
            sampleLine = "Welcome. I'm Despina, offering a smooth and melodic tone for long-form listening."
        ),
        VoiceProfile(
            id = "Erinome",
            displayName = "Erinome",
            characteristics = "Clear, precise, poised",
            category = VoiceCategory.FEMININE,
            sampleLine = "Hello, I'm Erinome. Clarity and precision make every sentence easy to follow."
        ),
        VoiceProfile(
            id = "Laomedeia",
            displayName = "Laomedeia",
            characteristics = "Upbeat, lively, engaging",
            category = VoiceCategory.FEMININE,
            sampleLine = "Hi! I'm Laomedeia, bringing an upbeat and engaging energy to your script."
        ),
        VoiceProfile(
            id = "Achernar",
            displayName = "Achernar",
            characteristics = "Soft, soothing, delicate",
            category = VoiceCategory.FEMININE,
            sampleLine = "Hello, I'm Achernar. My soft and gentle tone works wonderfully for calm reading."
        ),
        VoiceProfile(
            id = "Gacrux",
            displayName = "Gacrux",
            characteristics = "Mature, grounded, authoritative",
            category = VoiceCategory.FEMININE,
            sampleLine = "Greetings. I'm Gacrux, delivering a mature, grounded voice with quiet confidence."
        ),
        VoiceProfile(
            id = "Pulcherrima",
            displayName = "Pulcherrima",
            characteristics = "Forward, vibrant, expressive",
            category = VoiceCategory.FEMININE,
            sampleLine = "Hello there! I'm Pulcherrima, with a forward and expressive presence."
        ),
        VoiceProfile(
            id = "Vindemiatrix",
            displayName = "Vindemiatrix",
            characteristics = "Gentle, unhurried, comforting",
            category = VoiceCategory.FEMININE,
            sampleLine = "Hi, I'm Vindemiatrix. Take a breath and enjoy a gentle, unhurried reading."
        ),
        VoiceProfile(
            id = "Sulafat",
            displayName = "Sulafat",
            characteristics = "Warm, welcoming, empathetic",
            category = VoiceCategory.FEMININE,
            sampleLine = "Hello! I'm Sulafat, and I bring a warm, welcoming touch to every line."
        ),

        // Masculine-sounding voices
        VoiceProfile(
            id = "Puck",
            displayName = "Puck",
            characteristics = "Upbeat, spirited, conversational",
            category = VoiceCategory.MASCULINE,
            sampleLine = "Hey there! I'm Puck, ready to read your text with an upbeat, lively spark."
        ),
        VoiceProfile(
            id = "Charon",
            displayName = "Charon",
            characteristics = "Informative, resonant, composed",
            category = VoiceCategory.MASCULINE,
            sampleLine = "Hello, I'm Charon. My deep, informative delivery fits documentaries and briefs."
        ),
        VoiceProfile(
            id = "Fenrir",
            displayName = "Fenrir",
            characteristics = "Excitable, bold, dynamic",
            category = VoiceCategory.MASCULINE,
            sampleLine = "Hey! I'm Fenrir. Let's give your words a bold, dynamic, and energetic punch."
        ),
        VoiceProfile(
            id = "Orus",
            displayName = "Orus",
            characteristics = "Firm, direct, commanding",
            category = VoiceCategory.MASCULINE,
            sampleLine = "Hello, I'm Orus. I deliver statements clearly with a firm, decisive tone."
        ),
        VoiceProfile(
            id = "Iapetus",
            displayName = "Iapetus",
            characteristics = "Clear, crisp, articulate",
            category = VoiceCategory.MASCULINE,
            sampleLine = "Hi, I'm Iapetus. Clear articulation ensures every detail comes through cleanly."
        ),
        VoiceProfile(
            id = "Algieba",
            displayName = "Algieba",
            characteristics = "Smooth, rich, velvety",
            category = VoiceCategory.MASCULINE,
            sampleLine = "Good day, I'm Algieba. Smooth pacing and rich tone make stories effortless to hear."
        ),
        VoiceProfile(
            id = "Rasalgethi",
            displayName = "Rasalgethi",
            characteristics = "Informative, measured, thoughtful",
            category = VoiceCategory.MASCULINE,
            sampleLine = "Hello, I'm Rasalgethi. I bring a measured, thoughtful cadence to complex topics."
        ),
        VoiceProfile(
            id = "Alnilam",
            displayName = "Alnilam",
            characteristics = "Firm, confident, broadcast-ready",
            category = VoiceCategory.MASCULINE,
            sampleLine = "Hello, I'm Alnilam. Steady projection and crisp focus keep listeners engaged."
        ),
        VoiceProfile(
            id = "Achird",
            displayName = "Achird",
            characteristics = "Friendly, approachable, sincere",
            category = VoiceCategory.MASCULINE,
            sampleLine = "Hey, I'm Achird! Friendly and sincere, great for helpful messages and guides."
        ),
        VoiceProfile(
            id = "Sadaltager",
            displayName = "Sadaltager",
            characteristics = "Knowledgeable, calm, instructive",
            category = VoiceCategory.MASCULINE,
            sampleLine = "Hello, I'm Sadaltager. Let's walk through your text with clarity and poise."
        ),
        VoiceProfile(
            id = "Sadachbia",
            displayName = "Sadachbia",
            characteristics = "Lively, animated, bright",
            category = VoiceCategory.MASCULINE,
            sampleLine = "Hi there! I'm Sadachbia, bringing lively pacing and bright character to your script."
        ),

        // Neutral or distinctive voices
        VoiceProfile(
            id = "Zephyr",
            displayName = "Zephyr",
            characteristics = "Bright, airy, versatile",
            category = VoiceCategory.DISTINCTIVE,
            sampleLine = "Hello! I'm Zephyr, with a bright, airy presence suited for modern interfaces."
        ),
        VoiceProfile(
            id = "Schedar",
            displayName = "Schedar",
            characteristics = "Even, neutral, documentary",
            category = VoiceCategory.DISTINCTIVE,
            sampleLine = "Hello, I'm Schedar. An even, neutral cadence keeps the focus purely on your words."
        ),
        VoiceProfile(
            id = "Umbriel",
            displayName = "Umbriel",
            characteristics = "Easy-going, mellow, understated",
            category = VoiceCategory.DISTINCTIVE,
            sampleLine = "Hey, I'm Umbriel. Mellow and understated, comfortable for extended listening."
        ),
        VoiceProfile(
            id = "Enceladus",
            displayName = "Enceladus",
            characteristics = "Breathy, intimate, atmospheric",
            category = VoiceCategory.DISTINCTIVE,
            sampleLine = "Hello, I'm Enceladus. A softer, breathy texture adds intimacy to narrative lines."
        ),
        VoiceProfile(
            id = "Algenib",
            displayName = "Algenib",
            characteristics = "Gravelly, textured, dramatic",
            category = VoiceCategory.DISTINCTIVE,
            sampleLine = "Greetings, I'm Algenib. My gravelly texture brings character and dramatic weight."
        ),
        VoiceProfile(
            id = "Zubenelgenubi",
            displayName = "Zubenelgenubi",
            characteristics = "Casual, unscripted, natural",
            category = VoiceCategory.DISTINCTIVE,
            sampleLine = "Hey, I'm Zubenelgenubi. Just a casual, natural voice for everyday conversation."
        )
    )

    val featuredVoiceIds: List<String> = listOf("Kore", "Zephyr", "Charon", "Aoede", "Puck", "Schedar")

    fun findById(id: String): VoiceProfile {
        return allVoices.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: allVoices.first()
    }
}
