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
    EXHAUSTED("exhausted", "Exhausted"),
    SAD("sad", "Sad"),
    FEARFUL("fearful", "Fearful"),
    CONFUSED("confused", "Confused"),
    EMBARRASSED("embarrassed", "Embarrassed"),
    WORRIED("worried", "Worried"),
    BORED("bored", "Bored"),
    SLEEPY("sleepy", "Sleepy"),
    PROUD("proud", "Proud"),
    CURIOUS("curious", "Curious"),
    DISGUSTED("disgusted", "Disgusted"),
    TEARY("teary", "Teary"),
    EVIL_GRIN("evilGrin", "Evil Grin"),
    LOVE_STRUCK("loveStruck", "Love-Struck"),
    PAINED("pained", "Pained"),
    RELIEVED("relieved", "Relieved"),
    LAUGHING("laughing", "Laughing");

    companion object {
        fun fromWire(value: String?): CharacterExpression {
            val n = value?.trim()?.lowercase()?.replace("_", "")?.replace("-", "")?.replace(" ", "") ?: return NEUTRAL
            entries.firstOrNull { it.wireName.lowercase() == n || it.name.lowercase().replace("_", "") == n }?.let { return it }
            return when {
                n.contains("love") || n.contains("heart") || n.contains("crush") -> LOVE_STRUCK
                n.contains("evil") || n.contains("villain") || n.contains("menac") -> EVIL_GRIN
                n.contains("laugh") || n.contains("giggl") || n.contains("chuckl") -> LAUGHING
                n.contains("teary") || n.contains("tear") || n.contains("cry") || n.contains("weep") -> TEARY
                n.contains("relief") || n.contains("phew") -> RELIEVED
                n.contains("pain") || n.contains("hurt") || n.contains("winc") -> PAINED
                n.contains("disgust") || n.contains("gross") || n.contains("nause") -> DISGUSTED
                n.contains("curious") || n.contains("wonder") || n.contains("interest") -> CURIOUS
                n.contains("proud") || n.contains("triumph") -> PROUD
                n.contains("sleep") || n.contains("drows") -> SLEEPY
                n.contains("bored") || n.contains("unimpress") -> BORED
                n.contains("worr") || n.contains("nerv") || n.contains("anx") -> WORRIED
                n.contains("embarr") || n.contains("shy") || n.contains("blush") -> EMBARRASSED
                n.contains("confus") || n.contains("puzzl") || n.contains("unsure") -> CONFUSED
                n.contains("fear") || n.contains("scare") || n.contains("panic") || n.contains("terr") -> FEARFUL
                n.contains("sad") || n.contains("sorrow") || n.contains("down") -> SAD
                n.contains("smug") || n.contains("cocky") || n.contains("smirk") || n.contains("confident") -> SMUG
                n.contains("exhaust") || n.contains("tired") || n.contains("weary") || n.contains("pant") -> EXHAUSTED
                n.contains("shock") || n.contains("surpris") || n.contains("gasp") -> SHOCKED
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
    DODGE("dodge", "Dodge"),
    WAVE("wave", "Wave"),
    CHEER("cheer", "Cheer"),
    THINK("think", "Think"),
    CROSS_ARMS("crossArms", "Cross Arms"),
    LAUGH("laugh", "Laugh"),
    CRY("cry", "Cry"),
    FACEPALM("facepalm", "Facepalm"),
    SALUTE("salute", "Salute"),
    KNEEL("kneel", "Kneel"),
    SWORD_DRAW("swordDraw", "Draw Weapon"),
    SPIN("spin", "Spin"),
    JUMP("jump", "Jump"),
    LAND("land", "Land"),
    BLOCK("block", "Block"),
    CAST_SPELL("castSpell", "Cast Spell"),
    HEAL("heal", "Heal"),
    THROW("throw", "Throw"),
    FLY("fly", "Fly"),
    SNEAK("sneak", "Sneak"),
    POSE("pose", "Hero Pose"),
    SHRUG("shrug", "Shrug");

    companion object {
        fun fromWire(value: String?): CharacterAction {
            val n = value?.trim()?.lowercase()?.replace("_", "")?.replace("-", "")?.replace(" ", "") ?: return IDLE
            entries.firstOrNull { it.wireName.lowercase() == n || it.name.lowercase().replace("_", "") == n }?.let { return it }
            return when {
                n.contains("facepalm") || n.contains("headslap") -> FACEPALM
                n.contains("cross") || n.contains("foldarms") -> CROSS_ARMS
                n.contains("cheer") || n.contains("celebrat") || n.contains("victory") -> CHEER
                n.contains("wave") || n.contains("greet") || n.contains("hello") -> WAVE
                n.contains("think") || n.contains("ponder") || n.contains("consider") -> THINK
                n.contains("laugh") || n.contains("giggl") || n.contains("chuckl") -> LAUGH
                n.contains("cry") || n.contains("weep") || n.contains("sob") -> CRY
                n.contains("salute") -> SALUTE
                n.contains("kneel") || n.contains("bow") -> KNEEL
                n.contains("sword") || n.contains("drawweapon") || n.contains("unsheath") -> SWORD_DRAW
                n.contains("spin") || n.contains("twirl") -> SPIN
                n.contains("jump") || n.contains("leap") -> JUMP
                n.contains("land") || n.contains("impact") -> LAND
                n.contains("block") || n.contains("guard") || n.contains("defend") -> BLOCK
                n.contains("cast") || n.contains("spell") || n.contains("magic") -> CAST_SPELL
                n.contains("heal") || n.contains("support") -> HEAL
                n.contains("throw") || n.contains("toss") -> THROW
                n.contains("fly") || n.contains("hover") -> FLY
                n.contains("sneak") || n.contains("creep") || n.contains("stealth") -> SNEAK
                n.contains("shrug") -> SHRUG
                n.contains("pose") || n.contains("flex") -> POSE
                n.contains("power") || n.contains("charge") || n.contains("aura") || n.contains("transform") || n.contains("awaken") -> POWER_UP
                n.contains("clash") || n.contains("slash") || n.contains("strike") || n.contains("attack") || n.contains("fight") -> CLASH
                n.contains("dodge") || n.contains("evade") || n.contains("backstep") -> DODGE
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
    // A conservative fallback only. Settings can discover the models currently exposed to a user's key.
    const val DEFAULT_MODEL_ID = "gemini-2.5-flash"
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
    HD_1080P(1920, 1080, 8_000_000, "1080p Max"),
    HD_720P(1280, 720, 4_000_000, "720p HD"),
    SD_576P(1024, 576, 2_500_000, "576p Fast"),
    SD_432P(768, 432, 1_500_000, "432p Compact")
}

data class ExportConfig(
    val resolution: ExportResolution = ExportResolution.HD_720P,
    val fps: Int = 24,
    val includeDialogueAudio: Boolean = true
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
