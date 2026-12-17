package com.example.engine

import android.content.Context
import com.example.model.AnimePackManifest
import com.example.model.AssetMode
import com.example.model.BackgroundDefinition
import com.example.model.BackgroundLayerPaths
import com.example.model.CharacterAction
import com.example.model.CharacterDefinition
import com.example.model.CharacterExpression
import com.example.model.CharacterLayerPaths
import com.example.model.LoadedPackSummary
import com.example.model.StarterCatalog
import org.json.JSONArray
import org.json.JSONObject

class AnimePackLoader(private val context: Context) {

    fun loadManifest(): AnimePackManifest {
        val warnings = mutableListOf<String>()
        val loadedPacks = mutableListOf<LoadedPackSummary>()
        val visitedPaths = linkedSetOf<String>()

        val starterCharById = StarterCatalog.defaultCharacters.associateBy { it.id }
        val starterBgById = StarterCatalog.defaultBackgrounds.associateBy { it.id }

        val mergedChars = linkedMapOf<String, CharacterDefinition>()
        StarterCatalog.defaultCharacters.forEach { mergedChars[it.id] = it }

        val mergedBgs = linkedMapOf<String, BackgroundDefinition>()
        StarterCatalog.defaultBackgrounds.forEach { mergedBgs[it.id] = it }

        var rootPackId = StarterCatalog.CORE_PACK_ID
        var rootPackName = "Shonen Starter Pack"
        var rootVersion = "2.0.0"
        var rootStyle = "strict_shonen_anime"
        var rootLoaded = false

        // 1. Load root manifest and any declared "includes"
        val pendingIncludes = ArrayDeque<String>()
        if (assetFileExists(MANIFEST_PATH)) {
            visitedPaths.add(MANIFEST_PATH)
            val rootResult = parsePackFile(
                fullAssetPath = MANIFEST_PATH,
                baseDir = "",
                starterCharById = starterCharById,
                starterBgById = starterBgById,
                warnings = warnings
            )
            if (rootResult != null) {
                rootLoaded = true
                rootPackId = rootResult.packId
                rootPackName = rootResult.packName
                rootVersion = rootResult.version
                rootStyle = rootResult.style
                rootResult.characters.forEach { mergedChars[it.id] = it }
                rootResult.backgrounds.forEach { mergedBgs[it.id] = it }
                loadedPacks.add(rootResult.summary)
                rootResult.includes.forEach { rel ->
                    resolveRelativePackPath("", rel)?.let { pendingIncludes.addLast(it) }
                        ?: warnings.add("Ignored invalid include path \"$rel\" in $MANIFEST_PATH.")
                }
            }
        } else {
            warnings.add("assets/$MANIFEST_PATH not found; using built-in shonen starter catalog.")
        }

        // Drain recursive includes safely
        while (pendingIncludes.isNotEmpty()) {
            val includePath = pendingIncludes.removeFirst()
            if (!visitedPaths.add(includePath)) continue
            if (!assetFileExists(includePath)) {
                warnings.add("Included pack file assets/$includePath not found; skipped.")
                continue
            }
            val baseDir = computeBaseDir(includePath)
            val res = parsePackFile(includePath, baseDir, starterCharById, starterBgById, warnings)
            if (res != null) {
                res.characters.forEach { mergedChars[it.id] = it }
                res.backgrounds.forEach { mergedBgs[it.id] = it }
                loadedPacks.add(res.summary)
                res.includes.forEach { rel ->
                    resolveRelativePackPath(baseDir, rel)?.let { pendingIncludes.addLast(it) }
                }
            }
        }

        // 2. Auto-discover any *.json packs inside assets/anime_pack/packs/
        val packDirEntries = runCatching { context.assets.list(PACKS_SUBDIR).orEmpty().sorted() }
            .getOrDefault(emptyList())
        for (entry in packDirEntries) {
            if (!entry.endsWith(".json", ignoreCase = true)) continue
            val fullPath = "$PACKS_SUBDIR/$entry"
            if (!visitedPaths.add(fullPath)) continue
            if (!assetFileExists(fullPath)) continue
            val res = parsePackFile(fullPath, "packs", starterCharById, starterBgById, warnings)
            if (res != null) {
                res.characters.forEach { mergedChars[it.id] = it }
                res.backgrounds.forEach { mergedBgs[it.id] = it }
                loadedPacks.add(res.summary)
            }
        }

        // 3. Auto-discover grouped subfolders: assets/anime_pack/<folder>/manifest.json
        val rootEntries = runCatching { context.assets.list(PACK_ROOT).orEmpty().sorted() }
            .getOrDefault(emptyList())
        val reservedDirs = setOf("packs", "characters", "backgrounds")
        for (entry in rootEntries) {
            if (entry in reservedDirs || entry.contains('.')) continue
            val subManifest = "$PACK_ROOT/$entry/manifest.json"
            if (!visitedPaths.add(subManifest)) continue
            if (!assetFileExists(subManifest)) continue
            val res = parsePackFile(subManifest, entry, starterCharById, starterBgById, warnings)
            if (res != null) {
                res.characters.forEach { mergedChars[it.id] = it }
                res.backgrounds.forEach { mergedBgs[it.id] = it }
                loadedPacks.add(res.summary)
                res.includes.forEach { rel ->
                    val inc = resolveRelativePackPath(entry, rel)
                    if (inc != null && visitedPaths.add(inc) && assetFileExists(inc)) {
                        val incRes = parsePackFile(inc, computeBaseDir(inc), starterCharById, starterBgById, warnings)
                        if (incRes != null) {
                            incRes.characters.forEach { mergedChars[it.id] = it }
                            incRes.backgrounds.forEach { mergedBgs[it.id] = it }
                            loadedPacks.add(incRes.summary)
                        }
                    }
                }
            }
        }

        return AnimePackManifest(
            packId = rootPackId,
            packName = rootPackName,
            version = rootVersion,
            style = rootStyle,
            characters = mergedChars.values.toList(),
            backgrounds = mergedBgs.values.toList(),
            loadedPacks = loadedPacks,
            warnings = warnings,
            loadedFromAssets = rootLoaded || loadedPacks.isNotEmpty()
        )
    }

