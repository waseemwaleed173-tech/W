package com.example.data.repository

import com.example.data.local.ServerPreferences
import com.example.data.local.StudioPreferencesSnapshot
import com.example.data.local.VideoJobDao
import com.example.data.local.VideoJobEntity
import com.example.data.network.CreateJobRequest
import com.example.data.network.ScenePayloadDto
import com.example.data.network.WaleedNetworkClient
import com.example.domain.DirectorScene
import com.example.domain.MusicStyle
import com.example.domain.StorySceneSplitter
import com.example.domain.VideoQuality
import com.example.domain.VoiceGender
import com.example.domain.VoiceMood
import com.example.domain.VoiceoverCatalog
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.io.IOException

sealed interface ConnectionCheckResult {
    data class Reachable(val normalizedUrl: String, val detail: String) : ConnectionCheckResult
    data class Unreachable(val normalizedUrl: String, val error: String) : ConnectionCheckResult
}

class VideoJobRepository(
    private val dao: VideoJobDao,
    private val preferences: ServerPreferences
) {
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val sceneListType = Types.newParameterizedType(List::class.java, ScenePayloadDto::class.java)
    private val sceneListAdapter = moshi.adapter<List<ScenePayloadDto>>(sceneListType)

    val allJobs: Flow<List<VideoJobEntity>> = dao.observeAllJobs()
    val serverUrlFlow: Flow<String> = preferences.serverUrlFlow
    val studioDefaultsFlow: Flow<StudioPreferencesSnapshot> = preferences.studioDefaultsFlow

    fun observeJob(jobId: String): Flow<VideoJobEntity?> = dao.observeJob(jobId)

    suspend fun saveServerUrl(rawUrl: String): String {
        val normalized = WaleedNetworkClient.normalizeBaseUrl(rawUrl)
        preferences.saveServerUrl(normalized)
        return normalized
    }

    suspend fun testServerConnection(rawUrl: String): ConnectionCheckResult {
        val normalized = WaleedNetworkClient.normalizeBaseUrl(rawUrl)
        return try {
            val response = WaleedNetworkClient.api.getJobStatus("$normalized/api/jobs/__healthcheck__")
            val code = response.code()
            val errorBody = response.errorBody()?.string()
            val parsedError = WaleedNetworkClient.parseErrorBody(errorBody)

            when {
                response.isSuccessful -> ConnectionCheckResult.Reachable(
                    normalized,
                    "Connected! Server responded with HTTP $code."
                )
                code == 404 && parsedError?.contains("Job not found", ignoreCase = true) == true ->
                    ConnectionCheckResult.Reachable(
                        normalized,
                        "Waleed AI Video Maker server is online and ready."
                    )
                code in 400..499 -> ConnectionCheckResult.Reachable(
                    normalized,
                    "Server reachable (HTTP $code${parsedError?.let { ": $it" } ?: ""})."
                )
                else -> ConnectionCheckResult.Unreachable(
                    normalized,
                    "Server returned HTTP $code${parsedError?.let { ": $it" } ?: ""}."
                )
            }
        } catch (e: IOException) {
            ConnectionCheckResult.Unreachable(
                normalized,
                e.localizedMessage ?: "Connection refused or timed out."
            )
        } catch (e: Exception) {
            ConnectionCheckResult.Unreachable(
                normalized,
                e.localizedMessage ?: "Unexpected network error."
            )
        }
    }

    suspend fun submitJob(
        story: String,
        minutes: Int,
        category: String,
        ratio: String,
        voiceGender: VoiceGender,
        voiceActorId: String,
        voiceMood: VoiceMood,
        videoQuality: VideoQuality,
        musicStyle: MusicStyle,
        autoDialoguePerScene: Boolean,
        separateSceneAudio: Boolean,
        syncVoiceover: Boolean,
        consistentVoice: Boolean,
        enableMusicAndSfx: Boolean,
        autoSubtitles: Boolean,
        characterConsistency: Boolean,
        directorScenes: List<DirectorScene>
    ): Result<VideoJobEntity> {
        val cleanStory = story.trim()
        val cleanCategory = category.trim().ifEmpty { "Storytelling" }

        if (cleanStory.isEmpty() || cleanStory.length > StorySceneSplitter.MAX_STORY_LENGTH) {
            return Result.failure(IllegalArgumentException("Story must be between 1 and 20,000 characters."))
        }
        if (minutes !in StorySceneSplitter.supportedMinutes) {
            return Result.failure(IllegalArgumentException("Select a valid duration (1, 5, 10, 15, 20, 25, or 30 min)."))
        }
        if (ratio !in StorySceneSplitter.supportedRatios) {
            return Result.failure(IllegalArgumentException("Aspect ratio must be 9:16 or 16:9."))
        }
        if (cleanCategory.length > StorySceneSplitter.MAX_CATEGORY_LENGTH) {
            return Result.failure(IllegalArgumentException("Category must be 100 characters or fewer."))
        }

        val actor = VoiceoverCatalog.findActor(voiceActorId)
        val sceneDtos = directorScenes.map {
            ScenePayloadDto(
                sceneNumber = it.sceneNumber,
                narrationRomanUrdu = it.narrationRomanUrdu,
                dialogueRomanUrdu = it.dialogueRomanUrdu,
                subtitleRomanUrdu = it.subtitleRomanUrdu,
                visualDirection = it.visualDirection,
                sfxCue = it.sfxCue
            )
        }
        val srtText = if (autoSubtitles && directorScenes.isNotEmpty()) {
            VoiceoverCatalog.buildSrt(directorScenes)
        } else {
            ""
        }
        val scenesJson = if (sceneDtos.isNotEmpty()) {
            runCatching { sceneListAdapter.toJson(sceneDtos) }.getOrDefault("")
        } else {
            ""
        }

        val serverUrl = WaleedNetworkClient.normalizeBaseUrl(preferences.serverUrlFlow.first())
        return try {
            val response = WaleedNetworkClient.api.createJob(
                url = "$serverUrl/api/jobs",
                request = CreateJobRequest(
                    story = cleanStory,
                    minutes = minutes,
                    category = cleanCategory,
                    ratio = ratio,
                    voiceLanguage = VoiceoverCatalog.DEFAULT_VOICE_LANGUAGE,
                    voiceAccent = VoiceoverCatalog.DEFAULT_ACCENT,
                    voiceGender = voiceGender.label,
                    voiceActor = actor.id,
                    voiceMood = voiceMood.label,
                    videoQuality = videoQuality.apiValue,
                    autoDialoguePerScene = autoDialoguePerScene,
                    separateSceneAudio = separateSceneAudio,
                    syncVoiceoverWithVideo = syncVoiceover,
                    consistentNarratorVoice = consistentVoice,
                    enableMusicAndSfx = enableMusicAndSfx,
                    musicStyle = if (enableMusicAndSfx) musicStyle.label else MusicStyle.NONE.label,
                    autoSubtitlesRomanUrdu = autoSubtitles,
                    characterConsistency = characterConsistency,
                    exportFormat = "mp4",
                    scenes = sceneDtos
                )
            )
            val now = System.currentTimeMillis()
            val entity = VideoJobEntity(
                id = response.id,
                story = cleanStory,
                minutes = minutes,
                category = cleanCategory,
                ratio = ratio,
                status = "Queued",
                progress = 0,
                currentClip = 0,
                totalClips = StorySceneSplitter.clipCountForMinutes(minutes),
                videoUrl = null,
                serverUrl = serverUrl,
                createdAt = now,
                updatedAt = now,
                voiceLanguage = VoiceoverCatalog.DEFAULT_VOICE_LANGUAGE,
                voiceAccent = VoiceoverCatalog.DEFAULT_ACCENT,
                voiceGender = voiceGender.label,
                voiceActorName = actor.displayName,
                voiceActorId = actor.id,
                voiceMood = voiceMood.label,
                videoQuality = videoQuality.label,
                musicStyle = if (enableMusicAndSfx) musicStyle.label else MusicStyle.NONE.label,
                autoSubtitles = autoSubtitles,
                characterConsistency = characterConsistency,
                subtitlesSrt = srtText,
                scenesJson = scenesJson
            )
            dao.upsertJob(entity)
            preferences.saveStudioDefaults(
                category = cleanCategory,
                minutes = minutes,
                ratio = ratio,
                voiceGender = voiceGender,
                voiceActorId = actor.id,
                voiceMood = voiceMood,
                videoQuality = videoQuality,
                musicStyle = musicStyle,
                autoSubtitles = autoSubtitles,
                enableMusicAndSfx = enableMusicAndSfx
            )
            Result.success(entity)
        } catch (e: Exception) {
            Result.failure(Exception(WaleedNetworkClient.extractErrorMessage(e), e))
        }
    }

    fun decodeScenes(scenesJson: String): List<DirectorScene> {
        if (scenesJson.isBlank()) return emptyList()
        val dtos = runCatching { sceneListAdapter.fromJson(scenesJson) }.getOrNull().orEmpty()
        return dtos.mapIndexed { idx, dto ->
            DirectorScene(
                sceneNumber = dto.sceneNumber,
                startSecond = idx * 8,
                endSecond = (idx + 1) * 8,
                narrationRomanUrdu = dto.narrationRomanUrdu,
                dialogueRomanUrdu = dto.dialogueRomanUrdu,
                subtitleRomanUrdu = dto.subtitleRomanUrdu,
                visualDirection = dto.visualDirection,
                sfxCue = dto.sfxCue
            )
        }
    }

    suspend fun refreshJob(jobId: String): Result<VideoJobEntity> {
        val existing = dao.getJob(jobId)
        val serverUrl = WaleedNetworkClient.normalizeBaseUrl(
            existing?.serverUrl ?: preferences.serverUrlFlow.first()
        )
        return try {
            val response = WaleedNetworkClient.api.getJobStatus("$serverUrl/api/jobs/$jobId")
            if (response.isSuccessful) {
                val remote = response.body()
                    ?: return Result.failure(IllegalStateException("Empty response from server."))
                val now = System.currentTimeMillis()
                val updated = if (existing != null) {
                    existing.copy(
                        status = remote.status,
                        progress = remote.progress.coerceIn(0, 100),
                        currentClip = remote.current,
                        totalClips = remote.total,
                        videoUrl = remote.videoUrl,
                        updatedAt = now
                    )
                } else {
                    VideoJobEntity(
                        id = remote.id,
                        story = "Tracked external job (${remote.id.take(8)})",
                        minutes = ((remote.total * StorySceneSplitter.CLIP_DURATION_SECONDS) / 60).coerceAtLeast(1),
                        category = "Storytelling",
                        ratio = "9:16",
                        status = remote.status,
                        progress = remote.progress.coerceIn(0, 100),
                        currentClip = remote.current,
                        totalClips = remote.total,
                        videoUrl = remote.videoUrl,
                        serverUrl = serverUrl,
                        createdAt = now,
                        updatedAt = now
                    )
                }
                dao.upsertJob(updated)
                Result.success(updated)
            } else {
                val serverErr = WaleedNetworkClient.parseErrorBody(response.errorBody()?.string())
                val msg = serverErr ?: "HTTP ${response.code()}"
                if (response.code() == 404 && existing != null && !existing.isTerminal) {
                    val marked = existing.copy(
                        status = "Failed: Job expired or not found on server",
                        updatedAt = System.currentTimeMillis()
                    )
                    dao.upsertJob(marked)
                    return Result.success(marked)
                }
                Result.failure(Exception(msg))
            }
        } catch (e: Exception) {
            Result.failure(Exception(WaleedNetworkClient.extractErrorMessage(e), e))
        }
    }

    suspend fun deleteJob(jobId: String) {
        dao.deleteJob(jobId)
    }
}
