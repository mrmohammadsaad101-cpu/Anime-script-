package com.example.ui.screens

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.BuildType
import com.example.engine.CharacterPalettePreset
import com.example.engine.EyeShape
import com.example.engine.FaceAccessory
import com.example.engine.HairStyle
import com.example.engine.OutfitStyle
import com.example.engine.ShonenCharacterBlueprint
import com.example.engine.ShonenCharacterCatalog
import com.example.engine.WeaponProp
import com.example.ui.AnimeStudioViewModel
import com.example.ui.components.CharacterPortraitCanvas
import java.text.NumberFormat

private enum class CreatorPart(val label: String) {
    BODY("Body"), HAIR("Hair"), OUTFIT("Outfit"), FACE("Face"), EYES("Eyes"), PROP("Prop"), COLORS("Colors")
}

@Composable
internal fun CharacterCreatorDialog(
    initialName: String,
    initialAccentHex: String,
    initialBlueprint: ShonenCharacterBlueprint,
    sessionKey: String,
    viewModel: AnimeStudioViewModel,
    assetVersion: Long,
    onDismiss: () -> Unit,
    onSave: (name: String, accentHex: String, blueprint: ShonenCharacterBlueprint) -> Unit
) {
    var name by remember(sessionKey) { mutableStateOf(initialName) }
    var accentHex by remember(sessionKey) { mutableStateOf(initialAccentHex) }
    var blueprint by remember(sessionKey) { mutableStateOf(initialBlueprint) }
    var selectedPart by remember(sessionKey) { mutableStateOf(CreatorPart.HAIR) }
    val palettePresets = ShonenCharacterCatalog.palettePresets
    val scrollState = rememberScrollState()

    fun updateAccent(hex: String) {
        val parsed = runCatching { AndroidColor.parseColor(hex) }.getOrDefault(blueprint.palette.accent)
        accentHex = hex
        blueprint = blueprint.copy(
            palette = blueprint.palette.copy(
                accent = parsed,
                aura = parsed,
                jacketTrim = parsed,
                hairTipAccent = parsed
            )
        )
    }

    fun randomizeEverything() {
        blueprint = ShonenCharacterCatalog.randomBlueprint()
        accentHex = ShonenCharacterCatalog.accentHex(blueprint.palette)
    }

    fun randomizeSelectedPart() {
        blueprint = when (selectedPart) {
            CreatorPart.BODY -> blueprint.copy(build = BuildType.entries.random())
            CreatorPart.HAIR -> blueprint.copy(hair = HairStyle.entries.random())
            CreatorPart.OUTFIT -> blueprint.copy(outfit = OutfitStyle.entries.random())
            CreatorPart.FACE -> blueprint.copy(accessory = FaceAccessory.entries.random())
            CreatorPart.EYES -> blueprint.copy(eyeShape = EyeShape.entries.random())
            CreatorPart.PROP -> blueprint.copy(weapon = WeaponProp.entries.random())
            CreatorPart.COLORS -> blueprint.copy(palette = ShonenCharacterCatalog.randomPalette())
        }
        if (selectedPart == CreatorPart.COLORS) accentHex = ShonenCharacterCatalog.accentHex(blueprint.palette)
    }

    val combinations = HairStyle.entries.size.toLong() * OutfitStyle.entries.size * FaceAccessory.entries.size *
        BuildType.entries.size * EyeShape.entries.size * WeaponProp.entries.size * palettePresets.size
    val combinationText = NumberFormat.getIntegerInstance().format(combinations)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.94f)
                .widthIn(max = 820.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Character Studio", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Choose every part, preview as you build, then save this hero to your cast.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = onDismiss) { Text("Close") }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    label = { Text("Character name") },
                    placeholder = { Text("e.g. Akari the Starweaver") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("character_creator_name")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CharacterPortraitCanvas(
                        renderer = viewModel.stageRenderer,
                        assetManager = viewModel.assetManager,
                        characterId = "creator_preview",
                        accentHex = accentHex,
                        assetVersion = assetVersion,
                        modifier = Modifier
                            .weight(0.8f)
                            .aspectRatio(1.12f)
                            .clip(RoundedCornerShape(18.dp)),
                        contentDesc = "Live preview of $name",
                        blueprint = blueprint
                    )
                    Column(
                        modifier = Modifier.weight(1.2f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("LIVE PREVIEW", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(
                            "${blueprint.hair.name.humanLabel()} · ${blueprint.outfit.name.humanLabel()}",
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${blueprint.build.name.humanLabel()} build · ${blueprint.accessory.name.humanLabel()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        FilledTonalButton(
                            onClick = ::randomizeEverything,
                            modifier = Modifier.fillMaxWidth().testTag("character_randomize_all"),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp)
                        ) {
                            Text("Randomize everything")
                        }
                        Text(
                            "$combinationText mix-and-match designs from the current part library",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CreatorPart.entries.forEach { part ->
                        FilterChip(
                            selected = selectedPart == part,
                            onClick = { selectedPart = part },
                            label = { Text(part.label) },
                            modifier = Modifier.testTag("character_part_tab_${part.name.lowercase()}")
                        )
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Select ${selectedPart.label.lowercase()}", style = MaterialTheme.typography.titleSmall)
                            TextButton(onClick = ::randomizeSelectedPart, modifier = Modifier.testTag("character_reroll_part")) {
                                Text("Randomize ${selectedPart.label}")
                            }
                        }
                        when (selectedPart) {
                            CreatorPart.BODY -> EnumChoices(BuildType.entries.toList(), blueprint.build, { blueprint = blueprint.copy(build = it) })
                            CreatorPart.HAIR -> EnumChoices(HairStyle.entries.toList(), blueprint.hair, { blueprint = blueprint.copy(hair = it) })
                            CreatorPart.OUTFIT -> EnumChoices(OutfitStyle.entries.toList(), blueprint.outfit, { blueprint = blueprint.copy(outfit = it) })
                            CreatorPart.FACE -> EnumChoices(FaceAccessory.entries.toList(), blueprint.accessory, { blueprint = blueprint.copy(accessory = it) })
                            CreatorPart.EYES -> EnumChoices(EyeShape.entries.toList(), blueprint.eyeShape, { blueprint = blueprint.copy(eyeShape = it) })
                            CreatorPart.PROP -> EnumChoices(WeaponProp.entries.toList(), blueprint.weapon, { blueprint = blueprint.copy(weapon = it) })
                            CreatorPart.COLORS -> PaletteChoices(
                                palettes = palettePresets,
                                selected = blueprint.palette,
                                onSelect = { preset ->
                                    blueprint = blueprint.copy(palette = preset.palette)
                                    accentHex = ShonenCharacterCatalog.accentHex(preset.palette)
                                }
                            )
                        }
                    }
                }

                Text("Aura accent", style = MaterialTheme.typography.labelMedium)
                AccentSwatches(selectedHex = accentHex, onSelect = ::updateAccent)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(Modifier.width(6.dp))
                    Button(
                        onClick = { onSave(name.trim().ifBlank { "Custom Hero" }, accentHex, blueprint) },
                        enabled = name.isNotBlank(),
                        modifier = Modifier.testTag("character_creator_save")
                    ) {
                        Text("Save character")
                    }
                }
            }
        }
    }
}

