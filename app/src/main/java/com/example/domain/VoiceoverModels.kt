package com.example.domain

enum class VoiceGender(val label: String) {
    MALE("Male"),
    FEMALE("Female")
}

data class VoiceActor(
    val id: String,
    val displayName: String,
    val gender: VoiceGender,
    val characterNote: String
)

enum class VoiceMood(
    val label: String,
    val ttsDirection: String,
    val defaultMusic: MusicStyle
) {
    STORYTELLING(
        label = "Storytelling",
        ttsDirection = "Warm, engaging Pakistani Urdu storyteller cadence with clear pauses",
        defaultMusic = MusicStyle.CINEMATIC
    ),
    FUNNY(
        label = "Funny",
        ttsDirection = "Upbeat, playful, comedic Pakistani Urdu timing with lively emphasis",
        defaultMusic = MusicStyle.COMEDY_LIGHT
    ),
    EMOTIONAL(
        label = "Emotional",
        ttsDirection = "Heartfelt, expressive, gentle Pakistani Urdu emotional delivery",
        defaultMusic = MusicStyle.EMOTIONAL_STRINGS
    ),
    HORROR(
        label = "Horror",
        ttsDirection = "Low, suspenseful, eerie Pakistani Urdu whisper and dramatic tension",
        defaultMusic = MusicStyle.HORROR_SUSPENSE
    ),
    ISLAMIC(
        label = "Islamic",
        ttsDirection = "Respectful, serene, dignified Pakistani Urdu narration with calm reverence",
        defaultMusic = MusicStyle.ISLAMIC_AMBIENT
    )
}

enum class VideoQuality(val apiValue: String, val label: String, val badge: String) {
    HIGHEST("highest_supported", "Highest Supported", "Max Quality"),
    UHD_4K("4k", "4K Ultra HD", "2160p"),
    FHD_1080P("1080p", "Full HD", "1080p")
}

enum class MusicStyle(val label: String, val sfxTag: String) {
    CINEMATIC("Cinematic Score", "Ambient cinematic orchestra + subtle whoosh SFX"),
    EMOTIONAL_STRINGS("Emotional Strings", "Soft piano & strings + gentle room ambience"),
    HORROR_SUSPENSE("Horror & Suspense", "Deep drone, heartbeat pulse & eerie creak SFX"),
    ISLAMIC_AMBIENT("Islamic Ambient", "Warm vocal-free spiritual pad & desert wind"),
    COMEDY_LIGHT("Light Comedy", "Playful plucked acoustic & crisp cartoon pop SFX"),
    NONE("No Music", "Voiceover only")
}

data class DirectorScene(
    val sceneNumber: Int,
    val startSecond: Int,
    val endSecond: Int,
    val narrationRomanUrdu: String,
    val dialogueRomanUrdu: String,
    val subtitleRomanUrdu: String,
    val visualDirection: String,
    val sfxCue: String,
    val localAudioPath: String? = null,
    val isSynthesizingAudio: Boolean = false,
    val audioError: String? = null
)

object VoiceoverCatalog {
    const val DEFAULT_VOICE_LANGUAGE = "Roman Urdu"
    const val DEFAULT_ACCENT = "Pakistani Urdu"
    const val SAMPLE_ROMAN_URDU_VOICE =
        "Assalam o Alaikum dosto! Aaj hum aik bohat hi mazedar kahani dekhnay ja rahay hain. Video ko end tak zaroor dekhna!"

    val actors = listOf(
        VoiceActor(
            id = "Charon",
            displayName = "Bilal (Deep)",
            gender = VoiceGender.MALE,
            characterNote = "Rich Pakistani male narrator"
        ),
        VoiceActor(
            id = "Fenrir",
            displayName = "Hamza (Energetic)",
            gender = VoiceGender.MALE,
            characterNote = "Dynamic drama & comedy voice"
        ),
        VoiceActor(
            id = "Orus",
            displayName = "Tariq (Calm)",
            gender = VoiceGender.MALE,
            characterNote = "Dignified Islamic & documentary tone"
        ),
        VoiceActor(
            id = "Kore",
            displayName = "Ayesha (Clear)",
            gender = VoiceGender.FEMALE,
            characterNote = "Crisp studio female narrator"
        ),
        VoiceActor(
            id = "Aoede",
            displayName = "Zara (Expressive)",
            gender = VoiceGender.FEMALE,
            characterNote = "Warm emotional & storytelling voice"
        ),
        VoiceActor(
            id = "Zephyr",
            displayName = "Sana (Gentle)",
            gender = VoiceGender.FEMALE,
            characterNote = "Soft soothing narrative voice"
        )
    )

    fun actorsForGender(gender: VoiceGender): List<VoiceActor> =
        actors.filter { it.gender == gender }

    fun findActor(id: String): VoiceActor =
        actors.firstOrNull { it.id == id } ?: actors.first()

    fun buildSrt(scenes: List<DirectorScene>): String {
        if (scenes.isEmpty()) return ""
        return buildString {
            scenes.forEachIndexed { idx, scene ->
                appendLine(idx + 1)
                appendLine("${formatSrtTime(scene.startSecond)} --> ${formatSrtTime(scene.endSecond)}")
                val sub = scene.subtitleRomanUrdu.ifBlank { scene.narrationRomanUrdu }.trim()
                appendLine(sub)
                appendLine()
            }
        }.trim()
    }

    private fun formatSrtTime(totalSeconds: Int): String {
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return String.format(java.util.Locale.US, "%02d:%02d:%02d,000", hours, minutes, seconds)
    }
}
