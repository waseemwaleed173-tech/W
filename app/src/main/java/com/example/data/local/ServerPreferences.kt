package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.MusicStyle
import com.example.domain.VideoQuality
import com.example.domain.VoiceGender
import com.example.domain.VoiceMood
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "waleed_studio_prefs")

data class StudioPreferencesSnapshot(
    val serverUrl: String,
    val category: String,
    val minutes: Int,
    val ratio: String,
    val voiceGender: VoiceGender,
    val voiceActorId: String,
    val voiceMood: VoiceMood,
    val videoQuality: VideoQuality,
    val musicStyle: MusicStyle,
    val autoSubtitles: Boolean,
    val enableMusicAndSfx: Boolean
)

class ServerPreferences(private val context: Context) {

    private object Keys {
        val SERVER_URL = stringPreferencesKey("server_url")
        val DEFAULT_CATEGORY = stringPreferencesKey("default_category")
        val DEFAULT_MINUTES = intPreferencesKey("default_minutes")
        val DEFAULT_RATIO = stringPreferencesKey("default_ratio")
        val VOICE_GENDER = stringPreferencesKey("voice_gender")
        val VOICE_ACTOR_ID = stringPreferencesKey("voice_actor_id")
        val VOICE_MOOD = stringPreferencesKey("voice_mood")
        val VIDEO_QUALITY = stringPreferencesKey("video_quality")
        val MUSIC_STYLE = stringPreferencesKey("music_style")
        val AUTO_SUBTITLES = booleanPreferencesKey("auto_subtitles")
        val ENABLE_MUSIC_SFX = booleanPreferencesKey("enable_music_sfx")
    }

    val serverUrlFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.SERVER_URL] ?: DEFAULT_SERVER_URL
    }

    val studioDefaultsFlow: Flow<StudioPreferencesSnapshot> = context.dataStore.data.map { prefs ->
        val gender = runCatching {
            VoiceGender.valueOf(prefs[Keys.VOICE_GENDER] ?: VoiceGender.MALE.name)
        }.getOrDefault(VoiceGender.MALE)
        val mood = runCatching {
            VoiceMood.valueOf(prefs[Keys.VOICE_MOOD] ?: VoiceMood.STORYTELLING.name)
        }.getOrDefault(VoiceMood.STORYTELLING)
        val quality = runCatching {
            VideoQuality.valueOf(prefs[Keys.VIDEO_QUALITY] ?: VideoQuality.HIGHEST.name)
        }.getOrDefault(VideoQuality.HIGHEST)
        val music = runCatching {
            MusicStyle.valueOf(prefs[Keys.MUSIC_STYLE] ?: MusicStyle.CINEMATIC.name)
        }.getOrDefault(MusicStyle.CINEMATIC)

        StudioPreferencesSnapshot(
            serverUrl = prefs[Keys.SERVER_URL] ?: DEFAULT_SERVER_URL,
            category = prefs[Keys.DEFAULT_CATEGORY] ?: "Storytelling",
            minutes = prefs[Keys.DEFAULT_MINUTES] ?: DEFAULT_DURATION_MINUTES,
            ratio = prefs[Keys.DEFAULT_RATIO] ?: "9:16",
            voiceGender = gender,
            voiceActorId = prefs[Keys.VOICE_ACTOR_ID] ?: "Charon",
            voiceMood = mood,
            videoQuality = quality,
            musicStyle = music,
            autoSubtitles = prefs[Keys.AUTO_SUBTITLES] ?: true,
            enableMusicAndSfx = prefs[Keys.ENABLE_MUSIC_SFX] ?: true
        )
    }

    suspend fun saveServerUrl(url: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SERVER_URL] = url
        }
    }

    suspend fun saveStudioDefaults(
        category: String,
        minutes: Int,
        ratio: String,
        voiceGender: VoiceGender,
        voiceActorId: String,
        voiceMood: VoiceMood,
        videoQuality: VideoQuality,
        musicStyle: MusicStyle,
        autoSubtitles: Boolean,
        enableMusicAndSfx: Boolean
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DEFAULT_CATEGORY] = category
            prefs[Keys.DEFAULT_MINUTES] = minutes
            prefs[Keys.DEFAULT_RATIO] = ratio
            prefs[Keys.VOICE_GENDER] = voiceGender.name
            prefs[Keys.VOICE_ACTOR_ID] = voiceActorId
            prefs[Keys.VOICE_MOOD] = voiceMood.name
            prefs[Keys.VIDEO_QUALITY] = videoQuality.name
            prefs[Keys.MUSIC_STYLE] = musicStyle.name
            prefs[Keys.AUTO_SUBTITLES] = autoSubtitles
            prefs[Keys.ENABLE_MUSIC_SFX] = enableMusicAndSfx
        }
    }

    companion object {
        const val DEFAULT_SERVER_URL = "http://10.0.2.2:3000"
        const val DEFAULT_DURATION_MINUTES = 30
    }
}