    private data class ParsedPackFile(
        val packId: String,
        val packName: String,
        val version: String,
        val style: String,
        val characters: List<CharacterDefinition>,
        val backgrounds: List<BackgroundDefinition>,
        val includes: List<String>,
        val summary: LoadedPackSummary
    )

    private fun parsePackFile(
        fullAssetPath: String,
        baseDir: String,
        starterCharById: Map<String, CharacterDefinition>,
        starterBgById: Map<String, BackgroundDefinition>,
        warnings: MutableList<String>
    ): ParsedPackFile? {
        val raw = runCatching {
            context.assets.open(fullAssetPath).bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.getOrElse { err ->
            warnings.add("Could not read assets/$fullAssetPath (${err.localizedMessage ?: "I/O error"}). Skipped.")
            return null
        }

        return runCatching {
            val root = JSONObject(raw)
            val fallbackId = fullAssetPath.removePrefix("$PACK_ROOT/").removeSuffix(".json")
                .replace('/', '_').ifBlank { StarterCatalog.CORE_PACK_ID }
            val packId = root.optString("packId", fallbackId).ifBlank { fallbackId }
            val packName = root.optString("packName", packId).ifBlank { packId }
            val version = root.optString("version", "1.0.0").ifBlank { "1.0.0" }
            val style = root.optString("style", "strict_shonen_anime").ifBlank { "strict_shonen_anime" }

            val chars = parseCharacters(
                array = root.optJSONArray("characters"),
                packId = packId,
                baseDir = baseDir,
                starterById = starterCharById,
                sourcePath = fullAssetPath,
                warnings = warnings
            )
            val bgs = parseBackgrounds(
                array = root.optJSONArray("backgrounds"),
                packId = packId,
                baseDir = baseDir,
                starterById = starterBgById,
                sourcePath = fullAssetPath,
                warnings = warnings
            )
            val includes = parseStringList(root.optJSONArray("includes"))

            ParsedPackFile(
                packId = packId,
                packName = packName,
                version = version,
                style = style,
                characters = chars,
                backgrounds = bgs,
                includes = includes,
                summary = LoadedPackSummary(
                    packId = packId,
                    packName = packName,
                    version = version,
                    sourcePath = "assets/$fullAssetPath",
                    characterCount = chars.size,
                    backgroundCount = bgs.size
                )
            )
        }.getOrElse { err ->
            warnings.add("Failed to parse assets/$fullAssetPath (${err.localizedMessage ?: "invalid JSON"}). Skipped.")
            null
        }
    }

    private fun parseCharacters(
        array: JSONArray?,
        packId: String,
        baseDir: String,
        starterById: Map<String, CharacterDefinition>,
        sourcePath: String,
        warnings: MutableList<String>
    ): List<CharacterDefinition> {
        if (array == null) return emptyList()
        val list = mutableListOf<CharacterDefinition>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = obj.optString("id", "").trim()
            if (id.isEmpty()) {
                warnings.add("Skipped character entry #$i with empty id in $sourcePath.")
                continue
            }
            val existing = starterById[id]
            val displayName = obj.optString("displayName", existing?.displayName ?: id).ifBlank { existing?.displayName ?: id }
            val role = obj.optString("role", existing?.role ?: "Shonen Fighter").ifBlank { existing?.role ?: "Shonen Fighter" }
            val accent = obj.optString("accentHex", existing?.accentHex ?: "#FF3B4E").ifBlank { existing?.accentHex ?: "#FF3B4E" }
            val archetype = obj.optString("archetype", existing?.archetype ?: "Striker").ifBlank { existing?.archetype ?: "Striker" }
            val parsedTags = parseStringList(obj.optJSONArray("tags"))
            val tags = if (parsedTags.isNotEmpty()) parsedTags else existing?.tags.orEmpty()
            val mode = AssetMode.fromWire(obj.optString("mode", existing?.mode?.wireName ?: "builtin"))
            val imagePath = obj.optString("imagePath", "").trim().takeIf { it.isNotEmpty() }
            val fallbackId = obj.optString("fallbackBuiltinId", existing?.fallbackBuiltinId ?: StarterCatalog.CHAR_REN)
                .ifBlank { existing?.fallbackBuiltinId ?: StarterCatalog.CHAR_REN }
            val voicePitch = obj.optDouble("voicePitch", existing?.voicePitch?.toDouble() ?: 1.0)
                .toFloat().coerceIn(0.6f, 1.6f)
            val voiceRate = obj.optDouble("voiceRate", existing?.voiceRate?.toDouble() ?: 1.0)
                .toFloat().coerceIn(0.6f, 1.5f)
            val layers = obj.optJSONObject("layers")?.let { parseCharacterLayers(it) }

            list.add(
                CharacterDefinition(
                    id = id,
                    displayName = displayName,
                    role = role,
                    accentHex = accent,
                    archetype = archetype,
                    tags = tags,
                    packId = packId,
                    assetBaseDir = baseDir,
                    mode = mode,
                    imagePath = imagePath,
                    layers = layers,
                    fallbackBuiltinId = fallbackId,
                    voicePitch = voicePitch,
                    voiceRate = voiceRate
                )
            )
        }
        return list
    }

