package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropLandscape
import androidx.compose.material.icons.filled.CropPortrait
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.DirectorScene
import com.example.domain.MusicStyle
import com.example.domain.StorySceneSplitter
import com.example.domain.StoryTemplate
import com.example.domain.VideoQuality
import com.example.domain.VoiceGender
import com.example.domain.VoiceMood
import com.example.domain.VoiceoverCatalog
import com.example.ui.components.CinemaInfoPill
import com.example.ui.components.MonoTag
import com.example.ui.components.SectionHeader
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewmodel.StudioUiState

@Composable
fun StudioScreen(
    state: StudioUiState,
    serverUrl: String,
    playingAudioKey: String?,
    onAiTopicChange: (String) -> Unit,
    onGenerateAiStory: () -> Unit,
    onGenerateDirectorScenes: () -> Unit,
    onStoryChange: (String) -> Unit,
    onMinutesChange: (Int) -> Unit,
    onCategoryChange: (String) -> Unit,
    onRatioChange: (String) -> Unit,
    onVoiceGenderChange: (VoiceGender) -> Unit,
    onVoiceActorChange: (String) -> Unit,
    onVoiceMoodChange: (VoiceMood) -> Unit,
    onVideoQualityChange: (VideoQuality) -> Unit,
    onMusicStyleChange: (MusicStyle) -> Unit,
    onToggleAutoDialogue: (Boolean) -> Unit,
    onToggleSeparateAudio: (Boolean) -> Unit,
    onToggleSyncVoiceover: (Boolean) -> Unit,
    onToggleConsistentVoice: (Boolean) -> Unit,
    onToggleMusicAndSfx: (Boolean) -> Unit,
    onToggleAutoSubtitles: (Boolean) -> Unit,
    onToggleCharacterConsistency: (Boolean) -> Unit,
    onTestSampleVoice: () -> Unit,
    onSynthesizeSceneVoice: (Int) -> Unit,
    onToggleScenePreview: (Boolean) -> Unit,
    onApplyTemplate: (StoryTemplate) -> Unit,
    onClearError: () -> Unit,
    onOpenServerSettings: () -> Unit,
    onSubmitJob: () -> Unit,
    modifier: Modifier = Modifier
) {
    val previewScenes by remember(state.story, state.minutes, state.showScenePreview, state.directorScenes) {
        derivedStateOf {
            if (state.showScenePreview && state.directorScenes.isEmpty()) {
                StorySceneSplitter.previewScenes(state.story, state.minutes)
            } else {
                emptyList()
            }
        }
    }

    val sampleAudioKey = "sample_${state.voiceActorId}_${state.voiceMood.name}"
    val isSamplePlaying = playingAudioKey == sampleAudioKey

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Cinematic Hero Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(195.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_studio_hero),
                    contentDescription = stringResource(R.string.hero_banner_desc),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.2f),
                                    Color(0xFF0B0D12).copy(alpha = 0.94f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CinemaInfoPill(label = "Roman Urdu · Pakistani")
                        Surface(
                            onClick = onOpenServerSettings,
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("hero_server_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Dns,
                                    contentDescription = "Server configuration",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = serverUrl.removePrefix("https://").removePrefix("http://"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 150.dp)
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Waleed AI Video Maker",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Text(
                            text = "Gemini Roman Urdu writer, Pakistani TTS voiceovers, Veo 3.1 video clips & auto MP4 + subtitles.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.8f),
                            maxLines = 2
                        )
                    }
                }
            }

            // Gemini AI Roman Urdu Story Generator Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(
                        title = "Gemini AI Story Writer",
                        subtitle = "Generates 100% Roman Urdu script (English letters only)",
                        trailing = {
                            MonoTag(
                                text = state.voiceMood.label,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        }
                    )

                    OutlinedTextField(
                        value = state.aiTopic,
                        onValueChange = onAiTopicChange,
                        label = { Text("Story Topic or Idea") },
                        placeholder = { Text("e.g., Purani haveli ka raaz, or Ek imandar dost ki kahani") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_topic_input")
                    )

                    Button(
                        onClick = onGenerateAiStory,
                        enabled = !state.isGeneratingStory,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("generate_ai_story_button")
                    ) {
                        if (state.isGeneratingStory) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Writing Roman Urdu Story...")
                        } else {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Generate Roman Urdu Story")
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StorySceneSplitter.starterTemplates.forEachIndexed { idx, template ->
                            OutlinedButton(
                                onClick = { onApplyTemplate(template) },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("starter_template_$idx")
                            ) {
                                Text(
                                    text = template.title,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }

            // Story Script & AI Scene Director Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(
                        title = "Roman Urdu Script & Scenes",
                        subtitle = "Auto dialogue & subtitles per scene (English letters only)",
                        trailing = {
                            if (state.story.isNotEmpty()) {
                                IconButton(
                                    onClick = { onStoryChange("") },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("clear_story_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Clear,
                                        contentDescription = "Clear story text"
                                    )
                                }
                            }
                        }
                    )

                    OutlinedTextField(
                        value = state.story,
                        onValueChange = onStoryChange,
                        placeholder = {
                            Text(
                                text = "Assalam o Alaikum dosto! Aaj hum aik bohat hi mazedar kahani dekhnay ja rahay hain...",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        minLines = 6,
                        maxLines = 12,
                        isError = state.story.length > StorySceneSplitter.MAX_STORY_LENGTH,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("story_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${state.storyCharCount} / 20,000 chars",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = if (state.storyCharCount > StorySceneSplitter.MAX_STORY_LENGTH) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )

                        TextButton(
                            onClick = { onToggleScenePreview(!state.showScenePreview) },
                            enabled = state.story.isNotBlank(),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("toggle_scene_preview_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ViewCarousel,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (state.showScenePreview) "Hide Scenes" else "Split (${state.estimatedClips})",
                                style = MaterialTheme.typography.labelMedium
                            )
                            Icon(
                                imageVector = if (state.showScenePreview) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onGenerateDirectorScenes,
                        enabled = state.isStoryValid && !state.isGeneratingScenes,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("generate_director_scenes_button")
                    ) {
                        if (state.isGeneratingScenes) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Building Roman Urdu Scenes & Subtitles...")
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Subtitles,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "AI Scene Director, Dialogue & Subtitles",
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }

                    // Structured AI Director Scenes with Separate Per-Scene Voiceover Audio
                    AnimatedVisibility(visible = state.directorScenes.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "AI Director Scenes (${state.directorScenes.size} chapters · Separate Voiceovers)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            state.directorScenes.forEach { scene ->
                                DirectorSceneCard(
                                    scene = scene,
                                    voiceActorId = state.voiceActorId,
                                    playingAudioKey = playingAudioKey,
                                    onPlayOrSynthesize = { onSynthesizeSceneVoice(scene.sceneNumber) }
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = state.showScenePreview && previewScenes.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "8-Second Veo Clip Breakdown (${state.estimatedClips} clips)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            previewScenes.take(10).forEach { scene ->
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Notes,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(14.dp)
                                    )
                                    Text(
                                        text = scene,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            if (previewScenes.size > 10) {
                                Text(
                                    text = "+ ${previewScenes.size - 10} more 8s scenes scheduled",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Roman Urdu Voiceover & Audio Studio Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SectionHeader(
                        title = "Pakistani Roman Urdu Voiceover",
                        subtitle = "Consistent narrator voice · English letters only (no Hindi/English)",
                        trailing = {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(50)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "Pakistani Urdu",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    )

                    // Male / Female Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        VoiceGender.entries.forEach { gender ->
                            val selected = state.voiceGender == gender
                            FilterChip(
                                selected = selected,
                                onClick = { onVoiceGenderChange(gender) },
                                label = { Text("${gender.label} Voice") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.RecordVoiceOver,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("voice_gender_${gender.name.lowercase()}")
                            )
                        }
                    }

                    // Narrator Actor Selection
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Narrator Voice (Locked for Entire Video)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VoiceoverCatalog.actorsForGender(state.voiceGender).forEach { actor ->
                                FilterChip(
                                    selected = state.voiceActorId == actor.id,
                                    onClick = { onVoiceActorChange(actor.id) },
                                    label = { Text(actor.displayName) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.secondary
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("voice_actor_${actor.id.lowercase()}")
                                )
                            }
                        }
                    }

                    // Voice Moods: Storytelling, Funny, Emotional, Horror, Islamic
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Voice Tone & Mood",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VoiceMood.entries.forEach { mood ->
                                FilterChip(
                                    selected = state.voiceMood == mood,
                                    onClick = { onVoiceMoodChange(mood) },
                                    label = { Text(mood.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("voice_mood_${mood.name.lowercase()}")
                                )
                            }
                        }
                    }

                    // Sample Roman Urdu TTS Preview Button
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "\"${VoiceoverCatalog.SAMPLE_ROMAN_URDU_VOICE}\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = onTestSampleVoice,
                                enabled = !state.isSynthesizingSampleVoice,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("test_sample_voice_button")
                            ) {
                                if (state.isSynthesizingSampleVoice) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Synthesizing Pakistani Urdu Voice...")
                                } else {
                                    Icon(
                                        imageVector = if (isSamplePlaying) Icons.Filled.Stop else Icons.Filled.GraphicEq,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        if (isSamplePlaying) "Stop Sample Voiceover"
                                        else "Preview ${VoiceoverCatalog.findActor(state.voiceActorId).displayName} (${state.voiceMood.label})"
                                    )
                                }
                            }
                            if (state.voiceErrorMessage != null) {
                                Text(
                                    text = state.voiceErrorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    // Background Music & SFX Style
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MusicNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Background Music & Sound Effects",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            Switch(
                                checked = state.enableMusicAndSfx,
                                onCheckedChange = onToggleMusicAndSfx,
                                modifier = Modifier.testTag("music_sfx_switch")
                            )
                        }
                        AnimatedVisibility(visible = state.enableMusicAndSfx) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MusicStyle.entries.filter { it != MusicStyle.NONE }.forEach { style ->
                                    FilterChip(
                                        selected = state.musicStyle == style,
                                        onClick = { onMusicStyleChange(style) },
                                        label = { Text(style.label) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    )
                                }
                            }
                        }
                    }

                    // Production Automation Toggles
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SettingToggleRow(
                            title = "Auto Dialogue Every Scene",
                            checked = state.autoDialoguePerScene,
                            onCheckedChange = onToggleAutoDialogue
                        )
                        SettingToggleRow(
                            title = "Separate Audio Track per Scene",
                            checked = state.separateAudioPerScene,
                            onCheckedChange = onToggleSeparateAudio
                        )
                        SettingToggleRow(
                            title = "Synchronize Voiceover with Video",
                            checked = state.syncVoiceoverWithVideo,
                            onCheckedChange = onToggleSyncVoiceover
                        )
                        SettingToggleRow(
                            title = "Same Narrator Voice Throughout",
                            checked = state.consistentNarratorVoice,
                            onCheckedChange = onToggleConsistentVoice
                        )
                        SettingToggleRow(
                            title = "Automatic Roman Urdu Subtitles",
                            checked = state.autoRomanUrduSubtitles,
                            onCheckedChange = onToggleAutoSubtitles
                        )
                        SettingToggleRow(
                            title = "Character Consistency (Veo 3.1)",
                            checked = state.characterConsistency,
                            onCheckedChange = onToggleCharacterConsistency
                        )
                    }
                }
            }

            // Format, Quality & Duration Card (Defaults: 30 Min, Highest Supported, 9:16 or 16:9)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SectionHeader(
                        title = "Format, Quality & Duration",
                        subtitle = "Defaults: 30m · Highest Supported · MP4 Export",
                        trailing = {
                            MonoTag(
                                text = "${state.estimatedClips} clips",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RatioOptionCard(
                            ratio = "9:16",
                            title = "Vertical",
                            subtitle = "Reels & Shorts",
                            selected = state.ratio == "9:16",
                            onClick = { onRatioChange("9:16") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ratio_9_16_card")
                        )
                        RatioOptionCard(
                            ratio = "16:9",
                            title = "Widescreen",
                            subtitle = "YouTube & Cinema",
                            selected = state.ratio == "16:9",
                            onClick = { onRatioChange("16:9") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ratio_16_9_card")
                        )
                    }

                    // Video Quality Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VideoQuality.entries.forEach { quality ->
                            FilterChip(
                                selected = state.videoQuality == quality,
                                onClick = { onVideoQualityChange(quality) },
                                label = { Text(quality.label) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.HighQuality,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.secondary
                                ),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }

                    // Duration Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StorySceneSplitter.supportedMinutes.forEach { mins ->
                            val selected = state.minutes == mins
                            FilterChip(
                                selected = selected,
                                onClick = { onMinutesChange(mins) },
                                label = {
                                    Text(
                                        text = "${mins}m",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Schedule,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("duration_${mins}_chip")
                            )
                        }
                    }

                    // Category Chips + Custom Input
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StorySceneSplitter.suggestedCategories.forEach { cat ->
                            FilterChip(
                                selected = state.category.equals(cat, ignoreCase = true),
                                onClick = { onCategoryChange(cat) },
                                label = { Text(cat) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }

                    OutlinedTextField(
                        value = state.category,
                        onValueChange = onCategoryChange,
                        label = { Text("Category (max 100 chars)") },
                        singleLine = true,
                        isError = !state.isCategoryValid,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("category_input")
                    )
                }
            }

            // Error banner
            AnimatedVisibility(visible = state.errorMessage != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = state.errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onClearError,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Dismiss error",
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            // Submit CTA
            Button(
                onClick = onSubmitJob,
                enabled = !state.isSubmitting && state.isStoryValid && state.isCategoryValid,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("generate_video_button")
            ) {
                if (state.isSubmitting) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Dispatching to Waleed AI...",
                        style = MaterialTheme.typography.titleMedium
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.MovieCreation,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Create ${state.minutes}m MP4 (${state.estimatedClips} Clips)",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DirectorSceneCard(
    scene: DirectorScene,
    voiceActorId: String,
    playingAudioKey: String?,
    onPlayOrSynthesize: () -> Unit
) {
    val key = "studio_scene_${scene.sceneNumber}_$voiceActorId"
    val isPlaying = playingAudioKey == key

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MonoTag(text = "Scene ${scene.sceneNumber} · ${scene.startSecond}s–${scene.endSecond}s")
                OutlinedButton(
                    onClick = onPlayOrSynthesize,
                    enabled = !scene.isSynthesizingAudio,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    if (scene.isSynthesizingAudio) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("TTS...", style = MaterialTheme.typography.labelSmall)
                    } else {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                            contentDescription = "Play scene voiceover",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = when {
                                isPlaying -> "Stop"
                                scene.localAudioPath != null -> "Play Voice"
                                else -> "Voiceover"
                            },
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            Text(
                text = "Narration: ${scene.narrationRomanUrdu}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (scene.dialogueRomanUrdu.isNotBlank()) {
                Text(
                    text = "Dialogue: ${scene.dialogueRomanUrdu}",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (scene.subtitleRomanUrdu.isNotBlank()) {
                Text(
                    text = "Subtitle: ${scene.subtitleRomanUrdu}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            if (scene.sfxCue.isNotBlank()) {
                Text(
                    text = "Audio/SFX: ${scene.sfxCue}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (scene.audioError != null) {
                Text(
                    text = scene.audioError,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun RatioOptionCard(
    ratio: String,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    val bgColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.surface
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (ratio == "9:16") Icons.Filled.CropPortrait else Icons.Filled.CropLandscape,
                    contentDescription = "$ratio aspect ratio",
                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column {
                Text(
                    text = ratio,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$title · $subtitle",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
