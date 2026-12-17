package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.AssetKind
import com.example.model.AssetSource
import com.example.model.BackgroundAssetStatus
import com.example.model.CharacterAssetStatus
import com.example.model.StarterCatalog
import com.example.ui.AnimeStudioViewModel
import com.example.ui.components.BackgroundThumbnailCanvas
import com.example.ui.components.CharacterPortraitCanvas
import com.example.ui.components.ShonenSectionHeader
import com.example.ui.components.StudioEmptyState
import com.example.ui.components.StudioTagPill
import com.example.ui.components.parseAccentColor
import com.example.ui.theme.LocalShonenAccents

private data class PickTarget(
    val kind: AssetKind,
    val id: String,
    val displayName: String,
    val accentHex: String? = null,
    val isCustomSlot: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetsScreen(
    viewModel: AnimeStudioViewModel,
    contentPadding: PaddingValues
) {
    val characterStatuses by viewModel.characterStatuses.collectAsStateWithLifecycle()
    val backgroundStatuses by viewModel.backgroundStatuses.collectAsStateWithLifecycle()
    val assetVersion by viewModel.assetVersion.collectAsStateWithLifecycle()
    val cacheStats by viewModel.cacheStats.collectAsStateWithLifecycle()
    val manifest = viewModel.packManifest
    val accents = LocalShonenAccents.current

    var selectedTab by remember { mutableIntStateOf(0) }
    var charQuery by remember { mutableStateOf("") }
    var selectedArchetype by remember { mutableStateOf("All") }
    var bgQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var pendingTarget by remember { mutableStateOf<PickTarget?>(null) }
    var showAddSlotDialog by remember { mutableStateOf(false) }

    val archetypes = remember(characterStatuses) {
        (StarterCatalog.characterArchetypes + characterStatuses.map { it.definition.archetype }).distinct()
    }
    val categories = remember(backgroundStatuses) {
        (StarterCatalog.backgroundCategories + backgroundStatuses.map { it.definition.category }).distinct()
    }
    val filteredCharacters = remember(characterStatuses, charQuery, selectedArchetype) {
        characterStatuses.filter { st ->
            (selectedArchetype == "All" || st.definition.archetype.equals(selectedArchetype, ignoreCase = true)) &&
                st.definition.matchesQuery(charQuery)
        }
    }
    val filteredBackgrounds = remember(backgroundStatuses, bgQuery, selectedCategory) {
        backgroundStatuses.filter { st ->
            (selectedCategory == "All" || st.definition.category.equals(selectedCategory, ignoreCase = true)) &&
                st.definition.matchesQuery(bgQuery)
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val target = pendingTarget
        pendingTarget = null
        if (uri != null && target != null) {
            viewModel.pickCustomAsset(
                uri = uri,
                kind = target.kind,
                assetId = target.id,
                displayName = target.displayName,
                accentHex = target.accentHex,
                isCustomSlot = target.isCustomSlot
            )
        }
    }

    fun launchPicker(target: PickTarget) {
        pendingTarget = target
        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    val customSlotCount = remember(characterStatuses) {
        characterStatuses.count { it.definition.isCustomSlot }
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
                .widthIn(max = 960.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ShonenSectionHeader(
                title = "Anime Asset Engine",
                subtitle = "${characterStatuses.size} Heroes · ${backgroundStatuses.size} Stages · Multi-Pack",
                accentColor = accents.gold,
                trailing = {
                    if (selectedTab == 0 && customSlotCount < 12) {
                        FilledTonalButton(
                            onClick = { showAddSlotDialog = true },
                            modifier = Modifier.testTag("add_custom_character_button"),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("New Hero")
                        }
                    }
                }
            )

            val tabs = listOf(
                stringResource(R.string.assets_tab_characters),
                stringResource(R.string.assets_tab_backgrounds),
                stringResource(R.string.assets_tab_pack)
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                tabs.forEachIndexed { index, label ->
                    SegmentedButton(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                        modifier = Modifier.testTag("assets_tab_$index")
                    ) {
                        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    AssetFilterBar(
                        query = charQuery,
                        onQueryChange = { charQuery = it },
                        placeholder = stringResource(R.string.assets_search_characters),
                        searchTag = "assets_char_search",
                        filters = archetypes,
                        selectedFilter = selectedArchetype,
                        onFilterSelect = { selectedArchetype = it },
                        chipTagPrefix = "archetype_chip_",
                        shownCount = filteredCharacters.size,
                        totalCount = characterStatuses.size,
                        noun = "characters",
                        onResetFilters = {
                            charQuery = ""
                            selectedArchetype = "All"
                        }
                    )

                    if (filteredCharacters.isEmpty()) {
                        StudioEmptyState(
                            icon = Icons.Default.SearchOff,
                            title = stringResource(R.string.assets_no_matches_title),
                            body = stringResource(R.string.assets_no_matches_body),
                            actionLabel = stringResource(R.string.assets_reset_filters),
                            onAction = {
                                charQuery = ""
                                selectedArchetype = "All"
                            },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 158.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(bottom = 16.dp)
                        ) {
                            items(filteredCharacters, key = { it.definition.id }) { status ->
                                CharacterAssetCard(
                                    status = status,
                                    viewModel = viewModel,
                                    assetVersion = assetVersion,
                                    onPick = {
                                        launchPicker(
                                            PickTarget(
                                                kind = AssetKind.CHARACTER,
                                                id = status.definition.id,
                                                displayName = status.definition.displayName,
                                                accentHex = status.definition.accentHex,
                                                isCustomSlot = status.definition.isCustomSlot
                                            )
                                        )
                                    },
                                    onReset = {
                                        viewModel.resetCustomAsset(
                                            AssetKind.CHARACTER,
                                            status.definition.id,
                                            status.definition.displayName
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
                1 -> {
                    AssetFilterBar(
                        query = bgQuery,
                        onQueryChange = { bgQuery = it },
                        placeholder = stringResource(R.string.assets_search_backgrounds),
                        searchTag = "assets_bg_search",
                        filters = categories,
                        selectedFilter = selectedCategory,
                        onFilterSelect = { selectedCategory = it },
                        chipTagPrefix = "category_chip_",
                        shownCount = filteredBackgrounds.size,
                        totalCount = backgroundStatuses.size,
                        noun = "backgrounds",
                        onResetFilters = {
                            bgQuery = ""
                            selectedCategory = "All"
                        }
                    )

                    if (filteredBackgrounds.isEmpty()) {
                        StudioEmptyState(
                            icon = Icons.Default.SearchOff,
                            title = stringResource(R.string.assets_no_matches_title),
                            body = stringResource(R.string.assets_no_matches_body),
                            actionLabel = stringResource(R.string.assets_reset_filters),
                            onAction = {
                                bgQuery = ""
                                selectedCategory = "All"
                            },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 196.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(bottom = 16.dp)
                        ) {
                            items(filteredBackgrounds, key = { it.definition.id }) { status ->
                                BackgroundAssetCard(
                                    status = status,
                                    viewModel = viewModel,
                                    assetVersion = assetVersion,
                                    onPick = {
                                        launchPicker(
                                            PickTarget(
                                                kind = AssetKind.BACKGROUND,
                                                id = status.definition.id,
                                                displayName = status.definition.displayName
                                            )
                                        )
                                    },
                                    onReset = {
                                        viewModel.resetCustomAsset(
                                            AssetKind.BACKGROUND,
                                            status.definition.id,
                                            status.definition.displayName
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
                else -> {
                    AssetsPackTab(
                        manifest = manifest,
                        cacheStats = cacheStats,
                        onClearCache = { viewModel.clearAssetCache() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
            }
        }
    }

    if (showAddSlotDialog) {
        AddCustomCharacterDialog(
            onDismiss = { showAddSlotDialog = false },
            onCreate = { name, hex ->
                viewModel.addCustomCharacterSlot(name, hex)
                showAddSlotDialog = false
            }
        )
    }
}

@Composable
private fun AssetFilterBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    searchTag: String,
    filters: List<String>,
    selectedFilter: String,
    onFilterSelect: (String) -> Unit,
    chipTagPrefix: String,
    shownCount: Int,
    totalCount: Int,
    noun: String,
    onResetFilters: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text(placeholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = stringResource(R.string.assets_clear_search)
                        )
                    }
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(searchTag)
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(filters, key = { it }) { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { onFilterSelect(filter) },
                    label = { Text(filter, maxLines = 1) },
                    modifier = Modifier.testTag("$chipTagPrefix$filter")
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Showing $shownCount of $totalCount $noun",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (query.isNotBlank() || selectedFilter != "All") {
                TextButton(
                    onClick = onResetFilters,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(stringResource(R.string.assets_reset_filters))
                }
            }
        }
    }
}

@Composable
private fun CharacterAssetCard(
    status: CharacterAssetStatus,
    viewModel: AnimeStudioViewModel,
    assetVersion: Long,
    onPick: () -> Unit,
    onReset: () -> Unit
) {
    val accents = LocalShonenAccents.current
    val def = status.definition
    val accentColor = parseAccentColor(def.accentHex, accents.vermilion)

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
            ) {
                CharacterPortraitCanvas(
                    renderer = viewModel.stageRenderer,
                    assetManager = viewModel.assetManager,
                    characterId = def.id,
                    accentHex = def.accentHex,
                    assetVersion = assetVersion,
                    modifier = Modifier.fillMaxSize(),
                    contentDesc = "${def.displayName} portrait"
                )
                SourceBadge(
                    source = status.activeSource,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(accentColor)
                )
            }

            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = def.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${def.archetype} · ${def.role}",
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = def.id,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (status.diagnosticNote != null) {
                    Text(
                        text = status.diagnosticNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = accents.gold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    FilledTonalButton(
                        onClick = onPick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pick_char_${def.id}"),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.assets_pick_image), maxLines = 1)
                    }
                    if (status.activeSource == AssetSource.CUSTOM || def.isCustomSlot) {
                        IconButton(onClick = onReset) {
                            Icon(
                                Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.assets_reset),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BackgroundAssetCard(
    status: BackgroundAssetStatus,
    viewModel: AnimeStudioViewModel,
    assetVersion: Long,
    onPick: () -> Unit,
    onReset: () -> Unit
) {
    val accents = LocalShonenAccents.current
    val def = status.definition

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            ) {
                BackgroundThumbnailCanvas(
                    renderer = viewModel.stageRenderer,
                    assetManager = viewModel.assetManager,
                    backgroundId = def.id,
                    assetVersion = assetVersion,
                    modifier = Modifier.fillMaxSize(),
                    contentDesc = def.displayName
                )
                SourceBadge(
                    source = status.activeSource,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                )
            }
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = def.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${def.category} · ${def.mood.uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = accents.cyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = def.id,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (status.diagnosticNote != null) {
                    Text(
                        text = status.diagnosticNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = accents.gold,
                        maxLines = 2
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = onPick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pick_bg_${def.id}"),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.assets_pick_image), maxLines = 1)
                    }
                    if (status.activeSource == AssetSource.CUSTOM) {
                        IconButton(onClick = onReset) {
                            Icon(
                                Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.assets_reset),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SourceBadge(source: AssetSource, modifier: Modifier = Modifier) {
    val accents = LocalShonenAccents.current
    val (bg, fg) = when (source) {
        AssetSource.STARTER -> Color.Black.copy(alpha = 0.72f) to Color.White
        AssetSource.PACK -> accents.cyan.copy(alpha = 0.9f) to Color.Black
        AssetSource.CUSTOM -> accents.emerald.copy(alpha = 0.92f) to Color.Black
        AssetSource.FALLBACK -> accents.gold.copy(alpha = 0.92f) to Color.Black
    }
    StudioTagPill(text = source.label.uppercase(), containerColor = bg, contentColor = fg, modifier = modifier)
}

@Composable
private fun AddCustomCharacterDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String) -> Unit
) {
    val accents = LocalShonenAccents.current
    val swatches = listOf(
        "#FF3B4E" to accents.vermilion,
        "#18E0FF" to accents.cyan,
        "#FFB800" to accents.gold,
        "#16C784" to accents.emerald,
        "#8B5CF6" to accents.violet
    )
    var name by remember { mutableStateOf("") }
    var selectedHex by remember { mutableStateOf(swatches.first().first) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.assets_add_slot)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Character Name") },
                    placeholder = { Text("e.g. Kai Tanaka") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Aura Accent", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    swatches.forEach { (hex, color) ->
                        val selected = selectedHex == hex
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(color)
                                .then(
                                    if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    else Modifier
                                )
                                .clickable { selectedHex = hex }
                        )
                    }
                }
                Text(
                    text = "You can pick a custom transparent PNG after creating the slot (otherwise it falls back to a tinted shonen starter hero).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name.ifBlank { "Custom Hero" }, selectedHex) },
                enabled = name.isNotBlank()
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.studio_cancel))
            }
        }
    )
}
