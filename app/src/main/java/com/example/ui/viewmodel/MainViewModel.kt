package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiStudioService
import com.example.ai.SceneAudioPlayer
import com.example.data.local.AppDatabase
import com.example.data.local.ServerPreferences
import com.example.data.local.VideoJobEntity
import com.example.data.repository.ConnectionCheckResult
import com.example.data.repository.VideoJobRepository
import com.example.domain.DirectorScene
import com.example.domain.MusicStyle
import com.example.domain.StorySceneSplitter
import com.example.domain.StoryTemplate
import com.example.domain.VideoQuality
import com.example.domain.VoiceGender
import com.example.domain.VoiceMood
import com.example.domain.VoiceoverCatalog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val TAG = "MainViewModel"

data class StudioUiState(
    val aiTopic: String = "",
    val isGeneratingStory: Boolean = false,
    val story: String = "",
    val minutes: Int = ServerPreferences.DEFAULT_DURATION_MINUTES,
    val category: String = "Storytelling",
    val ratio: String = "9:16",
    val voiceGender: VoiceGender = VoiceGender.MALE,
    val voiceActorId: String = "Charon",
    val voiceMood: VoiceMood = VoiceMood.STORYTELLING,
    val videoQuality: VideoQuality = VideoQuality.HIGHEST,
    val musicStyle: MusicStyle = MusicStyle.CINEMATIC,
    val autoDialoguePerScene: Boolean = true,
    val separateAudioPerScene: Boolean = true,
    val syncVoiceoverWithVideo: Boolean = true,
    val consistentNarratorVoice: Boolean = true,
    val enableMusicAndSfx: Boolean = true,
    val autoRomanUrduSubtitles: Boolean = true,
    val characterConsistency: Boolean = true,
    val directorScenes: List<DirectorScene> = emptyList(),
    val isGeneratingScenes: Boolean = false,
    val isSynthesizingSampleVoice: Boolean = false,
    val sampleVoicePath: String? = null,
    val voiceErrorMessage: String? = null,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val showScenePreview: Boolean = false
) {
    val estimatedClips: Int
        get() = StorySceneSplitter.clipCountForMinutes(minutes)

    val storyCharCount: Int
        get() = story.length

    val isStoryValid: Boolean
        get() = story.trim().isNotEmpty() && story.length <= StorySceneSplitter.MAX_STORY_LENGTH

    val isCategoryValid: Boolean
        get() = category.trim().isNotEmpty() && category.length <= StorySceneSplitter.MAX_CATEGORY_LENGTH

    val generatedSrtPreview: String
        get() = VoiceoverCatalog.buildSrt(directorScenes)
}

sealed interface ConnectionUiState {
    data object Idle : ConnectionUiState
    data object Checking : ConnectionUiState
    data class Success(val url: String, val message: String) : ConnectionUiState
    data class Error(val url: String, val message: String) : ConnectionUiState
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: VideoJobRepository = VideoJobRepository(
        dao = AppDatabase.getInstance(application).videoJobDao(),
        preferences = ServerPreferences(application)
    )

    private val geminiService = GeminiStudioService(application)
    private val audioPlayer = SceneAudioPlayer()

    val playingAudioKey: StateFlow<String?> = audioPlayer.playingKey

