package com.example.data

import com.example.model.AnimeProject
import com.example.model.AnimeScene
import com.example.model.CameraMotion
import com.example.model.CharacterAction
import com.example.model.CharacterExpression
import com.example.model.SceneCharacter
import com.example.model.StagePosition
import com.example.model.StarterCatalog

object SampleScripts {

    const val SAMPLE_TITLE = "Blade of the Crimson Horizon"

    val sampleSourceText = """
        As the blazing sunset bathed the academy rooftop in crimson light, Ren Kuroda gripped the edge of his scarf and glared across the concrete at his rival, Sora Takahashi.
        "You broke the academy seal before the tournament even started, Sora!" Ren shouted, pointing sharply.
        Sora adjusted his collar calmly in the rushing wind. "Rules are built by people who fear the storm, Ren. Tonight, the barrier falls."

        Meanwhile inside the golden-lit cedar dojo, Hana Mizuki gasped as the twin lanterns flickered out.
        "Sensei Kuro! The rooftop seal just shattered—I can feel the shockwave from here!"
        Sensei Kuro narrowed his eyes beneath his iron cloak. "Then move, Hana. If those two clash unchecked, the entire district will pay the price."

        Rain slammed onto the neon-lit street of Neo-Tokyo as Ren and Sora faced off one last time atop the stormy cliffside, lightning tearing across the violet sky.
        "I will not let you throw away everything we fought for!" Ren roared, dashing straight into the tempest.
    """.trimIndent()

    fun createSampleProject(): AnimeProject = AnimeProject(
        title = SAMPLE_TITLE,
        sourceText = sampleSourceText,
        sourceFileName = "sample_crimson_horizon.txt",
        scenes = createSampleScenes()
    )

    fun createSampleScenes(): List<AnimeScene> = listOf(
        AnimeScene(
            sceneNumber = 1,
            title = "Oath on the Crimson Roof",
            durationSec = 5.0f,
            backgroundId = StarterCatalog.BG_ROOFTOP,
            cameraMotion = CameraMotion.ZOOM_IN,
            speedLines = false,
            characters = listOf(
                SceneCharacter(
                    characterId = StarterCatalog.CHAR_REN,
                    position = StagePosition.LEFT,
                    expression = CharacterExpression.DETERMINED,
                    action = CharacterAction.POINT,
                    dialogueLine = "You broke the academy seal before the tournament even began, Sora!"
                ),
                SceneCharacter(
                    characterId = StarterCatalog.CHAR_SORA,
                    position = StagePosition.RIGHT,
                    expression = CharacterExpression.NEUTRAL,
                    action = CharacterAction.IDLE,
                    dialogueLine = ""
                )
            )
        ),
        AnimeScene(
            sceneNumber = 2,
            title = "Cold Resolve",
            durationSec = 4.8f,
            backgroundId = StarterCatalog.BG_ROOFTOP,
            cameraMotion = CameraMotion.PAN_RIGHT,
            speedLines = true,
            characters = listOf(
                SceneCharacter(
                    characterId = StarterCatalog.CHAR_REN,
                    position = StagePosition.LEFT,
                    expression = CharacterExpression.ANGRY,
                    action = CharacterAction.IDLE,
                    dialogueLine = ""
                ),
                SceneCharacter(
                    characterId = StarterCatalog.CHAR_SORA,
                    position = StagePosition.RIGHT,
                    expression = CharacterExpression.SMUG,
                    action = CharacterAction.TALK,
                    dialogueLine = "Rules exist to protect the weak. Tonight, I cut through the storm myself."
                )
            )
        ),
        AnimeScene(
            sceneNumber = 3,
            title = "Shockwave in the Dojo",
            durationSec = 4.6f,
            backgroundId = StarterCatalog.BG_DOJO,
            cameraMotion = CameraMotion.SHAKE,
            speedLines = true,
            characters = listOf(
                SceneCharacter(
                    characterId = StarterCatalog.CHAR_HANA,
                    position = StagePosition.LEFT,
                    expression = CharacterExpression.SHOCKED,
                    action = CharacterAction.TALK,
                    dialogueLine = "Sensei Kuro! The rooftop seal just shattered—I felt the tremor from here!"
                ),
                SceneCharacter(
                    characterId = StarterCatalog.CHAR_KURO,
                    position = StagePosition.RIGHT,
                    expression = CharacterExpression.NEUTRAL,
                    action = CharacterAction.IDLE,
                    dialogueLine = ""
                )
            )
        ),
        AnimeScene(
            sceneNumber = 4,
            title = "The Mentor's Command",
            durationSec = 4.8f,
            backgroundId = StarterCatalog.BG_DOJO,
            cameraMotion = CameraMotion.ZOOM_IN,
            speedLines = false,
            characters = listOf(
                SceneCharacter(
                    characterId = StarterCatalog.CHAR_KURO,
                    position = StagePosition.CENTER,
                    expression = CharacterExpression.DETERMINED,
                    action = CharacterAction.POINT,
                    dialogueLine = "Move out, Hana. If those two clash at full power, the whole district burns!"
                )
            )
        ),
        AnimeScene(
            sceneNumber = 5,
            title = "Dash Through the Rain",
            durationSec = 4.2f,
            backgroundId = StarterCatalog.BG_CYBER,
            cameraMotion = CameraMotion.PAN_LEFT,
            speedLines = true,
            characters = listOf(
                SceneCharacter(
                    characterId = StarterCatalog.CHAR_HANA,
                    position = StagePosition.CENTER,
                    expression = CharacterExpression.HAPPY,
                    action = CharacterAction.DODGE,
                    dialogueLine = "Hang on, you reckless idiots—I'm not letting you start the finale without me!"
                )
            )
        ),
        AnimeScene(
            sceneNumber = 6,
            title = "Clash at the Tempest Peak",
            durationSec = 5.4f,
            backgroundId = StarterCatalog.BG_CLIFF,
            cameraMotion = CameraMotion.SHAKE,
            speedLines = true,
            characters = listOf(
                SceneCharacter(
                    characterId = StarterCatalog.CHAR_REN,
                    position = StagePosition.LEFT,
                    expression = CharacterExpression.ANGRY,
                    action = CharacterAction.POWER_UP,
                    dialogueLine = "I won't let you throw away everything we swore to protect—full ignition!"
                ),
                SceneCharacter(
                    characterId = StarterCatalog.CHAR_SORA,
                    position = StagePosition.RIGHT,
                    expression = CharacterExpression.DETERMINED,
                    action = CharacterAction.CLASH,
                    dialogueLine = ""
                )
            )
        ),
        AnimeScene(
            sceneNumber = 7,
            title = "Witness of the Eclipse",
            durationSec = 5.2f,
            backgroundId = "eclipse_wasteland",
            cameraMotion = CameraMotion.ZOOM_OUT,
            speedLines = false,
            characters = listOf(
                SceneCharacter(
                    characterId = StarterCatalog.CHAR_REN,
                    position = StagePosition.LEFT,
                    expression = CharacterExpression.EXHAUSTED,
                    action = CharacterAction.IDLE,
                    dialogueLine = ""
                ),
                SceneCharacter(
                    characterId = "kenji_sato",
                    position = StagePosition.RIGHT,
                    expression = CharacterExpression.SMUG,
                    action = CharacterAction.TALK,
                    dialogueLine = "Not bad, kid. But the real Grand Tournament begins at dawn."
                )
            )
        )
    )
}
