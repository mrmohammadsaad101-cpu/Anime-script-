package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.engine.StageFrameState
import com.example.model.AnimeScene
import com.example.ui.AnimeStudioViewModel
import com.example.ui.components.AnimeStageCanvas
import com.example.ui.components.BackgroundThumbnailCanvas
import com.example.ui.components.StudioEmptyState
import com.example.ui.components.StudioTagPill
import com.example.ui.components.formatDurationShort
import com.example.ui.components.parseAccentColor
import com.example.ui.theme.LocalShonenAccents
import java.util.Locale

@Composable
fun ScenesScreen(
    viewModel: AnimeStudioViewModel,
    onPlayFromScene: (Int) -> Unit,
    contentPadding: PaddingValues
) {
    val project by viewModel.activeProject.collectAsStateWithLifecycle()
    val selectedIndex by viewModel.selectedSceneIndex.collectAsStateWithLifecycle()
    val assetVersion by viewModel.assetVersion.collectAsStateWithLifecycle()
    val characters by viewModel.characterStatuses.collectAsStateWithLifecycle()
    val backgrounds by viewModel.backgroundStatuses.collectAsStateWithLifecycle()
    val canUndoScenes by viewModel.canUndoScenes.collectAsStateWithLifecycle()
    val canRedoScenes by viewModel.canRedoScenes.collectAsStateWithLifecycle()
    val accents = LocalShonenAccents.current

    val scenes = project?.scenes.orEmpty()
    val safeSelectedIdx = selectedIndex.coerceIn(0, (scenes.size - 1).coerceAtLeast(0))
    val previewScene = scenes.getOrNull(safeSelectedIdx)

    var editingScene by remember { mutableStateOf<AnimeScene?>(null) }
    var showRenameDialog by remember { mutableStateOf(false) }

    // Gentle live idle animation clock for the top stage preview
    var previewTime by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(previewScene?.id) {
        if (previewScene == null) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNs != 0L) {
                    val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    previewTime += dt
                }
                lastNs = now
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Episode Title & Quick Actions
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .clickable { showRenameDialog = true }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = project?.title ?: "Untitled Episode",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${scenes.size} scenes · ${formatDurationShort(project?.totalDurationSec ?: 0f)} · Tap title to rename",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "Rename episode",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = viewModel::addScene,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_scene_button"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.scenes_add))
                    }
                    if (scenes.isNotEmpty()) {
                        Button(
                            onClick = { onPlayFromScene(0) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("scenes_play_all_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accents.vermilion,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.scenes_play_all))
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = viewModel::undoSceneChange,
                        enabled = canUndoScenes,
                        modifier = Modifier.testTag("undo_scene_change")
                    ) { Text("Undo") }
                    TextButton(
                        onClick = viewModel::redoSceneChange,
                        enabled = canRedoScenes,
                        modifier = Modifier.testTag("redo_scene_change")
                    ) { Text("Redo") }
                    Text(
                        "Scene edits autosave · Undo/redo lasts for this session.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (scenes.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    StudioEmptyState(
                        icon = Icons.Default.MovieCreation,
                        title = stringResource(R.string.scenes_empty_title),
                        body = stringResource(R.string.scenes_empty_body),
                        actionLabel = stringResource(R.string.scenes_add),
                        onAction = viewModel::addScene
                    )
                }
            } else {
                // Live Compact Preview Stage for the Selected Scene
                if (previewScene != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.5.dp, accents.vermilion.copy(alpha = 0.7f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                        ) {
                            AnimeStageCanvas(
                                renderer = viewModel.stageRenderer,
                                assetManager = viewModel.assetManager,
                                frameState = StageFrameState(
                                    scene = previewScene,
                                    sceneElapsedSec = 0f,
                                    globalElapsedSec = previewTime,
                                    isPlaying = false,
                                    showDialogueBanner = true,
                                    showSceneBadge = true,
                                    previewStaticMouth = true
                                ),
                                assetVersion = assetVersion,
                                modifier = Modifier.fillMaxSize(),
                                contentDesc = "Live preview of scene ${previewScene.sceneNumber}"
                            )
                            Surface(
                                onClick = { editingScene = previewScene },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .testTag("preview_edit_scene_button"),
                                shape = RoundedCornerShape(8.dp),
                                color = Color.Black.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = stringResource(R.string.scenes_edit),
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Edit SC %02d".format(Locale.US, previewScene.sceneNumber),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                // Reorderable Scene Timeline List
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    itemsIndexed(scenes, key = { _, s -> s.id }) { index, scene ->
                        val isSelected = index == safeSelectedIdx
                        val bgName = backgrounds.firstOrNull { it.definition.id == scene.backgroundId }
                            ?.definition?.displayName ?: scene.backgroundId
                        SceneTimelineCard(
                            scene = scene,
                            bgName = bgName,
                            isSelected = isSelected,
                            canMoveUp = index > 0,
                            canMoveDown = index < scenes.lastIndex,
                            viewModel = viewModel,
                            assetVersion = assetVersion,
                            characterLookup = { id -> characters.firstOrNull { it.definition.id == id }?.definition },
                            onSelect = { viewModel.selectScene(index) },
                            onEdit = {
                                viewModel.selectScene(index)
                                editingScene = scene
                            },
                            onPlay = { onPlayFromScene(index) },
                            onMoveUp = { viewModel.moveScene(index, -1) },
                            onMoveDown = { viewModel.moveScene(index, 1) },
                            onDuplicate = { viewModel.duplicateScene(index) },
                            onDelete = { viewModel.deleteScene(scene.id) }
                        )
                    }
                }
            }
        }
    }

    val toEdit = editingScene
    if (toEdit != null) {
        SceneEditorSheet(
            scene = toEdit,
            characters = characters.map { it.definition },
            backgrounds = backgrounds.map { it.definition },
            viewModel = viewModel,
            assetVersion = assetVersion,
            onDismiss = { editingScene = null },
            onSave = { updated ->
                viewModel.updateScene(updated)
                editingScene = null
            }
        )
    }

    if (showRenameDialog && project != null) {
        var titleDraft by remember(project?.title) { mutableStateOf(project?.title.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text(stringResource(R.string.scenes_episode_title)) },
            text = {
                OutlinedTextField(
                    value = titleDraft,
                    onValueChange = { titleDraft = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.renameActiveProject(titleDraft)
                        showRenameDialog = false
                    }
                ) {
                    Text(stringResource(R.string.scenes_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text(stringResource(R.string.studio_cancel))
                }
            }
        )
    }
}

@Composable
private fun SceneTimelineCard(
    scene: AnimeScene,
    bgName: String,
    isSelected: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    viewModel: AnimeStudioViewModel,
    assetVersion: Long,
    characterLookup: (String) -> com.example.model.CharacterDefinition?,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onPlay: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val accents = LocalShonenAccents.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("scene_card_${scene.sceneNumber}")
            .clickable(onClick = onSelect),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.surfaceVariant
            else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) accents.vermilion else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                // Mini Background Thumbnail + Scene Number Pill
                Box(
                    modifier = Modifier
                        .width(96.dp)
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(8.dp))
                ) {
                    BackgroundThumbnailCanvas(
                        renderer = viewModel.stageRenderer,
                        assetManager = viewModel.assetManager,
                        backgroundId = scene.backgroundId,
                        assetVersion = assetVersion,
                        modifier = Modifier.fillMaxSize(),
                        contentDesc = bgName
                    )
                    StudioTagPill(
                        text = String.format(Locale.US, "%02d", scene.sceneNumber),
                        containerColor = if (isSelected) accents.vermilion else Color.Black.copy(alpha = 0.8f),
                        contentColor = Color.White,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(4.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = scene.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioTagPill(
                            text = formatDurationShort(scene.clampedDuration()),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                        StudioTagPill(
                            text = scene.cameraMotion.label,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            icon = Icons.Default.Videocam
                        )
                        if (scene.speedLines) {
                            StudioTagPill(
                                text = "FX",
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                icon = Icons.Default.Bolt
                            )
                        }
                    }

                    // Dialogue preview lines
                    val speakingChars = scene.characters.filter { it.dialogueLine.isNotBlank() }
                    if (speakingChars.isEmpty()) {
                        Text(
                            text = "$bgName · ${scene.characters.size} character(s) · Visual beat",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        speakingChars.take(2).forEach { ch ->
                            val def = characterLookup(ch.characterId)
                            val dotColor = parseAccentColor(def?.accentHex ?: "#FF3B4E", accents.vermilion)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                                Text(
                                    text = "${def?.displayName ?: ch.characterId}: \"${ch.dialogueLine}\"",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Action Bar (All 48dp default M3 IconButton touch targets!)
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.6f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row {
                        IconButton(onClick = onPlay, modifier = Modifier.testTag("scene_play_${scene.sceneNumber}")) {
                            Icon(
                                Icons.Default.PlayArrow,
                                contentDescription = stringResource(R.string.scenes_preview),
                                tint = accents.cyan,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        IconButton(onClick = onEdit, modifier = Modifier.testTag("scene_edit_${scene.sceneNumber}")) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = stringResource(R.string.scenes_edit),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Row {
                        IconButton(onClick = onDuplicate, modifier = Modifier.testTag("scene_duplicate_${scene.sceneNumber}")) {
                            Icon(
                                Icons.Default.ContentCopy,
                                contentDescription = "Duplicate scene",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(onClick = onMoveUp, enabled = canMoveUp) {
                            Icon(
                                Icons.Default.ArrowUpward,
                                contentDescription = stringResource(R.string.scenes_move_up),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(onClick = onMoveDown, enabled = canMoveDown) {
                            Icon(
                                Icons.Default.ArrowDownward,
                                contentDescription = stringResource(R.string.scenes_move_down),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.testTag("scene_delete_${scene.sceneNumber}")) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = stringResource(R.string.scenes_delete),
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
