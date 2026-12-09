package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.SynthPlaybackState
import com.example.data.ai.AiMusicComposer
import com.example.data.local.AiTrackEntity
import com.example.ui.components.SystemCard
import com.example.ui.theme.LocalSoloFitColors
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SystemBorder
import com.example.viewmodel.AiMusicUiState
import com.example.viewmodel.SoloFitUiState
import kotlin.math.roundToInt

@Composable
fun AiMusicScreen(
    uiState: SoloFitUiState,
    onGenerateTrack: (String, Int) -> Unit,
    onTogglePlayback: (AiTrackEntity) -> Unit,
    onStopPlayback: () -> Unit,
    onDeleteTrack: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val soloColors = LocalSoloFitColors.current
    var promptText by remember { mutableStateOf(AiMusicComposer.presets.first().promptHint) }
    var bpmSlider by remember { mutableFloatStateOf(AiMusicComposer.presets.first().bpm.toFloat()) }
    var selectedPresetLabel by remember { mutableStateOf(AiMusicComposer.presets.first().label) }

    val playback = uiState.playbackState
    val activeTrack = uiState.aiTracks.firstOrNull { it.id == playback.activeTrackId }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. AI Music Composer Studio Card
        item {
            SystemCard(glowColor = soloColors.violet, highlighted = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "AI Music Studio",
                        tint = soloColors.cyan
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.ai_music_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Describe your workout mood. Gemini AI composes an original drum groove, bassline & synth loop, played live on your device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AiMusicComposer.presets.forEach { preset ->
                        FilterChip(
                            selected = selectedPresetLabel == preset.label,
                            onClick = {
                                selectedPresetLabel = preset.label
                                promptText = preset.promptHint
                                bpmSlider = preset.bpm.toFloat()
                            },
                            label = { Text(preset.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = soloColors.violet.copy(alpha = 0.25f),
                                selectedLabelColor = soloColors.cyan
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = promptText,
                    onValueChange = {
                        promptText = it
                        selectedPresetLabel = ""
                    },
                    label = { Text("Workout Vibe Prompt") },
                    placeholder = { Text("e.g., Dark energetic phonk for heavy deadlifts") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("ai_music_prompt_input")
                )

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "TEMPO",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${bpmSlider.roundToInt()} BPM",
                        style = MaterialTheme.typography.labelLarge,
                        color = soloColors.cyan
                    )
                }
                Slider(
                    value = bpmSlider,
                    onValueChange = { bpmSlider = it },
                    valueRange = 80f..170f,
                    colors = SliderDefaults.colors(
                        thumbColor = soloColors.cyan,
                        activeTrackColor = soloColors.cyan,
                        inactiveTrackColor = SystemBorder
                    )
                )

                val isGenerating = uiState.aiMusicState is AiMusicUiState.Loading
                Button(
                    onClick = { onGenerateTrack(promptText, bpmSlider.roundToInt()) },
                    enabled = !isGenerating && promptText.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("generate_ai_music_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = soloColors.cyan,
                        contentColor = ObsidianBg
                    )
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = ObsidianBg,
                            strokeWidth = 2.5.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("COMPOSING TRACK...", style = MaterialTheme.typography.labelLarge)
                    } else {
                        Icon(Icons.Default.GraphicEq, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("GENERATE AI TRACK", style = MaterialTheme.typography.labelLarge)
                    }
                }

                if (uiState.aiMusicState is AiMusicUiState.Error) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(soloColors.crimson.copy(alpha = 0.16f))
                            .border(1.dp, soloColors.crimson.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = uiState.aiMusicState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = soloColors.crimson
                        )
                    }
                }
            }
        }

        // 2. Live Synthesizer Deck (when playing)
        if (playback.isPlaying && activeTrack != null) {
            item {
                LiveSynthDeckCard(
                    track = activeTrack,
                    playback = playback,
                    onStop = onStopPlayback
                )
            }
        }

        // 3. Saved AI Tracks Library
        item {
            Text(
                text = "GENERATED WORKOUT SOUNDTRACKS (${uiState.aiTracks.size})",
                style = MaterialTheme.typography.labelLarge,
                color = soloColors.cyan
            )
        }

        if (uiState.aiTracks.isEmpty()) {
            item {
                SystemCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = "No AI tracks yet",
                            tint = soloColors.violet,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "NO AI TRACKS GENERATED YET",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Pick a vibe above and tap Generate AI Track to synthesize your personal gym soundtrack.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(uiState.aiTracks, key = { it.id }) { track ->
                val isPlayingThis = playback.isPlaying && playback.activeTrackId == track.id
                AiTrackCard(
                    track = track,
                    isPlaying = isPlayingThis,
                    onTogglePlay = { onTogglePlayback(track) },
                    onDelete = { onDeleteTrack(track.id) }
                )
            }
        }
    }
}

@Composable
private fun LiveSynthDeckCard(
    track: AiTrackEntity,
    playback: SynthPlaybackState,
    onStop: () -> Unit
) {
    val soloColors = LocalSoloFitColors.current
    SystemCard(glowColor = soloColors.cyan, highlighted = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "NOW SYNTHESIZING LIVE",
                    style = MaterialTheme.typography.labelSmall,
                    color = soloColors.emerald
                )
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "${track.genre} • ${track.bpm} BPM • ${track.musicalKey}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = soloColors.cyan
                )
            }
            Button(
                onClick = onStop,
                colors = ButtonDefaults.buttonColors(
                    containerColor = soloColors.crimson,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("stop_ai_music_button")
            ) {
                Icon(Icons.Default.Stop, contentDescription = "Stop music")
                Spacer(modifier = Modifier.width(4.dp))
                Text("Stop", style = MaterialTheme.typography.labelLarge)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Animated 8-bar visualizer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            playback.visualizerBars.forEach { level ->
                val animatedHeight by animateFloatAsState(
                    targetValue = level.coerceIn(0.12f, 1f),
                    animationSpec = spring(stiffness = 450f),
                    label = "vis_bar"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height((48 * animatedHeight).dp)
                        .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(soloColors.cyan, soloColors.violet)
                            )
                        )
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 16-step sequencer indicator
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            for (step in 0 until 16) {
                val active = step == playback.currentStep
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            when {
                                active -> soloColors.cyan
                                step % 4 == 0 -> soloColors.violet.copy(alpha = 0.55f)
                                else -> ObsidianBg
                            }
                        )
                )
            }
        }
    }
}

@Composable
private fun AiTrackCard(
    track: AiTrackEntity,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onDelete: () -> Unit
) {
    val soloColors = LocalSoloFitColors.current
    SystemCard(
        glowColor = if (isPlaying) soloColors.cyan else soloColors.violet,
        highlighted = isPlaying
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onTogglePlay,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (isPlaying) soloColors.cyan else SlateSurface)
                    .border(1.dp, soloColors.cyan, CircleShape)
                    .testTag("play_track_${track.id}")
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Stop ${track.title}" else "Play ${track.title}",
                    tint = if (isPlaying) ObsidianBg else soloColors.cyan
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isPlaying) soloColors.cyan else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${track.genre} • ${track.bpm} BPM • ${track.musicalKey} • ${track.energyLevel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = soloColors.violet
                )
                Text(
                    text = track.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_track_${track.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete track",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
