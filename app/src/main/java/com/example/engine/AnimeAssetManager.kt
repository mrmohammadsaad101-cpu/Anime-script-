package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.net.Uri
import android.util.LruCache
import com.example.R
import com.example.data.local.CustomAssetEntity
import com.example.model.AnimePackManifest
import com.example.model.AnimeScene
import com.example.model.AssetCacheStats
import com.example.model.AssetKind
import com.example.model.AssetMode
import com.example.model.AssetSource
import com.example.model.BackgroundAssetStatus
import com.example.model.BackgroundDefinition
import com.example.model.CameraMotion
import com.example.model.CharacterAction
import com.example.model.CharacterAssetStatus
import com.example.model.CharacterDefinition
import com.example.model.CharacterExpression
import com.example.model.StarterCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import kotlin.math.max
import kotlin.math.roundToInt

sealed interface ResolvedCharacterVisual {
    data class SingleBitmap(val bitmap: Bitmap, val source: AssetSource) : ResolvedCharacterVisual
    data class LayeredBitmaps(
        val hairBack: Bitmap?,
        val torso: Bitmap?,
        val head: Bitmap?,
        val eyesByExpression: Map<CharacterExpression, Bitmap>,
        val mouthClosed: Bitmap?,
        val mouthHalf: Bitmap?,
        val mouthOpen: Bitmap?,
        val hairFront: Bitmap?,
        val armsByAction: Map<CharacterAction, Bitmap>,
        val prop: Bitmap?
    ) : ResolvedCharacterVisual

    data class Builtin(
        val builtinId: String,
        val isFallback: Boolean,
        val accentHex: String,
        val blueprintOverride: ShonenCharacterBlueprint? = null
    ) : ResolvedCharacterVisual
}

sealed interface ResolvedBackgroundVisual {
    data class SingleBitmap(val bitmap: Bitmap, val source: AssetSource) : ResolvedBackgroundVisual
    data class LayeredBitmaps(
        val sky: Bitmap?,
        val far: Bitmap?,
        val mid: Bitmap?,
        val foreground: Bitmap?
    ) : ResolvedBackgroundVisual

    data class Builtin(val builtinId: String, val backdropBitmap: Bitmap?, val isFallback: Boolean) : ResolvedBackgroundVisual
}

