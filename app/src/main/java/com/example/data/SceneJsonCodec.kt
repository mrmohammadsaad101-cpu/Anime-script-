package com.example.data

import com.example.model.AnimeScene
import com.example.model.BackgroundDefinition
import com.example.model.CameraMotion
import com.example.model.CharacterAction
import com.example.model.CharacterDefinition
import com.example.model.CharacterExpression
import com.example.model.SceneCharacter
import com.example.model.StagePosition
import com.example.model.StarterCatalog
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

object SceneJsonCodec {

    fun encodeScenes(scenes: List<AnimeScene>): String {
        val array = JSONArray()
        scenes.forEach { scene ->
            val obj = JSONObject().apply {
                put("id", scene.id)
                put("sceneNumber", scene.sceneNumber)
                put("title", scene.title)
                put("durationSec", scene.clampedDuration().toDouble())
                put("backgroundId", scene.backgroundId)
                put("cameraMotion", scene.cameraMotion.wireName)
                put("speedLines", scene.speedLines)
                val chars = JSONArray()
                scene.characters.forEach { ch ->
                    chars.put(
                        JSONObject().apply {
                            put("id", ch.id)
                            put("characterId", ch.characterId)
                            put("position", ch.position.wireName)
                            put("expression", ch.expression.wireName)
                            put("action", ch.action.wireName)
                            put("dialogueLine", ch.dialogueLine)
                        }
                    )
                }
                put("characters", chars)
            }
            array.put(obj)
        }
        return array.toString()
    }

