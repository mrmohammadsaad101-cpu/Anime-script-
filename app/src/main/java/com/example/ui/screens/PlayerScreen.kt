package com.example.ui.screens

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.engine.AnimeStageRenderer
import com.example.engine.StageFrameState
import com.example.export.Mp4VideoExporter
import com.example.model.AnimeScene
import com.example.model.ExportResolution
import com.example.model.ExportState
import com.example.ui.AnimeStudioViewModel
import com.example.ui.components.AnimeStageCanvas
import com.example.ui.components.ShonenSectionHeader
import com.example.ui.components.StudioEmptyState
import com.example.ui.components.StudioTagPill
import com.example.ui.components.formatFileSize
import com.example.ui.components.formatTimecode
import com.example.ui.theme.LocalShonenAccents
import java.util.Locale

@Composable
fun PlayerScreen(
    viewModel: AnimeStudioViewModel,
    playRequestToken: Long,
    onLoadSample: () -> Unit,
    contentPadding: PaddingValues
) {
    val context = LocalContext.current
    val project by viewModel.activeProject.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val selectedSceneIndex by viewModel.selectedSceneIndex.collectAsStateWithLifecycle()
    val assetVersion by viewModel.assetVersion.collectAsStateWithLifecycle()
    val exportConfig by viewModel.exportConfig.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()
    val ttsUnavailable by viewModel.ttsController.isUnavailable.collectAsStateWithLifecycle()
    val accents = LocalShonenAccents.current

    val scenes = project?.scenes.orEmpty()
    val totalDuration = remember(scenes) {
        scenes.sumOf { it.clampedDuration().toDouble() }.toFloat().coerceAtLeast(0.01f)
    }

    var currentIdx by remember { mutableIntStateOf(0) }
    var sceneElapsed by remember { mutableFloatStateOf(0f) }
    var globalElapsed by remember { mutableFloatStateOf(0f) }
    var isPlaying by remember { mutableStateOf(false) }
    var isFullscreen by remember { mutableStateOf(false) }
    var lastSpokenKey by remember { mutableStateOf<String?>(null) }
    var lastHandledToken by remember { mutableStateOf(0L) }

    // Keep index clamped if scenes list shrinks/changes
    LaunchedEffect(scenes.size, project?.id) {
        if (scenes.isEmpty()) {
            isPlaying = false
            currentIdx = 0
            sceneElapsed = 0f
            viewModel.ttsController.stop()
        } else if (currentIdx >= scenes.size) {
            currentIdx = scenes.lastIndex
            sceneElapsed = 0f
        }
    }

    // Respond to Play All / Play Scene requests coming from Studio or Scenes
    LaunchedEffect(playRequestToken, scenes.size) {
        if (playRequestToken != 0L && playRequestToken != lastHandledToken && scenes.isNotEmpty()) {
            lastHandledToken = playRequestToken
            currentIdx = selectedSceneIndex.coerceIn(0, scenes.lastIndex)
            sceneElapsed = 0f
            lastSpokenKey = null
            isPlaying = true
        }
    }

    // Stop voiceover when leaving Player screen
    DisposableEffect(Unit) {
        onDispose {
            viewModel.ttsController.stop()
        }
    }

    // Pause automatically while exporting MP4 so resources focus on encoding
    LaunchedEffect(exportState) {
        if (exportState is ExportState.Exporting && isPlaying) {
            isPlaying = false
            viewModel.ttsController.stop()
        }
    }

    // Legacy Android 7-9 WRITE_EXTERNAL_STORAGE launcher for Movies/AnimeScript2D/
    val legacyWriteLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        // Whether granted or denied, Mp4VideoExporter saves cleanly (public Movies if granted, app Movies if denied)
        viewModel.exportVideo()
    }

    fun triggerExport() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            legacyWriteLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            viewModel.exportVideo()
        }
    }

    fun jumpToScene(index: Int, autoPlay: Boolean = isPlaying) {
        if (scenes.isEmpty()) return
        currentIdx = index.coerceIn(0, scenes.lastIndex)
        sceneElapsed = 0f
        lastSpokenKey = null
        viewModel.ttsController.stop()
        viewModel.selectScene(currentIdx)
        isPlaying = autoPlay
    }

    fun seekToGlobalTime(targetSec: Float) {
        if (scenes.isEmpty()) return
        var remaining = targetSec.coerceIn(0f, totalDuration)
        for (i in scenes.indices) {
            val dur = scenes[i].clampedDuration()
            if (remaining <= dur || i == scenes.lastIndex) {
                currentIdx = i
                sceneElapsed = remaining.coerceIn(0f, dur)
                lastSpokenKey = null
                viewModel.ttsController.stop()
                return
            }
            remaining -= dur
        }
    }

    // 60fps-style frame clock (runs continuously for subtle idle breathing, advances scenes when isPlaying)
    LaunchedEffect(scenes, isPlaying, settings.ttsMuted) {
        if (scenes.isEmpty()) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNs != 0L) {
                    val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    globalElapsed += dt
                    if (isPlaying) {
                        val active = scenes.getOrNull(currentIdx)
                        if (active != null) {
                            sceneElapsed += dt
                            val slice = AnimeStageRenderer.resolveActiveDialogue(active, sceneElapsed, true)
                            if (slice != null) {
                                val key = "${active.id}:${slice.speakerIndex}:${currentIdx}"
                                if (key != lastSpokenKey) {
                                    lastSpokenKey = key
                                    val def = viewModel.assetManager.getCharacterDefinition(slice.speaker.characterId)
                                    viewModel.ttsController.speak(
                                        text = slice.speaker.dialogueLine,
                                        pitch = def.voicePitch,
                                        rate = def.voiceRate
                                    )
                                }
                            }
                            if (sceneElapsed >= active.clampedDuration()) {
                                if (currentIdx < scenes.lastIndex) {
                                    currentIdx += 1
                                    sceneElapsed = 0f
                                    lastSpokenKey = null
                                    viewModel.selectScene(currentIdx)
                                } else {
                                    sceneElapsed = active.clampedDuration()
                                    isPlaying = false
                                }
                            }
                        }
                    }
                }
                lastNs = now
            }
        }
    }

    val safeIdx = currentIdx.coerceIn(0, (scenes.size - 1).coerceAtLeast(0))
    val currentScene = scenes.getOrNull(safeIdx)
    val cumulativeBefore = remember(scenes, safeIdx) {
        scenes.take(safeIdx).sumOf { it.clampedDuration().toDouble() }.toFloat()
    }
    val currentGlobalPos = (cumulativeBefore + sceneElapsed).coerceIn(0f, totalDuration)

    fun togglePlay() {
        if (scenes.isEmpty()) return
        if (isPlaying) {
            isPlaying = false
            viewModel.ttsController.stop()
        } else {
            if (safeIdx == scenes.lastIndex && sceneElapsed >= (currentScene?.clampedDuration() ?: 0f) - 0.05f) {
                currentIdx = 0
                sceneElapsed = 0f
            }
            lastSpokenKey = null
            isPlaying = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentAlignment = Alignment.TopCenter
    ) {
        if (scenes.isEmpty() || currentScene == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                StudioEmptyState(
                    icon = Icons.Default.MovieFilter,
                    title = stringResource(R.string.player_empty_title),
                    body = stringResource(R.string.player_empty_body),
                    actionLabel = stringResource(R.string.studio_sample),
                    onAction = onLoadSample
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 900.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = project?.title ?: "Stage Player",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            StudioTagPill(
                                text = "SC ${safeIdx + 1}/${scenes.size}",
                                containerColor = accents.vermilion,
                                contentColor = Color.White
                            )
                            StudioTagPill(
                                text = currentScene.cameraMotion.label,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                icon = Icons.Default.Videocam
                            )
                            if (currentScene.speedLines) {
                                StudioTagPill(
                                    text = "SPEED FX",
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                    icon = Icons.Default.Bolt
                                )
                            }
                        }
                    }
                    if (ttsUnavailable) {
                        StudioTagPill(
                            text = "TTS OFF",
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // 2D Anime Stage Viewport (16:9)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .background(Color.Black)
                            .clickable { togglePlay() }
                    ) {
                        AnimeStageCanvas(
                            renderer = viewModel.stageRenderer,
                            assetManager = viewModel.assetManager,
                            frameState = StageFrameState(
                                scene = currentScene,
                                sceneElapsedSec = sceneElapsed,
                                globalElapsedSec = globalElapsed,
                                isPlaying = isPlaying,
                                showDialogueBanner = true,
                                showSceneBadge = true
                            ),
                            assetVersion = assetVersion,
                            modifier = Modifier.fillMaxSize(),
                            contentDesc = "Anime stage playing ${currentScene.title}"
                        )

                        // Fullscreen button (48dp touch target)
                        IconButton(
                            onClick = { isFullscreen = true },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .testTag("player_fullscreen_button")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.55f),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.Fullscreen,
                                        contentDescription = stringResource(R.string.player_fullscreen),
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Scrubber + Timecode + Transport Bar
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = currentScene.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${formatTimecode(currentGlobalPos)} / ${formatTimecode(totalDuration)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = accents.cyan
                            )
                        }

                        Slider(
                            value = currentGlobalPos,
                            onValueChange = { seekToGlobalTime(it) },
                            valueRange = 0f..totalDuration,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("player_timeline_slider")
                        )

                        // Transport Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { viewModel.setTtsMuted(!settings.ttsMuted) },
                                modifier = Modifier.testTag("player_mute_button")
                            ) {
                                Icon(
                                    imageVector = if (settings.ttsMuted) Icons.AutoMirrored.Filled.VolumeOff
                                    else Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = stringResource(
                                        if (settings.ttsMuted) R.string.player_unmute else R.string.player_mute
                                    ),
                                    tint = if (settings.ttsMuted) MaterialTheme.colorScheme.onSurfaceVariant else accents.cyan,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            IconButton(
                                onClick = { jumpToScene(safeIdx - 1) },
                                enabled = safeIdx > 0,
                                modifier = Modifier.testTag("player_prev_button")
                            ) {
                                Icon(
                                    Icons.Default.SkipPrevious,
                                    contentDescription = stringResource(R.string.player_prev),
                                    modifier = Modifier.size(28.dp)
                                )
                            }

                            FilledIconButton(
                                onClick = { togglePlay() },
                                modifier = Modifier
                                    .size(56.dp)
                                    .testTag("player_play_pause_button"),
                                shape = CircleShape,
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = accents.vermilion,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = stringResource(
                                        if (isPlaying) R.string.player_pause else R.string.player_play
                                    ),
                                    modifier = Modifier.size(30.dp)
                                )
                            }

                            IconButton(
                                onClick = { jumpToScene(safeIdx + 1) },
                                enabled = safeIdx < scenes.lastIndex,
                                modifier = Modifier.testTag("player_next_button")
                            ) {
                                Icon(
                                    Icons.Default.SkipNext,
                                    contentDescription = stringResource(R.string.player_next),
                                    modifier = Modifier.size(28.dp)
                                )
                            }

                            IconButton(
                                onClick = { jumpToScene(safeIdx, autoPlay = true) },
                                modifier = Modifier.testTag("player_replay_button")
                            ) {
                                Icon(
                                    Icons.Default.Replay,
                                    contentDescription = stringResource(R.string.player_replay),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }

                // Quick Scene Jump Strip
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    itemsIndexed(scenes, key = { _, s -> s.id }) { idx, scene ->
                        val active = idx == safeIdx
                        FilterChip(
                            selected = active,
                            onClick = { jumpToScene(idx) },
                            label = {
                                Text(
                                    text = String.format(Locale.US, "%02d · %s", scene.sceneNumber, scene.title.take(18)),
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }

                // One-Tap MP4 Video Export Card
                ExportVideoCard(
                    resolution = exportConfig.resolution,
                    fps = exportConfig.fps,
                    includeDialogueAudio = exportConfig.includeDialogueAudio,
                    exportState = exportState,
                    onSelectResolution = viewModel::setExportResolution,
                    onSelectFps = viewModel::setExportFps,
                    onToggleDialogueAudio = viewModel::setExportDialogueAudio,
                    onExport = { triggerExport() },
                    onCancel = viewModel::cancelExport,
                    onOpen = { uriStr ->
                        runCatching {
                            context.startActivity(Mp4VideoExporter.createOpenVideoIntent(uriStr))
                        }.onFailure {
                            Toast.makeText(context, "No video player app found to open MP4.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onShare = { uriStr ->
                        runCatching {
                            context.startActivity(
                                Mp4VideoExporter.createShareVideoIntent(uriStr, project?.title ?: "AnimeScript 2D")
                            )
                        }.onFailure {
                            Toast.makeText(context, "Unable to open share sheet.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onReset = viewModel::resetExportState
                )

                Spacer(Modifier.height(14.dp))
            }
        }
    }

    // Fullscreen Theater Overlay Dialog
    if (isFullscreen && currentScene != null) {
        FullscreenStageDialog(
            scene = currentScene,
            sceneElapsed = sceneElapsed,
            globalElapsed = globalElapsed,
            isPlaying = isPlaying,
            viewModel = viewModel,
            assetVersion = assetVersion,
            canPrev = safeIdx > 0,
            canNext = safeIdx < scenes.lastIndex,
            onTogglePlay = { togglePlay() },
            onPrev = { jumpToScene(safeIdx - 1) },
            onNext = { jumpToScene(safeIdx + 1) },
            onExit = { isFullscreen = false }
        )
    }
}

@Composable
private fun FullscreenStageDialog(
    scene: AnimeScene,
    sceneElapsed: Float,
    globalElapsed: Float,
    isPlaying: Boolean,
    viewModel: AnimeStudioViewModel,
    assetVersion: Long,
    canPrev: Boolean,
    canNext: Boolean,
    onTogglePlay: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onExit: () -> Unit
) {
    var showControls by remember { mutableStateOf(true) }
    Dialog(
        onDismissRequest = onExit,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler { onExit() }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .clickable { showControls = !showControls },
            contentAlignment = Alignment.Center
        ) {
            val aspect = 16f / 9f
            val stageModifier = if (maxWidth / maxHeight > aspect) {
                Modifier.height(maxHeight).aspectRatio(aspect)
            } else {
                Modifier.fillMaxWidth().aspectRatio(aspect)
            }
            AnimeStageCanvas(
                renderer = viewModel.stageRenderer,
                assetManager = viewModel.assetManager,
                frameState = StageFrameState(
                    scene = scene,
                    sceneElapsedSec = sceneElapsed,
                    globalElapsedSec = globalElapsed,
                    isPlaying = isPlaying,
                    showDialogueBanner = true,
                    showSceneBadge = true
                ),
                assetVersion = assetVersion,
                modifier = stageModifier
            )

            AnimatedVisibility(
                visible = showControls,
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(12.dp)
                ) {
                    IconButton(
                        onClick = onExit,
                        modifier = Modifier.align(Alignment.TopEnd)
                    ) {
                        Icon(
                            Icons.Default.FullscreenExit,
                            contentDescription = stringResource(R.string.player_exit_fullscreen),
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .clip(RoundedCornerShape(32.dp))
                            .background(Color.Black.copy(alpha = 0.65f))
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onPrev, enabled = canPrev) {
                            Icon(Icons.Default.SkipPrevious, contentDescription = stringResource(R.string.player_prev), tint = Color.White)
                        }
                        IconButton(onClick = onTogglePlay) {
                            Icon(
                                if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = stringResource(if (isPlaying) R.string.player_pause else R.string.player_play),
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        IconButton(onClick = onNext, enabled = canNext) {
                            Icon(Icons.Default.SkipNext, contentDescription = stringResource(R.string.player_next), tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExportVideoCard(
    resolution: ExportResolution,
    fps: Int,
    includeDialogueAudio: Boolean,
    exportState: ExportState,
    onSelectResolution: (ExportResolution) -> Unit,
    onSelectFps: (Int) -> Unit,
    onToggleDialogueAudio: (Boolean) -> Unit,
    onExport: () -> Unit,
    onCancel: () -> Unit,
    onOpen: (String) -> Unit,
    onShare: (String) -> Unit,
    onReset: () -> Unit
) {
    val accents = LocalShonenAccents.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ShonenSectionHeader(
                title = stringResource(R.string.export_title),
                subtitle = "MediaCodec H.264 · Movies/AnimeScript2D/",
                accentColor = accents.emerald
            )
            Text(
                text = stringResource(R.string.export_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Resolution & FPS selectors
            val isExporting = exportState is ExportState.Exporting
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExportResolution.entries.forEach { res ->
                    FilterChip(
                        selected = resolution == res,
                        onClick = { onSelectResolution(res) },
                        enabled = !isExporting,
                        label = { Text(res.label) }
                    )
                }
                Spacer(Modifier.width(4.dp))
                listOf(24, 30).forEach { rate ->
                    FilterChip(
                        selected = fps == rate,
                        onClick = { onSelectFps(rate) },
                        enabled = !isExporting,
                        label = { Text("${rate}fps") }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Include spoken dialogue", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Uses the system speech engine to synthesize scene dialogue (some engines may process text online). No music or ambience is added.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = includeDialogueAudio,
                    onCheckedChange = onToggleDialogueAudio,
                    enabled = !isExporting,
                    modifier = Modifier
                        .testTag("export_dialogue_audio_switch")
                        .semantics {
                            contentDescription = "Include synthesized spoken dialogue in the exported MP4"
                            stateDescription = if (includeDialogueAudio) "On" else "Off"
                        }
                )
            }

            when (exportState) {
                is ExportState.Idle -> {
                    Button(
                        onClick = onExport,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("export_video_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accents.emerald,
                            contentColor = Color.Black
                        ),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(Icons.Default.VideoFile, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${stringResource(R.string.export_cta)} (${resolution.label})",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
                is ExportState.Exporting -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = exportState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = accents.emerald,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = onCancel,
                                modifier = Modifier.testTag("cancel_export_button")
                            ) {
                                Text(stringResource(R.string.studio_cancel))
                            }
                        }
                        LinearProgressIndicator(
                            progress = { exportState.progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = accents.emerald
                        )
                    }
                }
                is ExportState.Success -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = accents.emerald.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, accents.emerald.copy(alpha = 0.65f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = accents.emerald, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Export Complete · ${formatFileSize(exportState.fileSizeBytes)}",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = exportState.displayPath,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onOpen(exportState.uriString) },
                                    modifier = Modifier.testTag("open_exported_video_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.export_open))
                                }
                                FilledTonalButton(
                                    onClick = { onShare(exportState.uriString) },
                                    modifier = Modifier.testTag("share_exported_video_button")
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.export_share))
                                }
                                TextButton(onClick = onReset) {
                                    Text(stringResource(R.string.export_again))
                                }
                            }
                        }
                    }
                }
                is ExportState.Error -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = exportState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                            OutlinedButton(onClick = onExport) {
                                Text(stringResource(R.string.studio_retry))
                            }
                        }
                    }
                }
            }
        }
    }
}
