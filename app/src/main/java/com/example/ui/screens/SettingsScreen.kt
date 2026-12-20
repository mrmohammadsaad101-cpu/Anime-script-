package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.ui.AnimeStudioViewModel
import com.example.ui.components.ShonenSectionHeader
import com.example.ui.components.StudioTagPill
import com.example.ui.theme.LocalShonenAccents
import com.example.ui.theme.MonoFontFamily
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    viewModel: AnimeStudioViewModel,
    contentPadding: PaddingValues
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val availableModels by viewModel.availableGeminiModels.collectAsStateWithLifecycle()
    val isDiscoveringModels by viewModel.isDiscoveringModels.collectAsStateWithLifecycle()
    val modelDiscoveryMessage by viewModel.modelDiscoveryMessage.collectAsStateWithLifecycle()
    val accents = LocalShonenAccents.current

    var apiKeyInput by remember { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }
    var customModelInput by remember { mutableStateOf("") }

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
            ShonenSectionHeader(
                title = stringResource(R.string.nav_settings),
                subtitle = "AI access, model availability & playback",
                accentColor = accents.vermilion
            )

            // 1. Gemini API Key Card (Encrypted on-device via Android Keystore + DataStore)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Key, contentDescription = null, tint = accents.cyan)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.settings_api_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudioTagPill(
                            text = if (settings.hasApiKey) "SAVED: ${settings.maskedApiKey}" else "NOT SET",
                            containerColor = if (settings.hasApiKey) accents.emerald.copy(alpha = 0.2f)
                            else accents.gold.copy(alpha = 0.2f),
                            contentColor = if (settings.hasApiKey) accents.emerald else accents.gold,
                            icon = if (settings.hasApiKey) Icons.Default.CheckCircle else Icons.Default.Lock
                        )
                        StudioTagPill(
                            text = "AES-256-GCM",
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            icon = Icons.Default.Lock
                        )
                    }

                    Text(
                        text = stringResource(R.string.settings_api_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Your prompts and source text are sent directly from this device to Google when you generate. The key is encrypted at rest, but this app currently has no private proxy server; restrict the key in Google AI Studio and review Google's current data and billing terms.",
                        style = MaterialTheme.typography.bodySmall,
                        color = accents.gold
                    )

                    OutlinedTextField(
                        value = apiKeyInput,
                        onValueChange = { apiKeyInput = it },
                        label = { Text(stringResource(R.string.settings_api_hint)) },
                        placeholder = { Text("AIza…") },
                        singleLine = true,
                        visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showKey = !showKey }) {
                                Icon(
                                    imageVector = if (showKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = stringResource(R.string.settings_toggle_visibility)
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("api_key_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                viewModel.saveApiKey(apiKeyInput)
                                apiKeyInput = ""
                                showKey = false
                            },
                            enabled = apiKeyInput.isNotBlank(),
                            modifier = Modifier.testTag("save_api_key_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accents.vermilion,
                                contentColor = Color.White
                            )
                        ) {
                            Text(stringResource(R.string.settings_save_key))
                        }
                        if (settings.hasApiKey) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.clearApiKey()
                                    apiKeyInput = ""
                                },
                                modifier = Modifier.testTag("clear_api_key_button")
                            ) {
                                Text(stringResource(R.string.settings_clear_key))
                            }
                        }
                    }
                }
            }

            // 2. Discover models exposed to the user's API key. Quotas and pricing are not inferred.
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ShonenSectionHeader(
                        title = stringResource(R.string.settings_model_title),
                        accentColor = accents.cyan
                    )
                    Text(
                        text = stringResource(R.string.settings_model_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = viewModel::refreshAvailableGeminiModels,
                            enabled = settings.hasApiKey && !isDiscoveringModels,
                            modifier = Modifier.testTag("refresh_gemini_models")
                        ) {
                            Text(if (isDiscoveringModels) "Checking…" else "Check this API key")
                        }
                        Text(
                            text = modelDiscoveryMessage ?: if (settings.hasApiKey) {
                                "Model availability is checked live; quota and pricing can still vary."
                            } else {
                                "Save an API key to discover models reported by your account."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (availableModels.isEmpty() && !isDiscoveringModels) {
                        Text(
                            "No discovered models to show yet. You can still enter a model ID supported by your account below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    availableModels.forEach { option ->
                        val selected = settings.selectedModelId == option.id
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("model_option_${option.id}")
                                .clickable { viewModel.setSelectedModel(option.id) },
                            shape = MaterialTheme.shapes.medium,
                            color = if (selected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(
                                if (selected) 1.5.dp else 1.dp,
                                if (selected) accents.cyan else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = { viewModel.setSelectedModel(option.id) }
                                )
                                Spacer(Modifier.width(4.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = option.displayName,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        StudioTagPill(
                                            text = option.badge.uppercase(),
                                            containerColor = if (option.badge == "Default") accents.vermilion
                                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                                            contentColor = if (option.badge == "Default") Color.White
                                            else accents.cyan
                                        )
                                    }
                                    Text(
                                        text = option.id,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                        color = accents.cyan
                                    )
                                    Text(
                                        text = option.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Optional manual model ID for accounts or model versions not returned in the first catalog page.
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = customModelInput,
                            onValueChange = { customModelInput = it },
                            label = { Text(stringResource(R.string.settings_custom_model)) },
                            placeholder = { Text(settings.selectedModelId) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = {
                                if (customModelInput.isNotBlank()) {
                                    viewModel.setSelectedModel(customModelInput.trim())
                                    customModelInput = ""
                                }
                            },
                            enabled = customModelInput.isNotBlank()
                        ) {
                            Text("Apply")
                        }
                    }
                }
            }

            // 3. Long Document Chunking Cap
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.settings_chunk_info),
                            style = MaterialTheme.typography.titleMedium
                        )
                        StudioTagPill(
                            text = "MAX ${settings.maxChunksPerRun} CHUNKS",
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                    Text(
                        text = "Documents are split into paragraph-aware chunks. The app paces requests and retries temporary 429/5xx responses, but project quotas and billing are controlled by Google and are not guaranteed here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = settings.maxChunksPerRun.toFloat(),
                        onValueChange = { viewModel.setMaxChunks(it.roundToInt()) },
                        valueRange = 1f..12f,
                        steps = 10
                    )
                }
            }

            // 4. Appearance & Playback
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ShonenSectionHeader(
                        title = stringResource(R.string.settings_appearance_title),
                        accentColor = accents.gold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.settings_dark_mode), style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Turn off for Manga Paper Light theme",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.darkTheme,
                            onCheckedChange = viewModel::setDarkTheme,
                            modifier = Modifier.testTag("dark_theme_switch")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Mute Voiceover (TTS)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Silence Android TextToSpeech during stage playback",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.ttsMuted,
                            onCheckedChange = viewModel::setTtsMuted,
                            modifier = Modifier.testTag("tts_mute_switch")
                        )
                    }
                }
            }

            // 5. About
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(stringResource(R.string.settings_about_title), style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Version ${BuildConfig.VERSION_NAME} · Strict 2D Shonen Anime Engine (pure Kotlin/Canvas — zero AI video generation models, zero NDK native code, zero hardcoded API keys).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Imports: .txt, .pdf, .docx · Exports: H.264 MP4 to Movies/AnimeScript2D/",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