class AnimeAssetManager(
    context: Context,
    val manifest: AnimePackManifest
) {
    private val appContext: Context = context.applicationContext
    private val customDir = File(appContext.filesDir, "custom_assets").apply { mkdirs() }

    private val fullCacheMaxKb: Int = run {
        val maxKb = (Runtime.getRuntime().maxMemory() / 1024L).toInt()
        (maxKb / 8).coerceIn(8 * 1024, 32 * 1024)
    }

    private val bitmapCache: LruCache<String, Bitmap> = object : LruCache<String, Bitmap>(fullCacheMaxKb) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

    private val thumbCacheMaxKb: Int = run {
        val maxKb = (Runtime.getRuntime().maxMemory() / 1024L).toInt()
        (maxKb / 16).coerceIn(4 * 1024, 12 * 1024)
    }

    private val thumbCache: LruCache<String, Bitmap> = object : LruCache<String, Bitmap>(thumbCacheMaxKb) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

    // Dedicated off-UI-thread renderer guarded by a mutex so mutable Paint/Path instances never race
    private val thumbMutex = Mutex()
    private val thumbRenderer: AnimeStageRenderer by lazy { AnimeStageRenderer(appContext) }

    private val _cacheStats = MutableStateFlow(AssetCacheStats())
    val cacheStats: StateFlow<AssetCacheStats> = _cacheStats.asStateFlow()

    private val manifestCharById: Map<String, CharacterDefinition> = manifest.characters.associateBy { it.id }
    private val manifestBgById: Map<String, BackgroundDefinition> = manifest.backgrounds.associateBy { it.id }

    @Volatile
    private var failedPaths: Set<String> = emptySet()

    @Volatile
    private var customOverrides: Map<String, CustomAssetEntity> = emptyMap()

    @Volatile
    var version: Long = 0L
        private set

    fun updateCustomOverrides(entities: List<CustomAssetEntity>) {
        customOverrides = entities.associateBy { it.key }
        thumbCache.evictAll()
        version++
        publishCacheStats()
    }

    fun getAllCharacters(): List<CharacterDefinition> {
        val map = linkedMapOf<String, CharacterDefinition>()
        manifest.characters.forEach { map[it.id] = it }
        customOverrides.values
            .filter { it.kind == AssetKind.CHARACTER.wireName && it.isCustomSlot && !map.containsKey(it.assetId) }
            .forEach { entity ->
                map[entity.assetId] = CharacterDefinition(
                    id = entity.assetId,
                    displayName = entity.displayName,
                    role = "Custom Hero",
                    accentHex = entity.accentHex ?: "#FF3B4E",
                    archetype = "Ally",
                    tags = listOf("custom", "hero"),
                    mode = AssetMode.SINGLE,
                    fallbackBuiltinId = StarterCatalog.CHAR_REN,
                    isCustomSlot = true
                )
            }
        return map.values.toList()
    }

    fun getAllBackgrounds(): List<BackgroundDefinition> = manifest.backgrounds

    fun buildCharacterStatuses(): List<CharacterAssetStatus> {
        return getAllCharacters().map { def ->
            val key = assetKey(AssetKind.CHARACTER, def.id)
            val override = customOverrides[key]
            if (override != null && override.filePath.isNotBlank()) {
                val file = File(override.filePath)
                if (file.exists() && file.canRead() && file.length() > 0L) {
                    return@map CharacterAssetStatus(def, AssetSource.CUSTOM, override.filePath)
                } else {
                    return@map CharacterAssetStatus(
                        def,
                        AssetSource.FALLBACK,
                        override.filePath,
                        "Custom image missing or unreadable; using built-in shonen starter."
                    )
                }
            }
            if (def.isCustomSlot && CharacterBlueprintCodec.decode(override?.blueprintJson) != null) {
                return@map CharacterAssetStatus(def, AssetSource.CUSTOM)
            }
            when (def.mode) {
                AssetMode.BUILTIN -> CharacterAssetStatus(def, AssetSource.STARTER)
                AssetMode.SINGLE -> {
                    val path = def.imagePath
                    if (path != null && resolvePackAssetPath(def.assetBaseDir, path) != null) {
                        CharacterAssetStatus(def, AssetSource.PACK)
                    } else {
                        CharacterAssetStatus(
                            def,
                            AssetSource.FALLBACK,
                            diagnosticNote = if (def.isCustomSlot) {
                                "No image picked yet; using built-in shonen starter."
                            } else {
                                "Pack file ${path ?: "(none)"} missing; using built-in starter."
                            }
                        )
                    }
                }
                AssetMode.LAYERED -> {
                    val layers = def.layers
                    val anyValid = layers != null && listOfNotNull(
                        layers.torso, layers.head, layers.hairFront, layers.hairBack
                    ).any { resolvePackAssetPath(def.assetBaseDir, it) != null }
                    if (anyValid) {
                        CharacterAssetStatus(def, AssetSource.PACK)
                    } else {
                        CharacterAssetStatus(
                            def,
                            AssetSource.FALLBACK,
                            diagnosticNote = "Layered pack files missing; using built-in starter."
                        )
                    }
                }
            }
        }
    }

    fun buildBackgroundStatuses(): List<BackgroundAssetStatus> {
        return getAllBackgrounds().map { def ->
            val key = assetKey(AssetKind.BACKGROUND, def.id)
            val override = customOverrides[key]
            if (override != null && override.filePath.isNotBlank()) {
                val file = File(override.filePath)
                if (file.exists() && file.canRead() && file.length() > 0L) {
                    return@map BackgroundAssetStatus(def, AssetSource.CUSTOM, override.filePath)
                } else {
                    return@map BackgroundAssetStatus(
                        def,
                        AssetSource.FALLBACK,
                        override.filePath,
                        "Custom background missing; using built-in shonen starter."
                    )
                }
            }
            when (def.mode) {
                AssetMode.BUILTIN -> BackgroundAssetStatus(def, AssetSource.STARTER)
                AssetMode.SINGLE -> {
                    val path = def.imagePath
                    if (path != null && resolvePackAssetPath(def.assetBaseDir, path) != null) {
                        BackgroundAssetStatus(def, AssetSource.PACK)
                    } else {
                        BackgroundAssetStatus(
                            def,
                            AssetSource.FALLBACK,
                            diagnosticNote = "Pack file ${path ?: "(none)"} missing; using built-in starter."
                        )
                    }
                }
                AssetMode.LAYERED -> {
                    val layers = def.layers
                    val anyValid = layers != null && listOfNotNull(
                        layers.sky, layers.far, layers.mid, layers.foreground
                    ).any { resolvePackAssetPath(def.assetBaseDir, it) != null }
                    if (anyValid) {
                        BackgroundAssetStatus(def, AssetSource.PACK)
                    } else {
                        BackgroundAssetStatus(
                            def,
                            AssetSource.FALLBACK,
                            diagnosticNote = "Layered pack files missing; using built-in starter."
                        )
                    }
                }
            }
        }
    }

    fun resolveCharacter(characterId: String): ResolvedCharacterVisual {
        val def = getCharacterDefinition(characterId)

        // 1. User-picked custom image
        val override = customOverrides[assetKey(AssetKind.CHARACTER, def.id)]
        if (override != null && override.filePath.isNotBlank()) {
            val bmp = loadFileBitmap(override.filePath, maxDim = 1024)
            if (bmp != null) return ResolvedCharacterVisual.SingleBitmap(bmp, AssetSource.CUSTOM)
            return ResolvedCharacterVisual.Builtin(def.fallbackBuiltinId, isFallback = true, accentHex = def.accentHex)
        }

        val savedBlueprint = if (def.isCustomSlot) {
            CharacterBlueprintCodec.decode(override?.blueprintJson)
        } else null
        if (savedBlueprint != null) {
            return ResolvedCharacterVisual.Builtin(
                def.fallbackBuiltinId,
                isFallback = false,
                accentHex = def.accentHex,
                blueprintOverride = savedBlueprint
            )
        }

        // 2. Drop-in project pack
        when (def.mode) {
            AssetMode.SINGLE -> {
                val bmp = def.imagePath?.let { loadPackBitmap(def.assetBaseDir, it, maxDim = 1024) }
                if (bmp != null) return ResolvedCharacterVisual.SingleBitmap(bmp, AssetSource.PACK)
                return ResolvedCharacterVisual.Builtin(def.fallbackBuiltinId, isFallback = true, accentHex = def.accentHex)
            }
            AssetMode.LAYERED -> {
                val layers = def.layers
                if (layers != null) {
                    val resolved = ResolvedCharacterVisual.LayeredBitmaps(
                        hairBack = layers.hairBack?.let { loadPackBitmap(def.assetBaseDir, it, 1024) },
                        torso = layers.torso?.let { loadPackBitmap(def.assetBaseDir, it, 1024) },
                        head = layers.head?.let { loadPackBitmap(def.assetBaseDir, it, 1024) },
                        eyesByExpression = layers.eyesByExpression.mapNotNull { (k, v) ->
                            loadPackBitmap(def.assetBaseDir, v, 1024)?.let { k to it }
                        }.toMap(),
                        mouthClosed = layers.mouthClosed?.let { loadPackBitmap(def.assetBaseDir, it, 1024) },
                        mouthHalf = layers.mouthHalf?.let { loadPackBitmap(def.assetBaseDir, it, 1024) },
                        mouthOpen = layers.mouthOpen?.let { loadPackBitmap(def.assetBaseDir, it, 1024) },
                        hairFront = layers.hairFront?.let { loadPackBitmap(def.assetBaseDir, it, 1024) },
                        armsByAction = layers.armsByAction.mapNotNull { (k, v) ->
                            loadPackBitmap(def.assetBaseDir, v, 1024)?.let { k to it }
                        }.toMap(),
                        prop = layers.prop?.let { loadPackBitmap(def.assetBaseDir, it, 1024) }
                    )
                    if (resolved.torso != null || resolved.head != null || resolved.hairFront != null) {
                        return resolved
                    }
                }
                return ResolvedCharacterVisual.Builtin(def.fallbackBuiltinId, isFallback = true, accentHex = def.accentHex)
            }
            AssetMode.BUILTIN -> {
                return ResolvedCharacterVisual.Builtin(def.fallbackBuiltinId, isFallback = false, accentHex = def.accentHex)
            }
        }
    }

    fun resolveBackground(backgroundId: String): ResolvedBackgroundVisual {
        val def = manifestBgById[backgroundId] ?: StarterCatalog.defaultBackgrounds.first()

        // 1. User-picked custom image
        val override = customOverrides[assetKey(AssetKind.BACKGROUND, def.id)]
        if (override != null && override.filePath.isNotBlank()) {
            val bmp = loadFileBitmap(override.filePath, maxDim = 1440)
            if (bmp != null) return ResolvedBackgroundVisual.SingleBitmap(bmp, AssetSource.CUSTOM)
            return ResolvedBackgroundVisual.Builtin(
                def.fallbackBuiltinId,
                loadBuiltinBackdrop(def.fallbackBuiltinId),
                isFallback = true
            )
        }

        // 2. Drop-in project pack
        when (def.mode) {
            AssetMode.SINGLE -> {
                val bmp = def.imagePath?.let { loadPackBitmap(def.assetBaseDir, it, maxDim = 1440) }
                if (bmp != null) return ResolvedBackgroundVisual.SingleBitmap(bmp, AssetSource.PACK)
                return ResolvedBackgroundVisual.Builtin(
                    def.fallbackBuiltinId,
                    loadBuiltinBackdrop(def.fallbackBuiltinId),
                    isFallback = true
                )
            }
            AssetMode.LAYERED -> {
                val layers = def.layers
                if (layers != null) {
                    val resolved = ResolvedBackgroundVisual.LayeredBitmaps(
                        sky = layers.sky?.let { loadPackBitmap(def.assetBaseDir, it, 1440) },
                        far = layers.far?.let { loadPackBitmap(def.assetBaseDir, it, 1440) },
                        mid = layers.mid?.let { loadPackBitmap(def.assetBaseDir, it, 1440) },
                        foreground = layers.foreground?.let { loadPackBitmap(def.assetBaseDir, it, 1440) }
                    )
                    if (resolved.sky != null || resolved.far != null || resolved.mid != null || resolved.foreground != null) {
                        return resolved
                    }
                }
                return ResolvedBackgroundVisual.Builtin(
                    def.fallbackBuiltinId,
                    loadBuiltinBackdrop(def.fallbackBuiltinId),
                    isFallback = true
                )
            }
            AssetMode.BUILTIN -> {
                return ResolvedBackgroundVisual.Builtin(
                    def.fallbackBuiltinId,
                    loadBuiltinBackdrop(def.fallbackBuiltinId),
                    isFallback = false
                )
            }
        }
    }

    // --- Asynchronous LRU Thumbnail Cache ---

    private fun charThumbKey(characterId: String, accentHex: String, widthPx: Int, heightPx: Int): String =
        "tc:$characterId:$accentHex:${widthPx}x${heightPx}"

    private fun bgThumbKey(backgroundId: String, widthPx: Int, heightPx: Int): String =
        "tb:$backgroundId:${widthPx}x${heightPx}"

    fun getCachedCharacterThumbnail(
        characterId: String,
        accentHex: String = getCharacterDefinition(characterId).accentHex,
        widthPx: Int = DEFAULT_CHAR_THUMB_PX,
        heightPx: Int = DEFAULT_CHAR_THUMB_PX
    ): Bitmap? = thumbCache.get(charThumbKey(characterId, accentHex, widthPx, heightPx))

    suspend fun getOrRenderCharacterThumbnail(
        characterId: String,
        accentHex: String = getCharacterDefinition(characterId).accentHex,
        widthPx: Int = DEFAULT_CHAR_THUMB_PX,
        heightPx: Int = DEFAULT_CHAR_THUMB_PX
    ): Bitmap? {
        val key = charThumbKey(characterId, accentHex, widthPx, heightPx)
        thumbCache.get(key)?.let { return it }
        return withContext(Dispatchers.Default) {
            thumbMutex.withLock {
                thumbCache.get(key)?.let { return@withLock it }
                val startVersion = version
                runCatching {
                    val bmp = Bitmap.createBitmap(widthPx.coerceAtLeast(32), heightPx.coerceAtLeast(32), Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bmp)
                    thumbRenderer.drawCharacterPortrait(
                        canvas = canvas,
                        width = bmp.width.toFloat(),
                        height = bmp.height.toFloat(),
                        characterId = characterId,
                        assetManager = this@AnimeAssetManager,
                        accentHex = accentHex
                    )
                    if (version == startVersion) {
                        thumbCache.put(key, bmp)
                        publishCacheStats()
                    }
                    bmp
                }.getOrNull()
            }
        }
    }

    fun getCachedBackgroundThumbnail(
        backgroundId: String,
        widthPx: Int = DEFAULT_BG_THUMB_W,
        heightPx: Int = DEFAULT_BG_THUMB_H
    ): Bitmap? = thumbCache.get(bgThumbKey(backgroundId, widthPx, heightPx))

    suspend fun getOrRenderBackgroundThumbnail(
        backgroundId: String,
        widthPx: Int = DEFAULT_BG_THUMB_W,
        heightPx: Int = DEFAULT_BG_THUMB_H
    ): Bitmap? {
        val key = bgThumbKey(backgroundId, widthPx, heightPx)
        thumbCache.get(key)?.let { return it }
        return withContext(Dispatchers.Default) {
            thumbMutex.withLock {
                thumbCache.get(key)?.let { return@withLock it }
                val startVersion = version
                runCatching {
                    val bmp = Bitmap.createBitmap(widthPx.coerceAtLeast(64), heightPx.coerceAtLeast(36), Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bmp)
                    val previewScene = AnimeScene(
                        id = "bg_thumb_$backgroundId",
                        sceneNumber = 1,
                        title = "",
                        durationSec = 4f,
                        backgroundId = backgroundId,
                        cameraMotion = CameraMotion.STATIC,
                        speedLines = false,
                        characters = emptyList()
                    )
                    thumbRenderer.drawFrame(
                        canvas = canvas,
                        width = bmp.width.toFloat(),
                        height = bmp.height.toFloat(),
                        state = StageFrameState(
                            scene = previewScene,
                            sceneElapsedSec = 0f,
                            globalElapsedSec = 1.2f,
                            isPlaying = false,
                            showDialogueBanner = false,
                            showSceneBadge = false
                        ),
                        assetManager = this@AnimeAssetManager
                    )
                    if (version == startVersion) {
                        thumbCache.put(key, bmp)
                        publishCacheStats()
                    }
                    bmp
                }.getOrNull()
            }
        }
    }

    fun getCacheStats(): AssetCacheStats = AssetCacheStats(
        fullImageCount = bitmapCache.snapshot().size,
        thumbnailCount = thumbCache.snapshot().size,
        approxMemoryKb = bitmapCache.size() + thumbCache.size()
    )

    private fun publishCacheStats() {
        _cacheStats.value = getCacheStats()
    }

    fun trimMemory() {
        thumbCache.evictAll()
        bitmapCache.trimToSize(fullCacheMaxKb / 2)
        publishCacheStats()
    }

    fun clearCaches() {
        thumbCache.evictAll()
        bitmapCache.evictAll()
        failedPaths = emptySet()
        version++
        publishCacheStats()
    }

    suspend fun importPickedImage(uri: Uri, kind: AssetKind, assetId: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val maxDim = if (kind == AssetKind.BACKGROUND) 1440 else 1024
                val decoded = decodeSampledFromStream(
                    open = { appContext.contentResolver.openInputStream(uri) },
                    maxDim = maxDim
                ) ?: throw IllegalArgumentException("Selected file is not a supported image.")

                val safeId = assetId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                val target = File(customDir, "${kind.wireName}_${safeId}_${System.currentTimeMillis()}.png")
                FileOutputStream(target).use { out ->
                    val ok = decoded.compress(Bitmap.CompressFormat.PNG, 95, out)
                    if (!ok) throw IllegalStateException("Failed to save custom image.")
                }
                bitmapCache.put("file:${target.absolutePath}", decoded)
                failedPaths = failedPaths - "file:${target.absolutePath}"
                thumbCache.evictAll()
                publishCacheStats()
                target.absolutePath
            }
        }

    fun deleteLocalFile(filePath: String?) {
        if (filePath.isNullOrBlank()) return
        bitmapCache.remove("file:$filePath")
        thumbCache.evictAll()
        publishCacheStats()
        runCatching { File(filePath).delete() }
    }

    fun getCharacterBlueprint(characterId: String): ShonenCharacterBlueprint? =
        CharacterBlueprintCodec.decode(customOverrides[assetKey(AssetKind.CHARACTER, characterId)]?.blueprintJson)

    fun getCharacterDefinition(characterId: String): CharacterDefinition {
        manifestCharById[characterId]?.let { return it }
        val custom = customOverrides[assetKey(AssetKind.CHARACTER, characterId)]
        if (custom != null && custom.isCustomSlot) {
            return CharacterDefinition(
                id = custom.assetId,
                displayName = custom.displayName,
                role = "Custom Hero",
                accentHex = custom.accentHex ?: "#FF3B4E",
                archetype = "Ally",
                tags = listOf("custom", "hero"),
                mode = AssetMode.SINGLE,
                fallbackBuiltinId = StarterCatalog.CHAR_REN,
                isCustomSlot = true
            )
        }
        return StarterCatalog.defaultCharacters.first()
    }

    private fun loadBuiltinBackdrop(builtinId: String): Bitmap? {
        val resId = when (builtinId) {
            StarterCatalog.BG_ROOFTOP -> R.drawable.img_bg_rooftop_sunset_1797527416463
            StarterCatalog.BG_DOJO -> R.drawable.img_bg_dojo_arena_1797527416809
            StarterCatalog.BG_CYBER -> R.drawable.img_bg_cyber_alley_1797527419684
            StarterCatalog.BG_CLIFF -> R.drawable.img_bg_storm_cliff_1797527418375
            else -> return null
        }
        val cacheKey = "res:$resId"
        bitmapCache.get(cacheKey)?.let { return it }
        return runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(appContext.resources, resId, opts)
            opts.inSampleSize = computeSampleSize(opts.outWidth, opts.outHeight, 1440)
            opts.inJustDecodeBounds = false
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888
            BitmapFactory.decodeResource(appContext.resources, resId, opts)?.also {
                bitmapCache.put(cacheKey, it)
                publishCacheStats()
            }
        }.getOrNull()
    }

    private fun loadPackBitmap(baseDir: String, relativePath: String, maxDim: Int): Bitmap? {
        val cleanRel = relativePath.trim().replace('\\', '/').trimStart('/')
        if (cleanRel.isEmpty() || cleanRel.contains("..")) return null
        val candidates = if (baseDir.isNotBlank()) {
            listOf("${AnimePackLoader.PACK_ROOT}/$baseDir/$cleanRel", "${AnimePackLoader.PACK_ROOT}/$cleanRel")
        } else {
            listOf("${AnimePackLoader.PACK_ROOT}/$cleanRel")
        }

        for (fullPath in candidates) {
            val cacheKey = "asset:$fullPath"
            bitmapCache.get(cacheKey)?.let { return it }
            if (cacheKey in failedPaths) continue
            val bmp = decodeSampledFromStream(
                open = { runCatching { appContext.assets.open(fullPath) }.getOrNull() },
                maxDim = maxDim
            )
            if (bmp != null) {
                bitmapCache.put(cacheKey, bmp)
                publishCacheStats()
                return bmp
            } else {
                failedPaths = failedPaths + cacheKey
            }
        }
        return null
    }

    private fun resolvePackAssetPath(baseDir: String, relativePath: String): String? {
        val cleanRel = relativePath.trim().replace('\\', '/').trimStart('/')
        if (cleanRel.isEmpty() || cleanRel.contains("..")) return null
        val candidates = if (baseDir.isNotBlank()) {
            listOf("${AnimePackLoader.PACK_ROOT}/$baseDir/$cleanRel", "${AnimePackLoader.PACK_ROOT}/$cleanRel")
        } else {
            listOf("${AnimePackLoader.PACK_ROOT}/$cleanRel")
        }
        return candidates.firstOrNull { fullPath ->
            runCatching {
                appContext.assets.open(fullPath).close()
                true
            }.getOrDefault(false)
        }
    }

    private fun loadFileBitmap(filePath: String, maxDim: Int): Bitmap? {
        val cacheKey = "file:$filePath"
        bitmapCache.get(cacheKey)?.let { return it }
        if (cacheKey in failedPaths) return null
        val file = File(filePath)
        if (!file.exists() || !file.canRead()) {
            failedPaths = failedPaths + cacheKey
            return null
        }
        val bmp = decodeSampledFromStream(
            open = { runCatching { file.inputStream() }.getOrNull() },
            maxDim = maxDim
        )
        if (bmp != null) {
            bitmapCache.put(cacheKey, bmp)
            publishCacheStats()
        } else {
            failedPaths = failedPaths + cacheKey
        }
        return bmp
    }

    private fun decodeSampledFromStream(open: () -> InputStream?, maxDim: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            open()?.use { BitmapFactory.decodeStream(it, null, bounds) } ?: return null
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            val opts = BitmapFactory.Options().apply {
                inSampleSize = computeSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = open()?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null
            val longest = max(raw.width, raw.height)
            if (longest > maxDim) {
                val ratio = maxDim.toFloat() / longest.toFloat()
                val scaled = Bitmap.createScaledBitmap(
                    raw,
                    (raw.width * ratio).roundToInt().coerceAtLeast(1),
                    (raw.height * ratio).roundToInt().coerceAtLeast(1),
                    true
                )
                if (scaled !== raw) raw.recycle()
                scaled
            } else raw
        } catch (_: OutOfMemoryError) {
            trimMemory()
            null
        } catch (_: Throwable) {
            null
        }
    }

    private fun computeSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var sample = 1
        var w = width
        var h = height
        while (w / 2 >= maxDim && h / 2 >= maxDim) {
            w /= 2
            h /= 2
            sample *= 2
        }
        return sample
    }

    companion object {
        const val DEFAULT_CHAR_THUMB_PX = 240
        const val DEFAULT_BG_THUMB_W = 320
        const val DEFAULT_BG_THUMB_H = 180

        fun assetKey(kind: AssetKind, assetId: String): String = "${kind.wireName}:$assetId"
    }
}
