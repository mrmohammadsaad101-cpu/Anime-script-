package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.StageFrameState
import com.example.model.AnimeScene
import com.example.model.BackgroundDefinition
import com.example.model.CameraMotion
import com.example.model.CharacterAction
import com.example.model.CharacterDefinition
import com.example.model.CharacterExpression
import com.example.model.SceneCharacter
import com.example.model.StagePosition
import com.example.model.StarterCatalog
import com.example.ui.AnimeStudioViewModel
import com.example.ui.components.AnimeStageCanvas
import com.example.ui.components.BackgroundThumbnailCanvas
import com.example.ui.components.CharacterPortraitCanvas
import com.example.ui.components.ShonenSectionHeader
import com.example.ui.components.formatDurationShort
import com.example.ui.components.parseAccentColor
import com.example.ui.theme.LocalShonenAccents
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SceneEditorSheet(
    scene: AnimeScene,
    characters: List<CharacterDefinition>,
    backgrounds: List<BackgroundDefinition>,
    viewModel: AnimeStudioViewModel,
    assetVersion: Long,
    onDismiss: () -> Unit,
    onSave: (AnimeScene) -> Unit
) {
    val accents = LocalShonenAccents.current
    var title by remember(scene.id) { mutableStateOf(scene.title) }
    var duration by remember(scene.id) { mutableFloatStateOf(scene.clampedDuration()) }
    var backgroundId by remember(scene.id) { mutableStateOf(scene.backgroundId) }
    var cameraMotion by remember(scene.id) { mutableStateOf(scene.cameraMotion) }
    var speedLines by remember(scene.id) { mutableStateOf(scene.speedLines) }
    var cast by remember(scene.id) { mutableStateOf(scene.characters) }

    var bgCategoryFilter by remember(scene.id) { mutableStateOf("All") }
    var showBgPickerDialog by remember { mutableStateOf(false) }
    var charPickerSlotIndex by remember { mutableStateOf<Int?>(null) }

    val bgCategories = remember(backgrounds) {
        (StarterCatalog.backgroundCategories + backgrounds.map { it.category }).distinct()
    }
    val filteredBackgrounds = remember(backgrounds, bgCategoryFilter) {
        if (bgCategoryFilter == "All") backgrounds
        else backgrounds.filter { it.category.equals(bgCategoryFilter, ignoreCase = true) }
    }

    val draftScene = scene.copy(
        title = title.ifBlank { "Scene ${scene.sceneNumber}" },
        durationSec = duration,
        backgroundId = backgroundId,
        cameraMotion = cameraMotion,
        speedLines = speedLines,
        characters = cast
    )

    ModalBottomSheet(
        onDismissRequest = { onSave(draftScene) },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${stringResource(R.string.scenes_edit_title)} %02d".format(Locale.US, scene.sceneNumber),
                    style = MaterialTheme.typography.titleLarge
                )
                Button(
                    onClick = { onSave(draftScene) },
                    modifier = Modifier.testTag("scene_editor_done_button")
                ) {
                    Text(stringResource(R.string.scenes_save))
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Live Mini Preview
                AnimeStageCanvas(
                    renderer = viewModel.stageRenderer,
                    assetManager = viewModel.assetManager,
                    frameState = StageFrameState(
                        scene = draftScene,
                        sceneElapsedSec = 0f,
                        globalElapsedSec = 0.6f,
                        isPlaying = false,
                        showDialogueBanner = true,
                        showSceneBadge = false,
                        previewStaticMouth = true
                    ),
                    assetVersion = assetVersion,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(MaterialTheme.shapes.medium),
                    contentDesc = "Live editor scene preview"
                )

                // Scene Title
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.scenes_scene_title)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_scene_title_input")
                )

                // Duration Slider
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.scenes_duration),
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = formatDurationShort(duration),
                            style = MaterialTheme.typography.labelSmall,
                            color = accents.cyan
                        )
                    }
                    Slider(
                        value = duration,
                        onValueChange = { duration = (it * 2f).roundToInt() / 2f },
                        valueRange = 2.0f..12.0f
                    )
                }

                // Background Visual Picker with Category Filter & Browse All Dialog
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShonenSectionHeader(
                        title = stringResource(R.string.scenes_background),
                        accentColor = accents.cyan,
                        trailing = {
                            TextButton(
                                onClick = { showBgPickerDialog = true },
                                modifier = Modifier.testTag("editor_browse_backgrounds")
                            ) {
                                Icon(Icons.Default.GridView, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.assets_browse_all))
                            }
                        }
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(bgCategories, key = { it }) { cat ->
                            FilterChip(
                                selected = bgCategoryFilter == cat,
                                onClick = { bgCategoryFilter = cat },
                                label = { Text(cat, maxLines = 1) }
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(filteredBackgrounds, key = { it.id }) { bg ->
                            val selected = bg.id == backgroundId
                            Column(
                                modifier = Modifier
                                    .width(124.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { backgroundId = bg.id },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(
                                        if (selected) 2.5.dp else 1.dp,
                                        if (selected) accents.vermilion else MaterialTheme.colorScheme.outlineVariant
                                    )
                                ) {
                                    BackgroundThumbnailCanvas(
                                        renderer = viewModel.stageRenderer,
                                        assetManager = viewModel.assetManager,
                                        backgroundId = bg.id,
                                        assetVersion = assetVersion,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(16f / 9f),
                                        contentDesc = bg.displayName
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = bg.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) accents.vermilion else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Camera Motion Picker
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShonenSectionHeader(
                        title = stringResource(R.string.scenes_camera_motion),
                        accentColor = accents.gold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CameraMotion.entries.forEach { motion ->
                            FilterChip(
                                selected = cameraMotion == motion,
                                onClick = { cameraMotion = motion },
                                label = { Text(motion.label) }
                            )
                        }
                    }
                }

                // Action Speed Lines Switch
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Bolt,
                                contentDescription = null,
                                tint = accents.gold,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.scenes_speed_lines),
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        Switch(
                            checked = speedLines,
                            onCheckedChange = { speedLines = it },
                            modifier = Modifier.testTag("editor_speed_lines_switch")
                        )
                    }
                }

                // Cast & Dialogue Section
                ShonenSectionHeader(
                    title = stringResource(R.string.scenes_characters),
                    accentColor = accents.vermilion,
                    trailing = {
                        if (cast.size < 3) {
                            FilledTonalButton(
                                onClick = {
                                    val usedPos = cast.map { it.position }.toSet()
                                    val nextPos = StagePosition.entries.firstOrNull { it !in usedPos } ?: StagePosition.CENTER
                                    val usedIds = cast.map { it.characterId }.toSet()
                                    val nextChar = characters.firstOrNull { it.id !in usedIds } ?: characters.firstOrNull()
                                    cast = cast + SceneCharacter(
                                        characterId = nextChar?.id ?: StarterCatalog.CHAR_REN,
                                        position = nextPos,
                                        expression = CharacterExpression.NEUTRAL,
                                        action = CharacterAction.IDLE,
                                        dialogueLine = ""
                                    )
                                }
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.scenes_add_character))
                            }
                        }
                    }
                )

                cast.forEachIndexed { idx, entry ->
                    CharacterSlotEditorCard(
                        index = idx,
                        entry = entry,
                        allCharacters = characters,
                        viewModel = viewModel,
                        assetVersion = assetVersion,
                        canRemove = cast.size > 1,
                        onOpenPicker = { charPickerSlotIndex = idx },
                        onChange = { updated ->
                            cast = cast.mapIndexed { i, item -> if (i == idx) updated else item }
                        },
                        onRemove = {
                            cast = cast.filterIndexed { i, _ -> i != idx }
                        }
                    )
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showBgPickerDialog) {
        BackgroundPickerDialog(
            backgrounds = backgrounds,
            selectedBackgroundId = backgroundId,
            viewModel = viewModel,
            assetVersion = assetVersion,
            onSelect = { chosen ->
                backgroundId = chosen
                showBgPickerDialog = false
            },
            onDismiss = { showBgPickerDialog = false }
        )
    }

    val activeSlot = charPickerSlotIndex
    if (activeSlot != null && activeSlot in cast.indices) {
        CharacterPickerDialog(
            characters = characters,
            selectedCharacterId = cast[activeSlot].characterId,
            viewModel = viewModel,
            assetVersion = assetVersion,
            onSelect = { chosen ->
                cast = cast.mapIndexed { i, item ->
                    if (i == activeSlot) item.copy(characterId = chosen) else item
                }
                charPickerSlotIndex = null
            },
            onDismiss = { charPickerSlotIndex = null }
        )
    }
}