    fun decodeScenes(
        json: String,
        availableCharacterIds: Set<String> = StarterCatalog.defaultCharacters.map { it.id }.toSet(),
        availableBackgroundIds: Set<String> = StarterCatalog.defaultBackgrounds.map { it.id }.toSet(),
        characterCatalog: List<CharacterDefinition> = StarterCatalog.defaultCharacters,
        backgroundCatalog: List<BackgroundDefinition> = StarterCatalog.defaultBackgrounds
    ): List<AnimeScene> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(json)
            parseSceneArray(array, 1, availableCharacterIds, availableBackgroundIds, characterCatalog, backgroundCatalog)
        }.getOrDefault(emptyList())
    }

    data class ParsedGeminiPayload(
        val episodeTitle: String?,
        val scenes: List<AnimeScene>
    )

    fun parseGeminiResponse(
        rawText: String,
        startingSceneNumber: Int,
        availableCharacterIds: Set<String>,
        availableBackgroundIds: Set<String>,
        characterCatalog: List<CharacterDefinition> = StarterCatalog.defaultCharacters,
        backgroundCatalog: List<BackgroundDefinition> = StarterCatalog.defaultBackgrounds
    ): ParsedGeminiPayload {
        val cleaned = stripMarkdownFences(rawText).trim()
        val jsonStartObj = cleaned.indexOf('{')
        val jsonStartArr = cleaned.indexOf('[')
        val startsWithArray = jsonStartArr != -1 && (jsonStartObj == -1 || jsonStartArr < jsonStartObj)

        return if (startsWithArray) {
            val end = cleaned.lastIndexOf(']').takeIf { it > jsonStartArr } ?: cleaned.length - 1
            val array = JSONArray(cleaned.substring(jsonStartArr, end + 1))
            ParsedGeminiPayload(
                episodeTitle = null,
                scenes = parseSceneArray(array, startingSceneNumber, availableCharacterIds, availableBackgroundIds, characterCatalog, backgroundCatalog)
            )
        } else {
            val start = jsonStartObj.coerceAtLeast(0)
            val end = cleaned.lastIndexOf('}').takeIf { it > start } ?: cleaned.length - 1
            val root = JSONObject(cleaned.substring(start, end + 1))
            val title = root.optString("episodeTitle", "")
                .ifBlank { root.optString("title", "") }
                .trim()
                .takeIf { it.isNotEmpty() }
            val scenesArr = root.optJSONArray("scenes") ?: JSONArray()
            ParsedGeminiPayload(
                episodeTitle = title,
                scenes = parseSceneArray(scenesArr, startingSceneNumber, availableCharacterIds, availableBackgroundIds, characterCatalog, backgroundCatalog)
            )
        }
    }

    private fun parseSceneArray(
        array: JSONArray,
        startingSceneNumber: Int,
        availableCharacterIds: Set<String>,
        availableBackgroundIds: Set<String>,
        characterCatalog: List<CharacterDefinition>,
        backgroundCatalog: List<BackgroundDefinition>
    ): List<AnimeScene> {
        val result = mutableListOf<AnimeScene>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val sceneNum = startingSceneNumber + result.size
            val title = obj.optString("title", "").trim().ifEmpty { "Scene $sceneNum" }
            val rawDuration = obj.optDouble("durationSec", 4.5)
            val duration = (if (rawDuration.isNaN()) 4.5 else rawDuration).toFloat().coerceIn(2.0f, 12.0f)
            val bgId = StarterCatalog.normalizeBackgroundId(
                obj.optString("backgroundId", ""),
                availableBackgroundIds,
                backgroundCatalog
            )
            val camera = CameraMotion.fromWire(obj.optString("cameraMotion", "static"))
            val speedLines = obj.optBoolean("speedLines", false)
            val id = obj.optString("id", "").ifBlank { UUID.randomUUID().toString() }

            val charsArr = obj.optJSONArray("characters")
            val characters = mutableListOf<SceneCharacter>()
            val usedPositions = mutableSetOf<StagePosition>()
            if (charsArr != null) {
                for (c in 0 until charsArr.length().coerceAtMost(3)) {
                    val cObj = charsArr.optJSONObject(c) ?: continue
                    val charId = StarterCatalog.normalizeCharacterId(
                        cObj.optString("characterId", ""),
                        availableCharacterIds,
                        characterCatalog
                    )
                    var pos = StagePosition.fromWire(cObj.optString("position", "center"))
                    if (pos in usedPositions) {
                        pos = StagePosition.entries.firstOrNull { it !in usedPositions } ?: pos
                    }
                    usedPositions.add(pos)
                    val expr = CharacterExpression.fromWire(cObj.optString("expression", "neutral"))
                    val action = CharacterAction.fromWire(cObj.optString("action", "idle"))
                    val line = cObj.optString("dialogueLine", "")
                        .replace(Regex("\\s+"), " ")
                        .trim()
                        .take(220)
                    val charInstanceId = cObj.optString("id", "").ifBlank { UUID.randomUUID().toString() }
                    characters.add(
                        SceneCharacter(
                            id = charInstanceId,
                            characterId = charId,
                            position = pos,
                            expression = expr,
                            action = action,
                            dialogueLine = line
                        )
                    )
                }
            }

            if (characters.isEmpty()) {
                characters.add(
                    SceneCharacter(
                        characterId = availableCharacterIds.firstOrNull() ?: StarterCatalog.CHAR_REN,
                        position = StagePosition.CENTER,
                        expression = CharacterExpression.DETERMINED,
                        action = CharacterAction.TALK,
                        dialogueLine = title
                    )
                )
            }

            // Ensure duration gives comfortable reading time for dialogue
            val totalChars = characters.sumOf { it.dialogueLine.length }
            val minReadable = (2.2f + totalChars * 0.045f).coerceAtMost(11.0f)
            val finalDuration = maxOf(duration, minReadable).coerceIn(2.0f, 12.0f)

            result.add(
                AnimeScene(
                    id = id,
                    sceneNumber = sceneNum,
                    title = title,
                    durationSec = finalDuration,
                    backgroundId = bgId,
                    cameraMotion = camera,
                    speedLines = speedLines,
                    characters = characters
                )
            )
        }
        return result
    }

    fun stripMarkdownFences(raw: String): String {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("```")) return trimmed
        val firstNewline = trimmed.indexOf('\n')
        if (firstNewline == -1) return trimmed.removePrefix("```").removeSuffix("```")
        val withoutOpen = trimmed.substring(firstNewline + 1)
        val closeIdx = withoutOpen.lastIndexOf("```")
        return if (closeIdx >= 0) withoutOpen.substring(0, closeIdx).trim() else withoutOpen.trim()
    }
}
