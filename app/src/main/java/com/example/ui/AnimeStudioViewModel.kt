package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AnimeRepository
import com.example.data.SampleScripts
import com.example.data.importdoc.DocumentTextExtractor
import com.example.data.importdoc.ExtractionResult
import com.example.data.local.AppDatabase
import com.example.data.local.SecureSettingsStore
import com.example.data.remote.GeminiGenerationResult
import com.example.data.remote.GeminiScriptService
import com.example.engine.AnimeAssetManager
import com.example.engine.AnimePackLoader
import com.example.engine.AnimeStageRenderer
import com.example.engine.AnimeTtsController
import com.example.engine.ShonenCharacterBlueprint
import com.example.export.Mp4VideoExporter
import com.example.model.AnimePackManifest
import com.example.model.AnimeProject
import com.example.model.AnimeScene
import com.example.model.AppSettings
import com.example.model.AssetCacheStats
import com.example.model.AssetKind
import com.example.model.BackgroundAssetStatus
import com.example.model.CameraMotion
import com.example.model.CharacterAction
import com.example.model.CharacterAssetStatus
import com.example.model.CharacterExpression
import com.example.model.ExportConfig
import com.example.model.ExportResolution
import com.example.model.ExportState
import com.example.model.GenerationState
import com.example.model.GeminiModelOption
import com.example.model.SceneCharacter
import com.example.model.StagePosition
import com.example.model.StarterCatalog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AnimeStudioViewModel(
    private val repository: AnimeRepository,
    val stageRenderer: AnimeStageRenderer,
    val ttsController: AnimeTtsController,
    private val videoExporter: Mp4VideoExporter
) : ViewModel() {

    val assetManager: AnimeAssetManager = repository.assetManager
    val packManifest: AnimePackManifest = assetManager.manifest

    val settings: StateFlow<AppSettings> = repository.settingsFlow.stateIn(
        viewModelScope, SharingStarted.Eagerly, AppSettings()
    )

    val projects: StateFlow<List<AnimeProject>> = repository.projectsFlow.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyList()
    )

    val activeProject: StateFlow<AnimeProject?> = combine(
        projects,
        repository.activeProjectIdFlow
    ) { list, activeId ->
        list.firstOrNull { it.id == activeId } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _sourceTextDraft = MutableStateFlow("")
    val sourceTextDraft: StateFlow<String> = _sourceTextDraft.asStateFlow()

    private val _sourceFileNameDraft = MutableStateFlow<String?>(null)
    val sourceFileNameDraft: StateFlow<String?> = _sourceFileNameDraft.asStateFlow()

    private var lastLoadedProjectIdForDraft: String? = null
    private var draftSaveJob: Job? = null

    private val _characterStatuses = MutableStateFlow(assetManager.buildCharacterStatuses())
    val characterStatuses: StateFlow<List<CharacterAssetStatus>> = _characterStatuses.asStateFlow()

    private val _backgroundStatuses = MutableStateFlow(assetManager.buildBackgroundStatuses())
    val backgroundStatuses: StateFlow<List<BackgroundAssetStatus>> = _backgroundStatuses.asStateFlow()

    private val _assetVersion = MutableStateFlow(0L)
    val assetVersion: StateFlow<Long> = _assetVersion.asStateFlow()

    val cacheStats: StateFlow<AssetCacheStats> = assetManager.cacheStats

    private val _isExtractingDoc = MutableStateFlow(false)
    val isExtractingDoc: StateFlow<Boolean> = _isExtractingDoc.asStateFlow()

    private val _generationState = MutableStateFlow<GenerationState>(GenerationState.Idle)
    val generationState: StateFlow<GenerationState> = _generationState.asStateFlow()
    private var generationJob: Job? = null

    private val _selectedSceneIndex = MutableStateFlow(0)
    val selectedSceneIndex: StateFlow<Int> = _selectedSceneIndex.asStateFlow()

    private data class SceneHistory(
        val undo: MutableList<List<AnimeScene>> = mutableListOf(),
        val redo: MutableList<List<AnimeScene>> = mutableListOf()
    )
    private val sceneHistoryByProject = mutableMapOf<String, SceneHistory>()
    private val _canUndoScenes = MutableStateFlow(false)
    val canUndoScenes: StateFlow<Boolean> = _canUndoScenes.asStateFlow()
    private val _canRedoScenes = MutableStateFlow(false)
    val canRedoScenes: StateFlow<Boolean> = _canRedoScenes.asStateFlow()

    private val _exportConfig = MutableStateFlow(ExportConfig())
    val exportConfig: StateFlow<ExportConfig> = _exportConfig.asStateFlow()

    private val _exportState = MutableStateFlow<ExportState>(ExportState.Idle)
    val exportState: StateFlow<ExportState> = _exportState.asStateFlow()
    private var exportJob: Job? = null

    private val _snackbar = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbar: SharedFlow<String> = _snackbar.asSharedFlow()

    private val _availableGeminiModels = MutableStateFlow<List<GeminiModelOption>>(emptyList())
    val availableGeminiModels: StateFlow<List<GeminiModelOption>> = _availableGeminiModels.asStateFlow()

    private val _isDiscoveringModels = MutableStateFlow(false)
    val isDiscoveringModels: StateFlow<Boolean> = _isDiscoveringModels.asStateFlow()

    private val _modelDiscoveryMessage = MutableStateFlow<String?>(null)
    val modelDiscoveryMessage: StateFlow<String?> = _modelDiscoveryMessage.asStateFlow()

    private var modelDiscoveryJob: Job? = null
    private var modelDiscoveryGeneration = 0L
    private var attemptedModelDiscovery = false

    init {
        viewModelScope.launch {
            repository.ensureSeededProject()
        }
        viewModelScope.launch {
            repository.customAssetsFlow.collect { entities ->
                assetManager.updateCustomOverrides(entities)
                _characterStatuses.value = assetManager.buildCharacterStatuses()
                _backgroundStatuses.value = assetManager.buildBackgroundStatuses()
                _assetVersion.value = assetManager.version
            }
        }
        viewModelScope.launch {
            settings.collect { s ->
                ttsController.setMuted(s.ttsMuted)
                if (!s.hasApiKey) {
                    attemptedModelDiscovery = false
                    modelDiscoveryGeneration++
                    modelDiscoveryJob?.cancel()
                    modelDiscoveryJob = null
                    _isDiscoveringModels.value = false
                    _availableGeminiModels.value = emptyList()
                    _modelDiscoveryMessage.value = null
                } else if (!attemptedModelDiscovery) {
                    attemptedModelDiscovery = true
                    refreshAvailableGeminiModels()
                }
            }
        }
        viewModelScope.launch {
            activeProject.collect { proj ->
                if (proj != null) {
                    syncSceneHistoryAvailability(proj.id)
                    if (proj.id != lastLoadedProjectIdForDraft) {
                        lastLoadedProjectIdForDraft = proj.id
                        _sourceTextDraft.value = proj.sourceText
                        _sourceFileNameDraft.value = proj.sourceFileName
                        _selectedSceneIndex.value = 0
                    }
                }
            }
        }
    }

    fun updateSourceText(newText: String) {
        _sourceTextDraft.value = newText
        if (newText.isBlank()) _sourceFileNameDraft.value = null
        scheduleDraftSave()
    }

    fun clearSourceText() {
        _sourceTextDraft.value = ""
        _sourceFileNameDraft.value = null
        _generationState.value = GenerationState.Idle
        scheduleDraftSave(immediate = true)
    }

    private fun scheduleDraftSave(immediate: Boolean = false) {
        draftSaveJob?.cancel()
        val proj = activeProject.value ?: return
        val text = _sourceTextDraft.value
        val fileName = _sourceFileNameDraft.value
        draftSaveJob = viewModelScope.launch {
            if (!immediate) delay(350L)
            val latest = activeProject.value ?: proj
            if (latest.id == proj.id && (latest.sourceText != text || latest.sourceFileName != fileName)) {
                repository.saveProject(latest.copy(sourceText = text, sourceFileName = fileName))
            }
        }
    }

    fun importDocument(uri: Uri) {
        viewModelScope.launch {
            _isExtractingDoc.value = true
            _generationState.value = GenerationState.Idle
            when (val result = repository.extractDocument(uri)) {
                is ExtractionResult.Success -> {
                    _sourceTextDraft.value = result.text
                    _sourceFileNameDraft.value = result.fileName
                    scheduleDraftSave(immediate = true)
                    emitMessage("Imported ${result.fileName} (${result.charCount} chars)")
                }
                is ExtractionResult.Error -> {
                    emitMessage(result.message)
                }
            }
            _isExtractingDoc.value = false
        }
    }

    fun loadSampleAnimeScript() {
        viewModelScope.launch {
            val sampleScenes = repository.createSampleScenes()
            val current = activeProject.value
            val updated = (current ?: AnimeProject(title = SampleScripts.SAMPLE_TITLE)).copy(
                title = SampleScripts.SAMPLE_TITLE,
                sourceText = SampleScripts.sampleSourceText,
                sourceFileName = "sample_crimson_horizon.txt",
                scenes = sampleScenes
            )
            lastLoadedProjectIdForDraft = updated.id
            _sourceTextDraft.value = updated.sourceText
            _sourceFileNameDraft.value = updated.sourceFileName
            _selectedSceneIndex.value = 0
            _generationState.value = GenerationState.Success(sampleScenes.size)
            repository.saveProject(updated)
            repository.setActiveProjectId(updated.id)
            emitMessage("Loaded \"${SampleScripts.SAMPLE_TITLE}\" (${sampleScenes.size} scenes)")
        }
    }

    fun generateScenes(onSuccessNavigate: () -> Unit = {}) {
        generationJob?.cancel()
        val text = _sourceTextDraft.value.trim()
        val currentSettings = settings.value
        val chars = assetManager.getAllCharacters()
        val bgs = assetManager.getAllBackgrounds()
        scheduleDraftSave(immediate = true)

        generationJob = viewModelScope.launch {
            _generationState.value = GenerationState.Generating(1, 1, "Preparing document chunks…")
            try {
                val result = repository.generateScenesWithGemini(
                    sourceText = text,
                    modelId = currentSettings.selectedModelId,
                    maxChunks = currentSettings.maxChunksPerRun,
                    characters = chars,
                    backgrounds = bgs,
                    onProgress = { idx, total, msg ->
                        _generationState.value = GenerationState.Generating(idx, total, msg)
                    }
                )
                when (result) {
                    is GeminiGenerationResult.Success -> {
                        val base = activeProject.value ?: repository.createNewProject()
                        val newTitle = result.episodeTitle?.takeIf { it.isNotBlank() } ?: base.title
                        val updated = base.copy(
                            title = newTitle,
                            sourceText = text,
                            sourceFileName = _sourceFileNameDraft.value,
                            scenes = result.scenes
                        )
                        repository.saveProject(updated)
                        _selectedSceneIndex.value = 0
                        _generationState.value = GenerationState.Success(result.scenes.size)
                        val truncNote = if (result.wasTruncated) {
                            " (processed first ${result.processedChunks}/${result.totalChunks} chunks)"
                        } else ""
                        emitMessage("Generated ${result.scenes.size} anime scenes$truncNote!")
                        onSuccessNavigate()
                    }
                    is GeminiGenerationResult.Failure -> {
                        _generationState.value = GenerationState.Error(
                            title = result.title,
                            message = result.message,
                            isKeyError = result.isKeyError,
                            isRateLimit = result.isRateLimit
                        )
                    }
                }
            } catch (_: CancellationException) {
                _generationState.value = GenerationState.Idle
                emitMessage("Scene generation cancelled")
            }
        }
    }

    fun cancelGeneration() {
        generationJob?.cancel()
        generationJob = null
        _generationState.value = GenerationState.Idle
    }

    fun dismissGenerationState() {
        _generationState.value = GenerationState.Idle
    }

    fun createNewProject(title: String = "New Shonen Episode") {
        viewModelScope.launch {
            scheduleDraftSave(immediate = true)
            val created = repository.createNewProject(title.ifBlank { "New Shonen Episode" })
            lastLoadedProjectIdForDraft = created.id
            _sourceTextDraft.value = ""
            _sourceFileNameDraft.value = null
            _selectedSceneIndex.value = 0
            _generationState.value = GenerationState.Idle
            emitMessage("Created \"${created.title}\"")
        }
    }

    fun selectProject(projectId: String) {
        viewModelScope.launch {
            scheduleDraftSave(immediate = true)
            repository.setActiveProjectId(projectId)
            _generationState.value = GenerationState.Idle
            ttsController.stop()
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            repository.deleteProject(projectId)
            val remaining = repository.projectsFlow.first()
            if (remaining.isEmpty()) {
                repository.createNewProject("Untitled Episode")
            } else if (activeProject.value?.id == projectId) {
                repository.setActiveProjectId(remaining.first().id)
            }
            emitMessage("Project deleted")
        }
    }

    fun renameActiveProject(newTitle: String) {
        val current = activeProject.value ?: return
        val clean = newTitle.trim()
        if (clean.isEmpty() || clean == current.title) return
        viewModelScope.launch {
            repository.saveProject(current.copy(title = clean))
        }
    }

    fun selectScene(index: Int) {
        val count = activeProject.value?.scenes?.size ?: 0
        if (count == 0) {
            _selectedSceneIndex.value = 0
        } else {
            _selectedSceneIndex.value = index.coerceIn(0, count - 1)
        }
    }

    fun addScene() {
        val current = activeProject.value ?: return
        val nextNum = current.scenes.size + 1
        val bgs = assetManager.getAllBackgrounds()
        val chars = assetManager.getAllCharacters()
        val newScene = AnimeScene(
            sceneNumber = nextNum,
            title = "Scene $nextNum",
            durationSec = 4.5f,
            backgroundId = bgs.getOrNull(current.scenes.size % bgs.size.coerceAtLeast(1))?.id ?: StarterCatalog.BG_ROOFTOP,
            cameraMotion = CameraMotion.ZOOM_IN,
            speedLines = false,
            characters = listOf(
                SceneCharacter(
                    characterId = chars.firstOrNull()?.id ?: StarterCatalog.CHAR_REN,
                    position = StagePosition.CENTER,
                    expression = CharacterExpression.DETERMINED,
                    action = CharacterAction.TALK,
                    dialogueLine = "Our next move decides everything!"
                )
            )
        )
        val updated = current.scenes + newScene
        persistScenes(current, updated)
        _selectedSceneIndex.value = updated.lastIndex
    }

    fun updateScene(updatedScene: AnimeScene) {
        val current = activeProject.value ?: return
        val list = current.scenes.map { if (it.id == updatedScene.id) updatedScene else it }
        persistScenes(current, list)
    }

    fun duplicateScene(index: Int) {
        val current = activeProject.value ?: return
        val original = current.scenes.getOrNull(index) ?: return
        val duplicate = original.copy(
            id = java.util.UUID.randomUUID().toString(),
            sceneNumber = index + 2,
            title = "${original.title} (Copy)"
        )
        val updated = current.scenes.toMutableList().apply { add(index + 1, duplicate) }
            .mapIndexed { sceneIndex, item -> item.copy(sceneNumber = sceneIndex + 1) }
        persistScenes(current, updated)
        _selectedSceneIndex.value = index + 1
    }

    fun undoSceneChange() {
        val current = activeProject.value ?: return
        val history = sceneHistoryByProject[current.id] ?: return
        if (history.undo.isEmpty()) return
        val previous = history.undo.removeAt(history.undo.lastIndex)
        history.redo.add(current.scenes)
        persistSceneSnapshot(current, previous)
        syncSceneHistoryAvailability(current.id)
        _selectedSceneIndex.value = _selectedSceneIndex.value.coerceIn(0, (previous.size - 1).coerceAtLeast(0))
    }

    fun redoSceneChange() {
        val current = activeProject.value ?: return
        val history = sceneHistoryByProject[current.id] ?: return
        if (history.redo.isEmpty()) return
        val next = history.redo.removeAt(history.redo.lastIndex)
        history.undo.add(current.scenes)
        persistSceneSnapshot(current, next)
        syncSceneHistoryAvailability(current.id)
        _selectedSceneIndex.value = _selectedSceneIndex.value.coerceIn(0, (next.size - 1).coerceAtLeast(0))
    }

    fun deleteScene(sceneId: String) {
        val current = activeProject.value ?: return
        val list = current.scenes.filterNot { it.id == sceneId }
            .mapIndexed { idx, s -> s.copy(sceneNumber = idx + 1) }
        persistScenes(current, list)
        _selectedSceneIndex.value = _selectedSceneIndex.value.coerceIn(0, (list.size - 1).coerceAtLeast(0))
    }

    fun moveScene(index: Int, delta: Int) {
        val current = activeProject.value ?: return
        val target = index + delta
        if (index !in current.scenes.indices || target !in current.scenes.indices) return
        val mutable = current.scenes.toMutableList()
        val item = mutable.removeAt(index)
        mutable.add(target, item)
        val renumbered = mutable.mapIndexed { idx, s -> s.copy(sceneNumber = idx + 1) }
        persistScenes(current, renumbered)
        _selectedSceneIndex.value = target
    }

    private fun persistScenes(project: AnimeProject, scenes: List<AnimeScene>) {
        if (project.scenes == scenes) return
        val history = sceneHistoryByProject.getOrPut(project.id) { SceneHistory() }
        history.undo.add(project.scenes)
        if (history.undo.size > 30) history.undo.removeAt(0)
        history.redo.clear()
        syncSceneHistoryAvailability(project.id)
        persistSceneSnapshot(project, scenes)
    }

    private fun persistSceneSnapshot(project: AnimeProject, scenes: List<AnimeScene>) {
        viewModelScope.launch {
            repository.saveProject(project.copy(scenes = scenes))
        }
    }

    private fun syncSceneHistoryAvailability(projectId: String) {
        val history = sceneHistoryByProject[projectId]
        _canUndoScenes.value = history?.undo?.isNotEmpty() == true
        _canRedoScenes.value = history?.redo?.isNotEmpty() == true
    }

    fun pickCustomAsset(
        uri: Uri,
        kind: AssetKind,
        assetId: String,
        displayName: String,
        accentHex: String? = null,
        isCustomSlot: Boolean = false
    ) {
        viewModelScope.launch {
            val res = repository.setCustomAssetImage(uri, kind, assetId, displayName, accentHex, isCustomSlot)
            res.onSuccess {
                emitMessage("Updated $displayName with custom image")
            }.onFailure { err ->
                emitMessage("Could not load image (${err.localizedMessage ?: "invalid file"}). Using shonen fallback.")
            }
        }
    }

    fun addCustomCharacterSlot(
        name: String,
        accentHex: String,
        blueprint: ShonenCharacterBlueprint
    ) {
        viewModelScope.launch {
            repository.addCustomCharacterSlot(name, accentHex, blueprint)
                .onSuccess { emitMessage("Saved custom hero \"$name\"") }
                .onFailure { emitMessage("Could not save custom character: ${it.localizedMessage ?: "unknown error"}") }
        }
    }

    fun saveCustomCharacterBlueprint(
        characterId: String,
        name: String,
        accentHex: String,
        blueprint: ShonenCharacterBlueprint
    ) {
        viewModelScope.launch {
            repository.saveCustomCharacterBlueprint(characterId, name, accentHex, blueprint)
                .onSuccess {
                    assetManager.clearCaches()
                    _assetVersion.value = assetManager.version
                    emitMessage("Saved parts for $name")
                }
                .onFailure { emitMessage("Could not update custom character: ${it.localizedMessage ?: "unknown error"}") }
        }
    }

    fun resetCustomAsset(kind: AssetKind, assetId: String, displayName: String) {
        viewModelScope.launch {
            repository.resetCustomAsset(kind, assetId)
            emitMessage("Reset $displayName to built-in shonen starter")
        }
    }

    fun trimAssetCaches() {
        assetManager.trimMemory()
    }

    fun clearAssetCache() {
        assetManager.clearCaches()
        _assetVersion.value = assetManager.version
        emitMessage("Cleared cached previews and images")
    }

    fun saveApiKey(rawKey: String) {
        viewModelScope.launch {
            val ok = repository.saveApiKey(rawKey)
            if (ok) {
                emitMessage(if (rawKey.isBlank()) "API key cleared" else "API key saved & encrypted on-device")
                if (rawKey.isNotBlank()) {
                    attemptedModelDiscovery = true
                    refreshAvailableGeminiModels()
                }
            } else {
                emitMessage("Failed to encrypt API key on this device's Keystore")
            }
        }
    }

    fun clearApiKey() {
        viewModelScope.launch {
            repository.clearApiKey()
            emitMessage("API key removed")
        }
    }

    fun refreshAvailableGeminiModels() {
        modelDiscoveryJob?.cancel()
        val requestGeneration = ++modelDiscoveryGeneration
        _isDiscoveringModels.value = true
        _modelDiscoveryMessage.value = "Checking the model catalog for this API key…"
        modelDiscoveryJob = viewModelScope.launch {
            try {
                val result = repository.listAvailableGeminiModels()
                result.onSuccess { models ->
                    _availableGeminiModels.value = models
                    _modelDiscoveryMessage.value = if (models.isEmpty()) {
                        "The API returned no models with generateContent support for this key. You can still enter a supported model ID manually."
                    } else {
                        "${models.size} model(s) listed for generateContent. Quota, pricing, and regional access are set by your API project."
                    }
                }.onFailure { error ->
                    _modelDiscoveryMessage.value = error.localizedMessage ?: "Could not refresh the model catalog."
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } finally {
                if (requestGeneration == modelDiscoveryGeneration) {
                    _isDiscoveringModels.value = false
                }
            }
        }
    }

    fun setSelectedModel(modelId: String) {
        viewModelScope.launch {
            repository.setSelectedModel(modelId)
            emitMessage("Model set to ${modelId.trim()}")
        }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch { repository.setDarkTheme(enabled) }
    }

    fun setTtsMuted(muted: Boolean) {
        ttsController.setMuted(muted)
        viewModelScope.launch { repository.setTtsMuted(muted) }
    }

    fun setMaxChunks(count: Int) {
        viewModelScope.launch { repository.setMaxChunks(count) }
    }

    fun setExportResolution(resolution: ExportResolution) {
        _exportConfig.update { it.copy(resolution = resolution) }
    }

    fun setExportFps(fps: Int) {
        _exportConfig.update { it.copy(fps = fps.coerceIn(24, 30)) }
    }

    fun setExportDialogueAudio(enabled: Boolean) {
        _exportConfig.update { it.copy(includeDialogueAudio = enabled) }
    }

    fun exportVideo() {
        val project = activeProject.value
        if (project == null || project.scenes.isEmpty()) {
            emitMessage("No scenes to export yet")
            return
        }
        if (_exportState.value is ExportState.Exporting) return

        exportJob?.cancel()
        val config = _exportConfig.value
        ttsController.stop()

        exportJob = viewModelScope.launch {
            _exportState.value = ExportState.Exporting(0, 1, "Initializing MP4 encoder…")
            try {
                val result = videoExporter.export(
                    episodeTitle = project.title,
                    scenes = project.scenes,
                    config = config,
                    onProgress = { cur, total, msg ->
                        _exportState.value = ExportState.Exporting(cur, total, msg)
                    }
                )
                _exportState.value = result
                when (result) {
                    is ExportState.Success -> emitMessage("Exported ${result.displayName}")
                    is ExportState.Error -> emitMessage(result.message)
                    else -> Unit
                }
            } catch (_: CancellationException) {
                _exportState.value = ExportState.Idle
                emitMessage("Video export cancelled")
            }
        }
    }

    fun cancelExport() {
        exportJob?.cancel()
        exportJob = null
        _exportState.value = ExportState.Idle
    }

    fun resetExportState() {
        _exportState.value = ExportState.Idle
    }

    private fun emitMessage(message: String) {
        _snackbar.tryEmit(message)
    }

    override fun onCleared() {
        super.onCleared()
        ttsController.shutdown()
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val appCtx = context.applicationContext
            val db = AppDatabase.getInstance(appCtx)
            val settingsStore = SecureSettingsStore(appCtx)
            val packManifest = AnimePackLoader(appCtx).loadManifest()
            val assetManager = AnimeAssetManager(appCtx, packManifest)
            val extractor = DocumentTextExtractor(appCtx)
            val gemini = GeminiScriptService()
            val repo = AnimeRepository(db, settingsStore, assetManager, extractor, gemini)
            val renderer = AnimeStageRenderer(appCtx)
            val tts = AnimeTtsController(appCtx)
            val exporter = Mp4VideoExporter(appCtx, assetManager)
            return AnimeStudioViewModel(repo, renderer, tts, exporter) as T
        }
    }
}
