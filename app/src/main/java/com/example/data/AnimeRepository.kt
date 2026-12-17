package com.example.data

import android.net.Uri
import com.example.data.importdoc.DocumentTextExtractor
import com.example.data.importdoc.ExtractionResult
import com.example.data.local.AppDatabase
import com.example.data.local.CustomAssetEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.SecureSettingsStore
import com.example.data.remote.GeminiGenerationResult
import com.example.data.remote.GeminiScriptService
import com.example.engine.AnimeAssetManager
import com.example.model.AnimeProject
import com.example.model.AnimeScene
import com.example.model.AppSettings
import com.example.model.AssetKind
import com.example.model.BackgroundDefinition
import com.example.model.CharacterDefinition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

class AnimeRepository(
    private val database: AppDatabase,
    private val settingsStore: SecureSettingsStore,
    val assetManager: AnimeAssetManager,
    private val documentExtractor: DocumentTextExtractor,
    private val geminiService: GeminiScriptService
) {
    private val projectDao = database.projectDao()
    private val customAssetDao = database.customAssetDao()

    val settingsFlow: Flow<AppSettings> = settingsStore.settingsFlow
    val activeProjectIdFlow: Flow<String?> = settingsStore.activeProjectIdFlow

    val customAssetsFlow: Flow<List<CustomAssetEntity>> = customAssetDao.observeAll()

    val projectsFlow: Flow<List<AnimeProject>> = projectDao.observeAll().map { entities ->
        val chars = assetManager.getAllCharacters()
        val bgs = assetManager.getAllBackgrounds()
        val charIds = chars.map { it.id }.toSet()
        val bgIds = bgs.map { it.id }.toSet()
        entities.map { entity ->
            AnimeProject(
                id = entity.id,
                title = entity.title,
                sourceText = entity.sourceText,
                sourceFileName = entity.sourceFileName,
                scenes = SceneJsonCodec.decodeScenes(entity.scenesJson, charIds, bgIds, chars, bgs),
                updatedAtMillis = entity.updatedAtMillis
            )
        }
    }

    suspend fun ensureSeededProject(): String = withContext(Dispatchers.IO) {
        val count = projectDao.count()
        if (count == 0) {
            val sample = SampleScripts.createSampleProject()
            saveProject(sample)
            settingsStore.setActiveProjectId(sample.id)
            return@withContext sample.id
        }
        val savedId = settingsStore.activeProjectIdFlow.first()
        if (savedId != null && projectDao.getById(savedId) != null) {
            return@withContext savedId
        }
        val firstId = projectDao.observeAll().first().first().id
        settingsStore.setActiveProjectId(firstId)
        firstId
    }

    suspend fun saveProject(project: AnimeProject) = withContext(Dispatchers.IO) {
        val normalizedScenes = project.scenes.mapIndexed { idx, s -> s.copy(sceneNumber = idx + 1) }
        projectDao.upsert(
            ProjectEntity(
                id = project.id,
                title = project.title.ifBlank { "Untitled Episode" },
                sourceText = project.sourceText,
                sourceFileName = project.sourceFileName,
                scenesJson = SceneJsonCodec.encodeScenes(normalizedScenes),
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun createNewProject(title: String = "New Shonen Episode"): AnimeProject {
        val project = AnimeProject(
            id = UUID.randomUUID().toString(),
            title = title,
            sourceText = "",
            sourceFileName = null,
            scenes = emptyList()
        )
        saveProject(project)
        settingsStore.setActiveProjectId(project.id)
        return project
    }

    suspend fun deleteProject(projectId: String) = withContext(Dispatchers.IO) {
        projectDao.deleteById(projectId)
    }

    suspend fun setActiveProjectId(projectId: String) {
        settingsStore.setActiveProjectId(projectId)
    }

    suspend fun extractDocument(uri: Uri): ExtractionResult = documentExtractor.extract(uri)

    suspend fun generateScenesWithGemini(
        sourceText: String,
        modelId: String,
        maxChunks: Int,
        characters: List<CharacterDefinition>,
        backgrounds: List<BackgroundDefinition>,
        onProgress: (Int, Int, String) -> Unit
    ): GeminiGenerationResult {
        val apiKey = settingsStore.getApiKey()
        return geminiService.generateScript(
            apiKey = apiKey,
            modelId = modelId,
            sourceText = sourceText,
            characters = characters,
            backgrounds = backgrounds,
            maxChunks = maxChunks,
            onProgress = onProgress
        )
    }

    suspend fun setCustomAssetImage(
        uri: Uri,
        kind: AssetKind,
        assetId: String,
        displayName: String,
        accentHex: String? = null,
        isCustomSlot: Boolean = false
    ): Result<Unit> {
        val key = AnimeAssetManager.assetKey(kind, assetId)
        val previous = withContext(Dispatchers.IO) { customAssetDao.getByKey(key) }
        val imported = assetManager.importPickedImage(uri, kind, assetId)
        return imported.map { newPath ->
            withContext(Dispatchers.IO) {
                customAssetDao.upsert(
                    CustomAssetEntity(
                        key = key,
                        kind = kind.wireName,
                        assetId = assetId,
                        displayName = displayName,
                        accentHex = accentHex ?: previous?.accentHex,
                        filePath = newPath,
                        isCustomSlot = isCustomSlot || (previous?.isCustomSlot == true),
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
                if (previous != null && previous.filePath != newPath) {
                    assetManager.deleteLocalFile(previous.filePath)
                }
            }
        }
    }

    suspend fun addCustomCharacterSlot(displayName: String, accentHex: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val slug = displayName.trim().lowercase()
                    .replace(Regex("[^a-z0-9]+"), "_")
                    .trim('_')
                    .ifEmpty { "hero" }
                val id = "${slug}_${(System.currentTimeMillis() % 10000)}"
                val key = AnimeAssetManager.assetKey(AssetKind.CHARACTER, id)
                customAssetDao.upsert(
                    CustomAssetEntity(
                        key = key,
                        kind = AssetKind.CHARACTER.wireName,
                        assetId = id,
                        displayName = displayName.trim().ifEmpty { "Custom Hero" },
                        accentHex = accentHex,
                        filePath = "",
                        isCustomSlot = true,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
                id
            }
        }

    suspend fun resetCustomAsset(kind: AssetKind, assetId: String) = withContext(Dispatchers.IO) {
        val key = AnimeAssetManager.assetKey(kind, assetId)
        val existing = customAssetDao.getByKey(key)
        if (existing != null) {
            assetManager.deleteLocalFile(existing.filePath)
            if (existing.isCustomSlot) {
                customAssetDao.deleteByKey(key)
            } else {
                customAssetDao.deleteByKey(key)
            }
        }
    }

    suspend fun saveApiKey(rawKey: String): Boolean = settingsStore.saveApiKey(rawKey)
    suspend fun clearApiKey() = settingsStore.clearApiKey()
    suspend fun setSelectedModel(modelId: String) = settingsStore.setSelectedModel(modelId)
    suspend fun setDarkTheme(enabled: Boolean) = settingsStore.setDarkTheme(enabled)
    suspend fun setTtsMuted(muted: Boolean) = settingsStore.setTtsMuted(muted)
    suspend fun setMaxChunks(count: Int) = settingsStore.setMaxChunks(count)

    fun createSampleScenes(): List<AnimeScene> = SampleScripts.createSampleScenes()
}