@Composable
private fun CharacterSlotEditorCard(
    index: Int,
    entry: SceneCharacter,
    allCharacters: List<CharacterDefinition>,
    viewModel: AnimeStudioViewModel,
    assetVersion: Long,
    canRemove: Boolean,
    onOpenPicker: () -> Unit,
    onChange: (SceneCharacter) -> Unit,
    onRemove: () -> Unit
) {
    val accents = LocalShonenAccents.current
    val currentDef = remember(allCharacters, entry.characterId) {
        allCharacters.firstOrNull { it.id == entry.characterId }
            ?: StarterCatalog.defaultCharacters.first()
    }
    val accentDot = parseAccentColor(currentDef.accentHex, accents.vermilion)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Character ${index + 1}",
                    style = MaterialTheme.typography.titleSmall
                )
                if (canRemove) {
                    IconButton(onClick = onRemove) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = stringResource(R.string.scenes_remove_character),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Current Character Selector Card (opens searchable picker dialog)
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .clickable(onClick = onOpenPicker)
                    .testTag("editor_change_char_$index")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CharacterPortraitCanvas(
                        renderer = viewModel.stageRenderer,
                        assetManager = viewModel.assetManager,
                        characterId = currentDef.id,
                        accentHex = currentDef.accentHex,
                        assetVersion = assetVersion,
                        widthPx = 144,
                        heightPx = 144,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp)),
                        contentDesc = currentDef.displayName
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(accentDot)
                            )
                            Text(
                                text = currentDef.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "${currentDef.archetype} · ${currentDef.role}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Default.SwapHoriz,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.assets_change),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            // Position
            Text(
                text = "Position",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StagePosition.entries.forEach { pos ->
                    FilterChip(
                        selected = entry.position == pos,
                        onClick = { onChange(entry.copy(position = pos)) },
                        label = { Text(pos.label) }
                    )
                }
            }

            // Expression
            Text(
                text = "Expression",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CharacterExpression.entries.forEach { expr ->
                    FilterChip(
                        selected = entry.expression == expr,
                        onClick = { onChange(entry.copy(expression = expr)) },
                        label = { Text(expr.label) }
                    )
                }
            }

            // Action
            Text(
                text = "Action",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CharacterAction.entries.forEach { act ->
                    FilterChip(
                        selected = entry.action == act,
                        onClick = { onChange(entry.copy(action = act)) },
                        label = { Text(act.label) }
                    )
                }
            }

            // Dialogue Line
            OutlinedTextField(
                value = entry.dialogueLine,
                onValueChange = { onChange(entry.copy(dialogueLine = it)) },
                label = { Text(stringResource(R.string.scenes_dialogue_label)) },
                placeholder = { Text("Leave blank if this character is only reacting/listening") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
