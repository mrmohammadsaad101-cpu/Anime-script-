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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.BackgroundDefinition
import com.example.model.CharacterDefinition
import com.example.model.StarterCatalog
import com.example.ui.AnimeStudioViewModel
import com.example.ui.components.BackgroundThumbnailCanvas
import com.example.ui.components.CharacterPortraitCanvas
import com.example.ui.components.StudioEmptyState
import com.example.ui.components.parseAccentColor
import com.example.ui.theme.LocalShonenAccents

@Composable
internal fun CharacterPickerDialog(
    characters: List<CharacterDefinition>,
    selectedCharacterId: String,
    viewModel: AnimeStudioViewModel,
    assetVersion: Long,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val accents = LocalShonenAccents.current
    var query by remember { mutableStateOf("") }
    var selectedArchetype by remember { mutableStateOf("All") }

    val archetypes = remember(characters) {
        (StarterCatalog.characterArchetypes + characters.map { it.archetype }).distinct()
    }
    val filtered = remember(characters, query, selectedArchetype) {
        characters.filter { def ->
            (selectedArchetype == "All" || def.archetype.equals(selectedArchetype, ignoreCase = true)) &&
                def.matchesQuery(query)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 640.dp)
                .fillMaxHeight(0.84f),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.assets_select_character),
                        style = MaterialTheme.typography.titleLarge
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("char_picker_close")
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = stringResource(R.string.assets_close),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.assets_search_characters)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.assets_clear_search))
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("char_picker_search")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(archetypes, key = { it }) { arch ->
                        FilterChip(
                            selected = selectedArchetype == arch,
                            onClick = { selectedArchetype = arch },
                            label = { Text(arch, maxLines = 1) }
                        )
                    }
                }

                Text(
                    text = "Showing ${filtered.size} of ${characters.size} characters",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (filtered.isEmpty()) {
                    StudioEmptyState(
                        icon = Icons.Default.SearchOff,
                        title = stringResource(R.string.assets_no_matches_title),
                        body = stringResource(R.string.assets_no_matches_body),
                        actionLabel = stringResource(R.string.assets_reset_filters),
                        onAction = {
                            query = ""
                            selectedArchetype = "All"
                        },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 132.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 8.dp)
                    ) {
                        items(filtered, key = { it.id }) { def ->
                            val isSelected = def.id == selectedCharacterId
                            val accent = parseAccentColor(def.accentHex, accents.vermilion)
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    if (isSelected) 2.5.dp else 1.dp,
                                    if (isSelected) accents.vermilion else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.medium)
                                    .clickable { onSelect(def.id) }
                                    .testTag("picker_char_${def.id}")
                            ) {
                                Column {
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
                                            contentDesc = def.displayName
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .fillMaxWidth()
                                                .height(3.dp)
                                                .background(accent)
                                        )
                                    }
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Text(
                                            text = def.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (isSelected) accents.vermilion else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = def.archetype,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun BackgroundPickerDialog(
    backgrounds: List<BackgroundDefinition>,
    selectedBackgroundId: String,
    viewModel: AnimeStudioViewModel,
    assetVersion: Long,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val accents = LocalShonenAccents.current
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }

    val categories = remember(backgrounds) {
        (StarterCatalog.backgroundCategories + backgrounds.map { it.category }).distinct()
    }
    val filtered = remember(backgrounds, query, selectedCategory) {
        backgrounds.filter { def ->
            (selectedCategory == "All" || def.category.equals(selectedCategory, ignoreCase = true)) &&
                def.matchesQuery(query)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 680.dp)
                .fillMaxHeight(0.84f),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.assets_select_background),
                        style = MaterialTheme.typography.titleLarge
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("bg_picker_close")
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = stringResource(R.string.assets_close),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.assets_search_backgrounds)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.assets_clear_search))
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bg_picker_search")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categories, key = { it }) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat, maxLines = 1) }
                        )
                    }
                }

                Text(
                    text = "Showing ${filtered.size} of ${backgrounds.size} backgrounds",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (filtered.isEmpty()) {
                    StudioEmptyState(
                        icon = Icons.Default.SearchOff,
                        title = stringResource(R.string.assets_no_matches_title),
                        body = stringResource(R.string.assets_no_matches_body),
                        actionLabel = stringResource(R.string.assets_reset_filters),
                        onAction = {
                            query = ""
                            selectedCategory = "All"
                        },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 152.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 8.dp)
                    ) {
                        items(filtered, key = { it.id }) { def ->
                            val isSelected = def.id == selectedBackgroundId
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    if (isSelected) 2.5.dp else 1.dp,
                                    if (isSelected) accents.vermilion else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.medium)
                                    .clickable { onSelect(def.id) }
                                    .testTag("picker_bg_${def.id}")
                            ) {
                                Column {
                                    BackgroundThumbnailCanvas(
                                        renderer = viewModel.stageRenderer,
                                        assetManager = viewModel.assetManager,
                                        backgroundId = def.id,
                                        assetVersion = assetVersion,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(16f / 9f),
                                        contentDesc = def.displayName
                                    )
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Text(
                                            text = def.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (isSelected) accents.vermilion else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${def.category} · ${def.mood.uppercase()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
            }
        }
    }
}
