package com.example

import com.example.data.local.ServerPreferences
import com.example.data.network.WaleedNetworkClient
import com.example.domain.DirectorScene
import com.example.domain.StorySceneSplitter
import com.example.domain.VideoQuality
import com.example.domain.VoiceGender
import com.example.domain.VoiceMood
import com.example.domain.VoiceoverCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StorySceneSplitterTest {
    @Test
    fun clipCount_matchesBackendFormula() {
        assertEquals(8, StorySceneSplitter.clipCountForMinutes(1))
        assertEquals(38, StorySceneSplitter.clipCountForMinutes(5))
        assertEquals(75, StorySceneSplitter.clipCountForMinutes(10))
        assertEquals(225, StorySceneSplitter.clipCountForMinutes(30))
    }

    @Test
    fun previewScenes_distributesSentencesAcrossClips() {
        val story = "First scene. Second scene! Third scene?"
        val scenes = StorySceneSplitter.previewScenes(story, minutes = 1)
        assertEquals(8, scenes.size)
        assertTrue(scenes[0].contains("First scene."))
        assertTrue(scenes[1].contains("Second scene!"))
        assertTrue(scenes[2].contains("Third scene?"))
    }

    @Test
    fun normalizeBaseUrl_handlesSchemesAndTrailingSlashes() {
        assertEquals("http://10.0.2.2:3000", WaleedNetworkClient.normalizeBaseUrl("  http://10.0.2.2:3000/  "))
        assertEquals("https://waleed.run.app", WaleedNetworkClient.normalizeBaseUrl("waleed.run.app/"))
    }

    @Test
    fun voiceoverCatalog_enforcesDefaultsAndBothGenders() {
        assertEquals("Roman Urdu", VoiceoverCatalog.DEFAULT_VOICE_LANGUAGE)
        assertEquals("Pakistani Urdu", VoiceoverCatalog.DEFAULT_ACCENT)
        assertEquals(30, ServerPreferences.DEFAULT_DURATION_MINUTES)
        assertEquals("highest_supported", VideoQuality.HIGHEST.apiValue)
        assertTrue(VoiceoverCatalog.actorsForGender(VoiceGender.MALE).isNotEmpty())
        assertTrue(VoiceoverCatalog.actorsForGender(VoiceGender.FEMALE).isNotEmpty())
        assertEquals(5, VoiceMood.entries.size)
    }

    @Test
    fun buildSrt_formatsRomanUrduSubtitlesProperly() {
        val srt = VoiceoverCatalog.buildSrt(
            listOf(
                DirectorScene(
                    sceneNumber = 1,
                    startSecond = 0,
                    endSecond = 8,
                    narrationRomanUrdu = "Assalam o Alaikum dosto!",
                    dialogueRomanUrdu = "",
                    subtitleRomanUrdu = "Assalam o Alaikum dosto!",
                    visualDirection = "Night street",
                    sfxCue = "Rain"
                )
            )
        )
        assertTrue(srt.contains("00:00:00,000 --> 00:00:08,000"))
        assertTrue(srt.contains("Assalam o Alaikum dosto!"))
    }
}