@Composable
private fun <T : Enum<T>> EnumChoices(values: List<T>, selected: T, onSelect: (T) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        values.forEach { item ->
            FilterChip(
                selected = item == selected,
                onClick = { onSelect(item) },
                label = { Text(item.name.humanLabel(), maxLines = 1) }
            )
        }
    }
}

@Composable
private fun PaletteChoices(
    palettes: List<CharacterPalettePreset>,
    selected: com.example.engine.ShonenCharacterPalette,
    onSelect: (CharacterPalettePreset) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        palettes.forEach { preset ->
            FilterChip(
                selected = preset.palette == selected,
                onClick = { onSelect(preset) },
                label = { Text(preset.name, maxLines = 1) }
            )
        }
    }
}

@Composable
private fun AccentSwatches(selectedHex: String, onSelect: (String) -> Unit) {
    val swatches = listOf("#F43F5E", "#14B8A6", "#0EA5E9", "#8B5CF6", "#F59E0B", "#84CC16", "#E879F9", "#F8FAFC")
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        swatches.forEach { hex ->
            val color = runCatching { Color(AndroidColor.parseColor(hex)) }.getOrDefault(MaterialTheme.colorScheme.primary)
            FilterChip(
                selected = selectedHex.equals(hex, ignoreCase = true),
                onClick = { onSelect(hex) },
                label = { Text(hex.removePrefix("#")) },
                leadingIcon = {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .then(Modifier)
                    ) {
                        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                            drawCircle(color)
                        }
                    }
                }
            )
        }
    }
}

private fun String.humanLabel(): String =
    lowercase().split('_').joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
