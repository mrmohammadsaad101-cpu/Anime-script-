package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.importdoc.TextChunker
import com.example.engine.StageFrameState
import com.example.model.AnimeProject
import com.example.model.GenerationState
import com.example.ui.AnimeStudioViewModel
import com.example.ui.components.AnimeStageCanvas
import com.example.ui.components.ShonenSectionHeader
import com.example.ui.components.StudioTagPill
import com.example.ui.components.formatDurationShort
import com.example.ui.theme.LocalShonenAccents

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioScreen(
    viewModel: AnimeStudioViewModel,
    onNavigateToScenes: () -> Unit,
    onNavigateToPlayer: () -> Unit,
    onNavigateToSettings: () -> Unit,
    contentPadding: PaddingValues
) {
    val activeProject by viewModel.activeProject.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val sourceText by viewModel.sourceTextDraft.collectAsStateWithLifecycle()
    val sourceFileName by viewModel.sourceFileNameDraft.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isExtracting by viewModel.isExtractingDoc.collectAsStateWithLifecycle()
    val generationState by viewModel.generationState.collectAsStateWithLifecycle()
    val assetVersion by viewModel.assetVersion.collectAsStateWithLifecycle()

    val clipboard = LocalClipboardManager.current
    val accents = LocalShonenAccents.current
    var showProjectsSheet by remember { mutableStateOf(false) }

    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importDocument(uri)
    }

    val chunkEstimate = remember(sourceText) {
        TextChunker.estimateChunkCount(sourceText)
    }
    val isGenerating = generationState is GenerationState.Generating

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Studio Brand Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "ANIMESCRIPT",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.width(6.dp))
                        StudioTagPill(
                            text = "2D",
                            containerColor = accents.vermilion,
                            contentColor = Color.White
                        )
                    }
                    Text(
                        text = stringResource(R.string.app_tagline),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showProjectsSheet = true },
                        modifier = Modifier.testTag("open_projects_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.FolderOpen,
                            contentDescription = stringResource(R.string.studio_projects_cd),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    IconButton(
                        onClick = onNavigateToSettings,
                        modifier = Modifier.testTag("studio_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = stringResource(R.string.studio_open_settings),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            // Hero Preview Card (Active Episode or Rooftop Showcase)
            EpisodeHeroCard(
                project = activeProject,
                viewModel = viewModel,
                assetVersion = assetVersion,
                onWatch = onNavigateToPlayer,
                onEdit = onNavigateToScenes,
                onLoadSample = viewModel::loadSampleAnimeScript
            )

            // API Key & Active Model Quick Status Strip
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("api_status_banner")
                    .clickable(onClick = onNavigateToSettings),
                shape = MaterialTheme.shapes.medium,
                color = if (settings.hasApiKey) {
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                },
                border = BorderStroke(
                    1.dp,
                    if (settings.hasApiKey) accents.cyan.copy(alpha = 0.45f)
                    else accents.gold.copy(alpha = 0.55f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Key,
                            contentDescription = null,
                            tint = if (settings.hasApiKey) accents.cyan else accents.gold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (settings.hasApiKey) {
                                    "Gemini Ready · ${settings.selectedModelId}"
                                } else {
                                    "No Gemini API Key Set"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (settings.hasApiKey) {
                                    "Encrypted key saved · Tap to switch model"
                                } else {
                                    "Tap to add your key in Settings, or use Sample Script offline"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Source & Document Input Section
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
                        title = stringResource(R.string.studio_source_title),
                        subtitle = stringResource(R.string.studio_supported_formats),
                        accentColor = accents.cyan
                    )

                    // Quick Import / Paste / Sample / Clear Toolbar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                docPickerLauncher.launch(
                                    arrayOf(
                                        "text/plain",
                                        "application/pdf",
                                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                                    )
                                )
                            },
                            enabled = !isExtracting && !isGenerating,
                            modifier = Modifier.testTag("import_file_button")
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.studio_import_file))
                        }
                        OutlinedButton(
                            onClick = {
                                val pasted = clipboard.getText()?.text
                                if (!pasted.isNullOrBlank()) {
                                    viewModel.updateSourceText(pasted)
                                }
                            },
                            enabled = !isGenerating,
                            modifier = Modifier.testTag("paste_text_button")
                        ) {
                            Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.studio_paste))
                        }
                        OutlinedButton(
                            onClick = viewModel::loadSampleAnimeScript,
                            enabled = !isGenerating,
                            border = BorderStroke(1.dp, accents.gold.copy(alpha = 0.65f)),
                            modifier = Modifier.testTag("sample_script_button")
                        ) {
                            Icon(
                                Icons.Default.Bolt,
                                contentDescription = null,
                                tint = accents.gold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.studio_sample))
                        }
                        if (sourceText.isNotBlank()) {
                            TextButton(
                                onClick = viewModel::clearSourceText,
                                enabled = !isGenerating,
                                modifier = Modifier.testTag("clear_text_button")
                            ) {
                                Text(stringResource(R.string.studio_clear))
                            }
                        }
                    }

                    AnimatedVisibility(visible = isExtracting) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = stringResource(R.string.studio_extracting_file),
                                style = MaterialTheme.typography.bodySmall,
                                color = accents.cyan
                            )
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(4.dp)),
                                color = accents.cyan
                            )
                        }
                    }

                    if (!sourceFileName.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StudioTagPill(
                                text = sourceFileName.orEmpty(),
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                icon = Icons.Default.Description,
                                borderColor = MaterialTheme.colorScheme.outline
                            )
                        }
                    }

                    OutlinedTextField(
                        value = sourceText,
                        onValueChange = viewModel::updateSourceText,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 160.dp, max = 300.dp)
                            .testTag("source_text_input"),
                        enabled = !isGenerating,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.studio_source_hint),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        shape = MaterialTheme.shapes.medium,
                        textStyle = MaterialTheme.typography.bodyMedium
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (sourceText.isBlank()) "0 chars"
                            else "${sourceText.length} chars · ~$chunkEstimate ${if (chunkEstimate == 1) "chunk" else "chunks"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (chunkEstimate > settings.maxChunksPerRun) {
                            Text(
                                text = "Will process first ${settings.maxChunksPerRun} chunks (change in Settings)",
                                style = MaterialTheme.typography.labelSmall,
                                color = accents.gold
                            )
                        }
                    }

                    // Primary Generate CTA
                    if (isGenerating) {
                        val gen = generationState as GenerationState.Generating
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, accents.vermilion.copy(alpha = 0.6f))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = gen.statusMessage,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = viewModel::cancelGeneration,
                                        modifier = Modifier.testTag("cancel_generation_button")
                                    ) {
                                        Text(stringResource(R.string.studio_cancel))
                                    }
                                }
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = accents.vermilion
                                )
                            }
                        }
                    } else {
                        Button(
                            onClick = { viewModel.generateScenes(onSuccessNavigate = onNavigateToScenes) },
                            enabled = sourceText.isNotBlank() && !isExtracting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("generate_scenes_button"),
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accents.vermilion,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.studio_generate_cta),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    // Actionable Error Feedback
                    val err = generationState as? GenerationState.Error
                    AnimatedVisibility(visible = err != null) {
                        if (err != null) {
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
                                        Icon(
                                            Icons.Default.ErrorOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = err.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = viewModel::dismissGenerationState) {
                                            Icon(
                                                Icons.Default.Close,
                                                contentDescription = "Dismiss error",
                                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = err.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (err.isKeyError || err.isRateLimit) {
                                            FilledTonalButton(onClick = onNavigateToSettings) {
                                                Text(stringResource(R.string.studio_open_settings))
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = { viewModel.generateScenes(onSuccessNavigate = onNavigateToScenes) }
                                        ) {
                                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(stringResource(R.string.studio_retry))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }

    if (showProjectsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showProjectsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            ProjectsSheetContent(
                projects = projects,
                activeProjectId = activeProject?.id,
                onCreateNew = {
                    viewModel.createNewProject("Episode ${projects.size + 1}")
                    showProjectsSheet = false
                },
                onSelect = {
                    viewModel.selectProject(it)
                    showProjectsSheet = false
                },
                onDelete = { viewModel.deleteProject(it) }
            )
        }
    }
}

@Composable
private fun EpisodeHeroCard(
    project: AnimeProject?,
    viewModel: AnimeStudioViewModel,
    assetVersion: Long,
    onWatch: () -> Unit,
    onEdit: () -> Unit,
    onLoadSample: () -> Unit
) {
    val accents = LocalShonenAccents.current
    val firstScene = project?.scenes?.firstOrNull()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        ) {
            if (firstScene != null) {
                AnimeStageCanvas(
                    renderer = viewModel.stageRenderer,
                    assetManager = viewModel.assetManager,
                    frameState = StageFrameState(
                        scene = firstScene,
                        sceneElapsedSec = 0f,
                        globalElapsedSec = 0.8f,
                        isPlaying = false,
                        showDialogueBanner = false,
                        showSceneBadge = false
                    ),
                    assetVersion = assetVersion,
                    modifier = Modifier.fillMaxSize(),
                    contentDesc = "Preview of ${project.title}"
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.img_bg_rooftop_sunset_1797527416463),
                    contentDescription = "Shonen anime rooftop sunset stage",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Dramatic gradient scrim for crisp broadcast-style readability
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.25f),
                                Color.Black.copy(alpha = 0.15f),
                                Color.Black.copy(alpha = 0.86f)
                            )
                        )
                    )
            )

            // Top badge
            if (firstScene != null && project != null) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StudioTagPill(
                        text = "${project.scenes.size} SCENES",
                        containerColor = accents.vermilion,
                        contentColor = Color.White
                    )
                    StudioTagPill(
                        text = formatDurationShort(project.totalDurationSec),
                        containerColor = Color.Black.copy(alpha = 0.72f),
                        contentColor = Color.White,
                        borderColor = Color.White.copy(alpha = 0.3f)
                    )
                }
            }

            // Bottom title & instant actions
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (firstScene != null && project != null) project.title
                    else "Direct Shonen Anime From Any Text",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (firstScene != null) {
                        Button(
                            onClick = onWatch,
                            modifier = Modifier.testTag("hero_watch_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accents.vermilion,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.studio_open_player))
                        }
                        FilledTonalButton(
                            onClick = onEdit,
                            modifier = Modifier.testTag("hero_edit_button"),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.studio_open_scenes))
                        }
                    } else {
                        Button(
                            onClick = onLoadSample,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accents.gold,
                                contentColor = Color.Black
                            )
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.studio_sample))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProjectsSheetContent(
    projects: List<AnimeProject>,
    activeProjectId: String?,
    onCreateNew: () -> Unit,
    onSelect: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    val accents = LocalShonenAccents.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.studio_saved_projects),
                style = MaterialTheme.typography.titleLarge
            )
            FilledTonalButton(onClick = onCreateNew) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.studio_new_project))
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(projects, key = { it.id }) { proj ->
                val isSelected = proj.id == activeProjectId
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(proj.id) },
                    shape = MaterialTheme.shapes.medium,
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        if (isSelected) 1.5.dp else 1.dp,
                        if (isSelected) accents.vermilion else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Outlined.Movie,
                            contentDescription = null,
                            tint = if (isSelected) accents.vermilion else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = proj.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${proj.scenes.size} scenes · ${formatDurationShort(proj.totalDurationSec)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (projects.size > 1) {
                            IconButton(onClick = { onDelete(proj.id) }) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Delete ${proj.title}",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
