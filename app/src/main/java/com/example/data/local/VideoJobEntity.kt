package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "video_jobs")
data class VideoJobEntity(
    @PrimaryKey val id: String,
    val story: String,
    val minutes: Int,
    val category: String,
    val ratio: String,
    val status: String,
    val progress: Int,
    val currentClip: Int,
    val totalClips: Int,
    val videoUrl: String?,
    val serverUrl: String,
    val createdAt: Long,
    val updatedAt: Long,
    val voiceLanguage: String = "Roman Urdu",
    val voiceAccent: String = "Pakistani Urdu",
    val voiceGender: String = "Male",
    val voiceActorName: String = "Bilal (Deep)",
    val voiceActorId: String = "Charon",
    val voiceMood: String = "Storytelling",
    val videoQuality: String = "Highest Supported",
    val musicStyle: String = "Cinematic Score",
    val autoSubtitles: Boolean = true,
    val characterConsistency: Boolean = true,
    val subtitlesSrt: String = "",
    val scenesJson: String = ""
) {
    val isCompleted: Boolean
        get() = status.equals("Completed", ignoreCase = true)

    val isFailed: Boolean
        get() = status.startsWith("Failed", ignoreCase = true)

    val isTerminal: Boolean
        get() = isCompleted || isFailed
}