    private fun parseCharacterLayers(obj: JSONObject): CharacterLayerPaths {
        val eyes = mutableMapOf<CharacterExpression, String>()
        obj.optJSONObject("eyesByExpression")?.let { eyesObj ->
            CharacterExpression.entries.forEach { expr ->
                val p = eyesObj.optString(expr.wireName, "").trim()
                if (p.isNotEmpty()) eyes[expr] = p
            }
        }
        val arms = mutableMapOf<CharacterAction, String>()
        obj.optJSONObject("armsByAction")?.let { armsObj ->
            CharacterAction.entries.forEach { act ->
                val p = armsObj.optString(act.wireName, "").trim()
                if (p.isNotEmpty()) arms[act] = p
            }
        }
        return CharacterLayerPaths(
            hairBack = obj.optString("hairBack", "").trim().takeIf { it.isNotEmpty() },
            torso = obj.optString("torso", "").trim().takeIf { it.isNotEmpty() },
            head = obj.optString("head", "").trim().takeIf { it.isNotEmpty() },
            eyesByExpression = eyes,
            mouthClosed = obj.optString("mouthClosed", "").trim().takeIf { it.isNotEmpty() },
            mouthHalf = obj.optString("mouthHalf", "").trim().takeIf { it.isNotEmpty() },
            mouthOpen = obj.optString("mouthOpen", "").trim().takeIf { it.isNotEmpty() },
            hairFront = obj.optString("hairFront", "").trim().takeIf { it.isNotEmpty() },
            armsByAction = arms,
            prop = obj.optString("prop", "").trim().takeIf { it.isNotEmpty() }
        )
    }

