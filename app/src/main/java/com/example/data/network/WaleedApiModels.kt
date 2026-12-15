package com.example.data.network

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ScenePayloadDto(
    val sceneNumber: Int,
    val narrationRomanUrdu: String,
    val dialogueRomanUrdu: String,
    val subtitleRomanUrdu: String,
    val visualDirection: String,
    val sfxCue: String
)

@JsonClass(generateAdapter = true)
data class CreateJobRequest(
    val story: String,
    val minutes: Int,
    val category: String,
    val ratio: String,
    val voiceLanguage: String = "Roman Urdu",
    val voiceAccent: String = "Pakistani Urdu",
    val voiceGender: String = "Male",
    val voiceActor: String = "Charon",
    val voiceMood: String = "Storytelling",
    val videoQuality: String = "highest_supported",
    val autoDialoguePerScene: Boolean = true,
    val separateSceneAudio: Boolean = true,
    val syncVoiceoverWithVideo: Boolean = true,
    val consistentNarratorVoice: Boolean = true,
    val enableMusicAndSfx: Boolean = true,
    val musicStyle: String = "Cinematic Score",
    val autoSubtitlesRomanUrdu: Boolean = true,
    val characterConsistency: Boolean = true,
    val exportFormat: String = "mp4",
    val scenes: List<ScenePayloadDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class CreateJobResponse(
    val id: String
)

@JsonClass(generateAdapter = true)
data class JobStatusResponse(
    val id: String,
    val status: String,
    val progress: Int = 0,
    val current: Int = 0,
    val total: Int = 0,
    val videoUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class ApiErrorResponse(
    val error: String? = null
)