    val allJobs: StateFlow<List<VideoJobEntity>> = repository.allJobs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val serverUrl: StateFlow<String> = repository.serverUrlFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ServerPreferences.DEFAULT_SERVER_URL)

    private val _studioState = MutableStateFlow(StudioUiState())
    val studioState: StateFlow<StudioUiState> = _studioState.asStateFlow()

    private val _connectionState = MutableStateFlow<ConnectionUiState>(ConnectionUiState.Idle)
    val connectionState: StateFlow<ConnectionUiState> = _connectionState.asStateFlow()

    private val _trackJobError = MutableStateFlow<String?>(null)
    val trackJobError: StateFlow<String?> = _trackJobError.asStateFlow()

    private val _isTrackingExternal = MutableStateFlow(false)
    val isTrackingExternal: StateFlow<Boolean> = _isTrackingExternal.asStateFlow()

    private var pollingJob: Job? = null

    init {
        viewModelScope.launch {
            val defaults = repository.studioDefaultsFlow.first()
            _studioState.update {
                it.copy(
                    category = defaults.category,
                    minutes = defaults.minutes,
                    ratio = defaults.ratio,
                    voiceGender = defaults.voiceGender,
                    voiceActorId = defaults.voiceActorId,
                    voiceMood = defaults.voiceMood,
                    videoQuality = defaults.videoQuality,
                    musicStyle = defaults.musicStyle,
                    autoRomanUrduSubtitles = defaults.autoSubtitles,
                    enableMusicAndSfx = defaults.enableMusicAndSfx
                )
            }
        }
        startActiveJobPolling()
    }

    override fun onCleared() {
        audioPlayer.stop()
        super.onCleared()
    }

    fun observeJob(jobId: String): Flow<VideoJobEntity?> = repository.observeJob(jobId)

    fun decodeJobScenes(scenesJson: String): List<DirectorScene> = repository.decodeScenes(scenesJson)

    fun updateAiTopic(topic: String) {
        _studioState.update { it.copy(aiTopic = topic.take(300), errorMessage = null) }
    }

    fun updateStory(value: String) {
        _studioState.update {
            it.copy(
                story = value.take(StorySceneSplitter.MAX_STORY_LENGTH + 50),
                errorMessage = null
            )
        }
    }

    fun updateMinutes(minutes: Int) {
        _studioState.update { it.copy(minutes = minutes, errorMessage = null) }
    }

    fun updateCategory(category: String) {
        _studioState.update {
            it.copy(
                category = category.take(StorySceneSplitter.MAX_CATEGORY_LENGTH + 10),
                errorMessage = null
            )
        }
    }

    fun updateRatio(ratio: String) {
        _studioState.update { it.copy(ratio = ratio, errorMessage = null) }
    }

    fun updateVoiceGender(gender: VoiceGender) {
        val defaultActor = VoiceoverCatalog.actorsForGender(gender).first()
        _studioState.update {
            it.copy(
                voiceGender = gender,
                voiceActorId = defaultActor.id,
                sampleVoicePath = null,
                voiceErrorMessage = null
            )
        }
    }

    fun updateVoiceActor(actorId: String) {
        _studioState.update {
            it.copy(
                voiceActorId = actorId,
                sampleVoicePath = null,
                voiceErrorMessage = null
            )
        }
    }

    fun updateVoiceMood(mood: VoiceMood) {
        _studioState.update {
            it.copy(
                voiceMood = mood,
                musicStyle = if (it.enableMusicAndSfx) mood.defaultMusic else it.musicStyle,
                sampleVoicePath = null,
                voiceErrorMessage = null
            )
        }
    }

    fun updateVideoQuality(quality: VideoQuality) {
        _studioState.update { it.copy(videoQuality = quality) }
    }

    fun updateMusicStyle(style: MusicStyle) {
        _studioState.update {
            it.copy(
                musicStyle = style,
                enableMusicAndSfx = style != MusicStyle.NONE
            )
        }
    }

    fun toggleAutoDialogue(enabled: Boolean) {
        _studioState.update { it.copy(autoDialoguePerScene = enabled) }
    }

    fun toggleSeparateAudio(enabled: Boolean) {
        _studioState.update { it.copy(separateAudioPerScene = enabled) }
    }

    fun toggleSyncVoiceover(enabled: Boolean) {
        _studioState.update { it.copy(syncVoiceoverWithVideo = enabled) }
    }

    fun toggleConsistentVoice(enabled: Boolean) {
        _studioState.update { it.copy(consistentNarratorVoice = enabled) }
    }

    fun toggleMusicAndSfx(enabled: Boolean) {
        _studioState.update {
            it.copy(
                enableMusicAndSfx = enabled,
                musicStyle = if (enabled && it.musicStyle == MusicStyle.NONE) {
                    it.voiceMood.defaultMusic
                } else {
                    it.musicStyle
                }
            )
        }
    }

    fun toggleAutoSubtitles(enabled: Boolean) {
        _studioState.update { it.copy(autoRomanUrduSubtitles = enabled) }
    }

    fun toggleCharacterConsistency(enabled: Boolean) {
        _studioState.update { it.copy(characterConsistency = enabled) }
    }

    fun toggleScenePreview(show: Boolean) {
        _studioState.update { it.copy(showScenePreview = show) }
    }

    fun applyTemplate(template: StoryTemplate) {
        _studioState.update {
            it.copy(
                story = template.story,
                category = template.category,
                minutes = template.minutes,
                ratio = template.ratio,
                voiceMood = template.mood,
                musicStyle = template.mood.defaultMusic,
                directorScenes = emptyList(),
                errorMessage = null
            )
        }
    }

    fun clearStudioError() {
        _studioState.update { it.copy(errorMessage = null, voiceErrorMessage = null) }
    }

    fun clearTrackError() {
        _trackJobError.value = null
    }

    fun loadJobIntoStudio(job: VideoJobEntity) {
        val gender = if (job.voiceGender.equals("Female", ignoreCase = true)) {
            VoiceGender.FEMALE
        } else {
            VoiceGender.MALE
        }
        val mood = VoiceMood.entries.firstOrNull {
            it.label.equals(job.voiceMood, ignoreCase = true)
        } ?: VoiceMood.STORYTELLING
        val quality = VideoQuality.entries.firstOrNull {
            it.label.equals(job.videoQuality, ignoreCase = true)
        } ?: VideoQuality.HIGHEST

        _studioState.update {
            it.copy(
                story = job.story,
                minutes = if (job.minutes in StorySceneSplitter.supportedMinutes) job.minutes else 30,
                category = job.category,
                ratio = if (job.ratio in StorySceneSplitter.supportedRatios) job.ratio else "9:16",
                voiceGender = gender,
                voiceActorId = job.voiceActorId.ifBlank { "Charon" },
                voiceMood = mood,
                videoQuality = quality,
                autoRomanUrduSubtitles = job.autoSubtitles,
                characterConsistency = job.characterConsistency,
                directorScenes = repository.decodeScenes(job.scenesJson),
                errorMessage = null
            )
        }
    }

    fun generateRomanUrduStoryWithGemini() {
        val state = _studioState.value
        val topic = state.aiTopic.trim().ifEmpty {
            "${state.category} kahani in ${state.voiceMood.label} style"
        }
        if (state.isGeneratingStory) return

        viewModelScope.launch {
            _studioState.update {
                it.copy(
                    isGeneratingStory = true,
                    errorMessage = null,
                    directorScenes = emptyList()
                )
            }
            try {
                geminiService.streamRomanUrduStory(
                    topic = topic,
                    category = state.category,
                    minutes = state.minutes,
                    mood = state.voiceMood,
                    gender = state.voiceGender
                ).collect { partial ->
                    _studioState.update { it.copy(story = partial.take(StorySceneSplitter.MAX_STORY_LENGTH)) }
                }
                _studioState.update { it.copy(isGeneratingStory = false) }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini story generation timed out", e)
                _studioState.update {
                    it.copy(
                        isGeneratingStory = false,
                        errorMessage = "Gemini story generation timed out. Please try again."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini story generation failed", e)
                _studioState.update {
                    it.copy(
                        isGeneratingStory = false,
                        errorMessage = e.localizedMessage ?: "Gemini story generation failed."
                    )
                }
            }
        }
    }

    fun generateDirectorScenesWithGemini() {
        val state = _studioState.value
        if (!state.isStoryValid || state.isGeneratingScenes) return

        viewModelScope.launch {
            _studioState.update {
                it.copy(
                    isGeneratingScenes = true,
                    showScenePreview = true,
                    errorMessage = null
                )
            }
            try {
                val scenes = geminiService.generateDirectorScenes(
                    story = state.story,
                    minutes = state.minutes,
                    category = state.category,
                    mood = state.voiceMood,
                    musicStyle = state.musicStyle,
                    enableMusicAndSfx = state.enableMusicAndSfx,
                    characterConsistency = state.characterConsistency
                )
                _studioState.update {
                    it.copy(
                        isGeneratingScenes = false,
                        directorScenes = scenes
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Scene director timed out", e)
                _studioState.update {
                    it.copy(
                        isGeneratingScenes = false,
                        errorMessage = "Scene & subtitle generation timed out. Please try again."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Scene director failed", e)
                _studioState.update {
                    it.copy(
                        isGeneratingScenes = false,
                        errorMessage = e.localizedMessage ?: "Failed to generate Roman Urdu scenes."
                    )
                }
            }
        }
    }

    fun testSamplePakistaniVoice() {
        val state = _studioState.value
        if (state.isSynthesizingSampleVoice) return

        val key = "sample_${state.voiceActorId}_${state.voiceMood.name}"
        val existingPath = state.sampleVoicePath
        if (existingPath != null && java.io.File(existingPath).exists()) {
            audioPlayer.togglePlay(key, existingPath) { err ->
                _studioState.update { it.copy(voiceErrorMessage = err) }
            }
            return
        }

        viewModelScope.launch {
            _studioState.update { it.copy(isSynthesizingSampleVoice = true, voiceErrorMessage = null) }
            try {
                val file = geminiService.synthesizeSceneVoiceover(
                    cacheKey = key,
                    spokenRomanUrduText = VoiceoverCatalog.SAMPLE_ROMAN_URDU_VOICE,
                    voiceActorId = state.voiceActorId,
                    mood = state.voiceMood
                )
                _studioState.update {
                    it.copy(
                        isSynthesizingSampleVoice = false,
                        sampleVoicePath = file.absolutePath
                    )
                }
                audioPlayer.togglePlay(key, file.absolutePath) { err ->
                    _studioState.update { it.copy(voiceErrorMessage = err) }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Sample TTS timed out", e)
                _studioState.update {
                    it.copy(
                        isSynthesizingSampleVoice = false,
                        voiceErrorMessage = "Voice synthesis timed out. Please retry."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Sample TTS failed", e)
                _studioState.update {
                    it.copy(
                        isSynthesizingSampleVoice = false,
                        voiceErrorMessage = e.localizedMessage ?: "Voiceover synthesis failed."
                    )
                }
            }
        }
    }

    fun synthesizeAndPlaySceneVoice(sceneNumber: Int) {
        val state = _studioState.value
        val scene = state.directorScenes.firstOrNull { it.sceneNumber == sceneNumber } ?: return
        val key = "studio_scene_${scene.sceneNumber}_${state.voiceActorId}"

        val existing = scene.localAudioPath
        if (existing != null && java.io.File(existing).exists()) {
            audioPlayer.togglePlay(key, existing) { err ->
                updateSceneAudioError(sceneNumber, err)
            }
            return
        }

        viewModelScope.launch {
            _studioState.update { current ->
                current.copy(
                    directorScenes = current.directorScenes.map {
                        if (it.sceneNumber == sceneNumber) it.copy(isSynthesizingAudio = true, audioError = null) else it
                    }
                )
            }
            try {
                val spokenLine = buildString {
                    append(scene.narrationRomanUrdu)
                    if (scene.dialogueRomanUrdu.isNotBlank()) {
                        append(" ")
                        append(scene.dialogueRomanUrdu)
                    }
                }.trim()
                val file = geminiService.synthesizeSceneVoiceover(
                    cacheKey = key,
                    spokenRomanUrduText = spokenLine,
                    voiceActorId = state.voiceActorId,
                    mood = state.voiceMood
                )
                _studioState.update { current ->
                    current.copy(
                        directorScenes = current.directorScenes.map {
                            if (it.sceneNumber == sceneNumber) {
                                it.copy(
                                    isSynthesizingAudio = false,
                                    localAudioPath = file.absolutePath,
                                    audioError = null
                                )
                            } else {
                                it
                            }
                        }
                    )
                }
                audioPlayer.togglePlay(key, file.absolutePath) { err ->
                    updateSceneAudioError(sceneNumber, err)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Scene TTS timed out", e)
                updateSceneAudioError(sceneNumber, "Voice synthesis timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Scene TTS failed", e)
                updateSceneAudioError(sceneNumber, e.localizedMessage ?: "TTS synthesis failed.")
            }
        }
    }

    private fun updateSceneAudioError(sceneNumber: Int, message: String) {
        _studioState.update { current ->
            current.copy(
                directorScenes = current.directorScenes.map {
                    if (it.sceneNumber == sceneNumber) {
                        it.copy(isSynthesizingAudio = false, audioError = message)
                    } else {
                        it
                    }
                }
            )
        }
    }

    fun stopAudioPlayback() {
        audioPlayer.stop()
    }

    fun submitVideoJob(onCreated: (String) -> Unit) {
        val current = _studioState.value
        if (current.isSubmitting) return

        viewModelScope.launch {
            _studioState.update { it.copy(isSubmitting = true, errorMessage = null) }
            val result = repository.submitJob(
                story = current.story,
                minutes = current.minutes,
                category = current.category,
                ratio = current.ratio,
                voiceGender = current.voiceGender,
                voiceActorId = current.voiceActorId,
                voiceMood = current.voiceMood,
                videoQuality = current.videoQuality,
                musicStyle = current.musicStyle,
                autoDialoguePerScene = current.autoDialoguePerScene,
                separateSceneAudio = current.separateAudioPerScene,
                syncVoiceover = current.syncVoiceoverWithVideo,
                consistentVoice = current.consistentNarratorVoice,
                enableMusicAndSfx = current.enableMusicAndSfx,
                autoSubtitles = current.autoRomanUrduSubtitles,
                characterConsistency = current.characterConsistency,
                directorScenes = current.directorScenes
            )
            result.fold(
                onSuccess = { created ->
                    _studioState.update { it.copy(isSubmitting = false) }
                    onCreated(created.id)
                },
                onFailure = { error ->
                    _studioState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = error.localizedMessage ?: "Failed to create job."
                        )
                    }
                }
            )
        }
    }

    fun refreshJobNow(jobId: String) {
        viewModelScope.launch {
            repository.refreshJob(jobId)
        }
    }

    fun trackExistingJob(rawJobId: String, onFound: (String) -> Unit) {
        val jobId = rawJobId.trim()
        if (jobId.isEmpty()) {
            _trackJobError.value = "Enter a valid Job ID."
            return
        }
        viewModelScope.launch {
            _isTrackingExternal.value = true
            _trackJobError.value = null
            val result = repository.refreshJob(jobId)
            _isTrackingExternal.value = false
            result.fold(
                onSuccess = { onFound(it.id) },
                onFailure = { err ->
                    _trackJobError.value = err.localizedMessage ?: "Job not found on server."
                }
            )
        }
    }

    fun deleteJob(jobId: String) {
        viewModelScope.launch {
            repository.deleteJob(jobId)
        }
    }

    fun saveAndTestServerUrl(rawUrl: String) {
        viewModelScope.launch {
            _connectionState.value = ConnectionUiState.Checking
            val normalized = repository.saveServerUrl(rawUrl)
            when (val res = repository.testServerConnection(normalized)) {
                is ConnectionCheckResult.Reachable -> {
                    _connectionState.value = ConnectionUiState.Success(res.normalizedUrl, res.detail)
                }
                is ConnectionCheckResult.Unreachable -> {
                    _connectionState.value = ConnectionUiState.Error(res.normalizedUrl, res.error)
                }
            }
        }
    }

    fun resetConnectionState() {
        _connectionState.value = ConnectionUiState.Idle
    }

    private fun startActiveJobPolling() {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            while (isActive) {
                try {
                    val activeJobs = allJobs.value.filter { !it.isTerminal }
                    for (job in activeJobs) {
                        repository.refreshJob(job.id)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Keep polling loop resilient on transient errors
                }
                delay(4_000L)
            }
        }
    }
}
