package com.example.model

import java.util.UUID

enum class CameraMotion(val wireName: String, val label: String) {
    STATIC("static", "Static"),
    ZOOM_IN("zoomIn", "Zoom In"),
    ZOOM_OUT("zoomOut", "Zoom Out"),
    PAN_LEFT("panLeft", "Pan Left"),
    PAN_RIGHT("panRight", "Pan Right"),
    SHAKE("shake", "Shake");

    companion object {
        fun fromWire(value: String?): CameraMotion {
            val normalized = value?.trim()?.lowercase()?.replace("_", "")?.replace("-", "")
            return entries.firstOrNull {
                it.wireName.lowercase() == normalized || it.name.lowercase().replace("_", "") == normalized
            } ?: STATIC
        }
    }
}

enum class StagePosition(val wireName: String, val label: String, val anchorX: Float) {
    LEFT("left", "Left", 0.24f),
    CENTER("center", "Center", 0.50f),
    RIGHT("right", "Right", 0.76f);

    companion object {
        fun fromWire(value: String?): StagePosition {
            val normalized = value?.trim()?.lowercase()
            return entries.firstOrNull { it.wireName == normalized } ?: CENTER
        }
    }
}

enum class CharacterExpression(val wireName: String, val label: String) {
    NEUTRAL("neutral", "Neutral"),
    DETERMINED("determined", "Determined"),
    SHOCKED("shocked", "Shocked"),
    HAPPY("happy", "Happy"),
    ANGRY("angry", "Angry"),
    SMUG("smug", "Smug"),
    EXHAUSTED("exhausted", "Exhausted");

    companion object {
        fun fromWire(value: String?): CharacterExpression {
            val n = value?.trim()?.lowercase()?.replace("_", "")?.replace("-", "") ?: return NEUTRAL
            entries.firstOrNull { it.wireName.lowercase() == n }?.let { return it }
            return when {
                n.contains("smug") || n.contains("cocky") || n.contains("smirk") || n.contains("confident") -> SMUG
                n.contains("exhaust") || n.contains("tired") || n.contains("weary") || n.contains("hurt") || n.contains("pant") -> EXHAUSTED
                n.contains("shock") || n.contains("surpris") || n.contains("scare") || n.contains("gasp") || n.contains("panic") -> SHOCKED
                n.contains("ang") || n.contains("furi") || n.contains("mad") || n.contains("rage") -> ANGRY
                n.contains("happ") || n.contains("smil") || n.contains("joy") || n.contains("grin") || n.contains("cheer") -> HAPPY
                n.contains("determ") || n.contains("fierce") || n.contains("serious") || n.contains("focus") || n.contains("brave") -> DETERMINED
                else -> NEUTRAL
            }
        }
    }
}

enum class CharacterAction(val wireName: String, val label: String) {
    IDLE("idle", "Idle"),
    TALK("talk", "Talk"),
    POINT("point", "Point"),
    DASH("dash", "Dash"),
    CLASH("clash", "Clash"),
    POWER_UP("powerUp", "Power Up"),
    DODGE("dodge", "Dodge");

    companion object {
        fun fromWire(value: String?): CharacterAction {
            val n = value?.trim()?.lowercase()?.replace("_", "")?.replace("-", "")?.replace(" ", "") ?: return IDLE
            entries.firstOrNull { it.wireName.lowercase() == n || it.name.lowercase().replace("_", "") == n }?.let { return it }
            return when {
                n.contains("power") || n.contains("charge") || n.contains("aura") || n.contains("transform") || n.contains("awaken") -> POWER_UP
                n.contains("clash") || n.contains("slash") || n.contains("strike") || n.contains("attack") || n.contains("fight") || n.contains("guard") || n.contains("block") -> CLASH
                n.contains("dodge") || n.contains("evade") || n.contains("leap") || n.contains("backstep") || n.contains("jump") -> DODGE
                n.contains("dash") || n.contains("sprint") || n.contains("run") || n.contains("rush") || n.contains("lunge") -> DASH
                n.contains("point") || n.contains("accuse") || n.contains("command") -> POINT
                n.contains("talk") || n.contains("speak") || n.contains("shout") || n.contains("yell") -> TALK
                else -> IDLE
            }
        }
    }
}