    private fun parseBackgrounds(
        array: JSONArray?,
        packId: String,
        baseDir: String,
        starterById: Map<String, BackgroundDefinition>,
        sourcePath: String,
        warnings: MutableList<String>
    ): List<BackgroundDefinition> {
        if (array == null) return emptyList()
        val list = mutableListOf<BackgroundDefinition>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = obj.optString("id", "").trim()
            if (id.isEmpty()) {
                warnings.add("Skipped background entry #$i with empty id in $sourcePath.")
                continue
            }
            val existing = starterById[id]
            val displayName = obj.optString("displayName", existing?.displayName ?: id).ifBlank { existing?.displayName ?: id }
            val mood = obj.optString("mood", existing?.mood ?: "dramatic").ifBlank { existing?.mood ?: "dramatic" }
            val category = obj.optString("category", existing?.category ?: "Urban").ifBlank { existing?.category ?: "Urban" }
            val parsedTags = parseStringList(obj.optJSONArray("tags"))
            val tags = if (parsedTags.isNotEmpty()) parsedTags else existing?.tags.orEmpty()
            val mode = AssetMode.fromWire(obj.optString("mode", existing?.mode?.wireName ?: "builtin"))
            val imagePath = obj.optString("imagePath", "").trim().takeIf { it.isNotEmpty() }
            val fallbackId = obj.optString("fallbackBuiltinId", existing?.fallbackBuiltinId ?: StarterCatalog.BG_ROOFTOP)
                .ifBlank { existing?.fallbackBuiltinId ?: StarterCatalog.BG_ROOFTOP }
            val layers = obj.optJSONObject("layers")?.let { lObj ->
                BackgroundLayerPaths(
                    sky = lObj.optString("sky", "").trim().takeIf { it.isNotEmpty() },
                    far = lObj.optString("far", "").trim().takeIf { it.isNotEmpty() },
                    mid = lObj.optString("mid", "").trim().takeIf { it.isNotEmpty() },
                    foreground = lObj.optString("foreground", "").trim().takeIf { it.isNotEmpty() }
                )
            }
            list.add(
                BackgroundDefinition(
                    id = id,
                    displayName = displayName,
                    mood = mood,
                    category = category,
                    tags = tags,
                    packId = packId,
                    assetBaseDir = baseDir,
                    mode = mode,
                    imagePath = imagePath,
                    layers = layers,
                    fallbackBuiltinId = fallbackId
                )
            )
        }
        return list
    }

    private fun parseStringList(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        val out = mutableListOf<String>()
        for (i in 0 until array.length()) {
            val s = array.optString(i, "").trim()
            if (s.isNotEmpty()) out.add(s)
        }
        return out
    }

    private fun resolveRelativePackPath(baseDir: String, rawRelative: String): String? {
        val clean = rawRelative.trim().replace('\\', '/').trimStart('/')
        if (clean.isEmpty() || clean.contains("..")) return null
        return if (baseDir.isBlank()) {
            "$PACK_ROOT/$clean"
        } else {
            val candidate = "$PACK_ROOT/$baseDir/$clean"
            if (assetFileExists(candidate)) candidate else "$PACK_ROOT/$clean"
        }
    }

    private fun computeBaseDir(fullAssetPath: String): String {
        val rel = fullAssetPath.removePrefix("$PACK_ROOT/").trimStart('/')
        val slash = rel.lastIndexOf('/')
        return if (slash <= 0) "" else rel.substring(0, slash)
    }

    private fun assetFileExists(fullAssetPath: String): Boolean {
        return runCatching {
            context.assets.open(fullAssetPath).use { true }
        }.getOrDefault(false)
    }

    companion object {
        const val PACK_ROOT = "anime_pack"
        const val PACKS_SUBDIR = "$PACK_ROOT/packs"
        const val MANIFEST_PATH = "$PACK_ROOT/manifest.json"
    }
}