data class SceneCharacter(
    val id: String = UUID.randomUUID().toString(),
    val characterId: String,
    val position: StagePosition,
    val expression: CharacterExpression,
    val action: CharacterAction,
    val dialogueLine: String
)

data class AnimeScene(
    val id: String = UUID.randomUUID().toString(),
    val sceneNumber: Int,
    val title: String,
    val durationSec: Float,
    val backgroundId: String,
    val cameraMotion: CameraMotion,
    val speedLines: Boolean,
    val characters: List<SceneCharacter>
) {
    fun clampedDuration(): Float = durationSec.coerceIn(2f, 15f)
}

data class AnimeProject(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val sourceText: String = "",
    val sourceFileName: String? = null,
    val scenes: List<AnimeScene> = emptyList(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val totalDurationSec: Float
        get() = scenes.sumOf { it.clampedDuration().toDouble() }.toFloat()
}

data class GeminiModelOption(
    val id: String,
    val displayName: String,
    val badge: String,
    val description: String
)

object GeminiModels {
    const val DEFAULT_MODEL_ID = "gemini-3.8-flash"

    val freeTierOptions: List<GeminiModelOption> = listOf(
        GeminiModelOption(
            id = "gemini-3.8-flash",
            displayName = "Gemini 3.8 Flash",
            badge = "Default",
            description = "Balanced speed, structured JSON accuracy, and free-tier headroom."
        ),
        GeminiModelOption(
            id = "gemini-4-hydrogen",
            displayName = "Gemini 4 Hydrogen",
            badge = "Free Tier",
            description = "Next-generation free-tier model for expressive shonen dialogue."
        ),
        GeminiModelOption(
            id = "gemini-3.6-flash",
            displayName = "Gemini 3.6 Flash",
            badge = "Free Tier",
            description = "Dependable Flash model with consistent scene pacing."
        ),
        GeminiModelOption(
            id = "gemini-3.5-flash-lite",
            displayName = "Gemini 3.5 Flash-Lite",
            badge = "High Quota",
            description = "Ultra-lightweight model ideal for long multi-chunk documents."
        ),
        GeminiModelOption(
            id = "gemini-3.1-flash-lite",
            displayName = "Gemini 3.1 Flash-Lite",
            badge = "High Quota",
            description = "Compact fast-response option when avoiding 429 rate limits."
        )
    )
}

sealed interface GenerationState {
    data object Idle : GenerationState
    data class Generating(
        val chunkIndex: Int,
        val totalChunks: Int,
        val statusMessage: String
    ) : GenerationState

    data class Success(val sceneCount: Int) : GenerationState
    data class Error(
        val title: String,
        val message: String,
        val isKeyError: Boolean = false,
        val isRateLimit: Boolean = false
    ) : GenerationState
}

enum class ExportResolution(
    val width: Int,
    val height: Int,
    val bitrate: Int,
    val label: String
) {
    HD_720P(1280, 720, 4_000_000, "720p HD"),
    SD_576P(1024, 576, 2_500_000, "576p Fast")
}

data class ExportConfig(
    val resolution: ExportResolution = ExportResolution.HD_720P,
    val fps: Int = 24
)

sealed interface ExportState {
    data object Idle : ExportState
    data class Exporting(
        val currentFrame: Int,
        val totalFrames: Int,
        val message: String
    ) : ExportState {
        val progress: Float
            get() = if (totalFrames <= 0) 0f else (currentFrame.toFloat() / totalFrames.toFloat()).coerceIn(0f, 1f)
    }

    data class Success(
        val uriString: String,
        val displayName: String,
        val displayPath: String,
        val fileSizeBytes: Long
    ) : ExportState

    data class Error(val message: String) : ExportState
}

data class AppSettings(
    val hasApiKey: Boolean = false,
    val maskedApiKey: String = "",
    val selectedModelId: String = GeminiModels.DEFAULT_MODEL_ID,
    val darkTheme: Boolean = true,
    val ttsMuted: Boolean = false,
    val maxChunksPerRun: Int = 6
)
