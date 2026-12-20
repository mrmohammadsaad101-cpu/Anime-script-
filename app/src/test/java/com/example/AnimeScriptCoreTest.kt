package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.test.core.app.ApplicationProvider
import com.example.data.SampleScripts
import com.example.data.SceneJsonCodec
import com.example.data.importdoc.TextChunker
import com.example.engine.AnimeAssetManager
import com.example.engine.AnimePackLoader
import com.example.engine.AnimeStageRenderer
import com.example.engine.CharacterBlueprintCodec
import com.example.engine.BuildType
import com.example.engine.EyeShape
import com.example.engine.FaceAccessory
import com.example.engine.HairStyle
import com.example.engine.OutfitStyle
import com.example.engine.WeaponProp
import com.example.engine.ShonenCharacterCatalog
import com.example.engine.StageFrameState
import com.example.model.AnimeScene
import com.example.model.CameraMotion
import com.example.model.CharacterAction
import com.example.model.CharacterExpression
import com.example.model.GeminiModels
import com.example.model.ExportConfig
import com.example.model.ExportResolution
import com.example.model.SceneCharacter
import com.example.model.StagePosition
import com.example.model.StarterCatalog
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AnimeScriptCoreTest {

    @Test
    fun defaultModelUsesAConfigurableFallbackRatherThanInventedFreeTierClaims() {
        assertEquals("gemini-2.5-flash", GeminiModels.DEFAULT_MODEL_ID)
        assertTrue(GeminiModels.DEFAULT_MODEL_ID.matches(Regex("[a-zA-Z0-9._-]+")))
    }

    @Test
    fun exportDefaultsIncludeDialogueAudioAndOfferFourResolutionPresets() {
        assertTrue(ExportConfig().includeDialogueAudio)
        assertEquals(ExportResolution.HD_720P, ExportConfig().resolution)
        assertEquals(setOf(432, 576, 720, 1080), ExportResolution.entries.map { it.height }.toSet())
    }

    @Test
    fun textChunkerSplitsLongDocumentCleanly() {
        val paragraph = "Ren sprinted across the blazing rooftop with fierce determination. ".repeat(18)
        val doc = List(8) { paragraph }.joinToString("\n\n")
        val res = TextChunker.chunk(doc, chunkSize = 1500, maxChunks = 4)
        assertEquals(4, res.chunks.size)
        assertTrue(res.wasTruncated)
        assertTrue(res.chunks.all { it.isNotBlank() && it.length <= 1500 })
    }

    @Test
    fun sceneJsonCodecParsesMarkdownFencedGeminiResponseAndNormalizesEnums() {
        val fenced = """
            ```json
            {
              "episodeTitle": "Tempest Duel",
              "scenes": [
                {
                  "sceneNumber": 99,
                  "title": "Opening Clash",
                  "durationSec": 1.0,
                  "backgroundId": "unknown_volcano",
                  "cameraMotion": "shake",
                  "speedLines": true,
                  "characters": [
                    {
                      "characterId": "hero",
                      "position": "left",
                      "expression": "angry",
                      "action": "charge",
                      "dialogueLine": "Here I come!"
                    },
                    {
                      "characterId": "rival",
                      "position": "left",
                      "expression": "weird_mood",
                      "action": "unknown_move",
                      "dialogueLine": ""
                    }
                  ]
                },
                {
                  "sceneNumber": 100,
                  "title": "Unmapped Stage Fallback",
                  "durationSec": 4.0,
                  "backgroundId": "zzzz_nowhere_place",
                  "cameraMotion": "static",
                  "speedLines": false,
                  "characters": [
                    {
                      "characterId": "samurai",
                      "position": "center",
                      "expression": "cocky",
                      "action": "slash",
                      "dialogueLine": "Draw your blade."
                    }
                  ]
                }
              ]
            }
            ```
        """.trimIndent()

        val charIds = StarterCatalog.defaultCharacters.map { it.id }.toSet()
        val bgIds = StarterCatalog.defaultBackgrounds.map { it.id }.toSet()
        val parsed = SceneJsonCodec.parseGeminiResponse(fenced, 1, charIds, bgIds)
        assertEquals("Tempest Duel", parsed.episodeTitle)
        assertEquals(2, parsed.scenes.size)

        val scene = parsed.scenes[0]
        assertEquals(1, scene.sceneNumber)
        assertTrue(scene.durationSec >= 2.0f)
        assertEquals("volcanic_caldera", scene.backgroundId)
        assertEquals(CameraMotion.SHAKE, scene.cameraMotion)
        assertTrue(scene.speedLines)
        assertEquals(2, scene.characters.size)
        assertEquals(StarterCatalog.CHAR_REN, scene.characters[0].characterId)
        assertEquals(CharacterAction.POWER_UP, scene.characters[0].action)
        assertEquals(StarterCatalog.CHAR_SORA, scene.characters[1].characterId)
        assertFalse(scene.characters[0].position == scene.characters[1].position)
        assertEquals(CharacterExpression.NEUTRAL, scene.characters[1].expression)
        assertEquals(CharacterAction.IDLE, scene.characters[1].action)

        val scene2 = parsed.scenes[1]
        assertEquals(StarterCatalog.BG_ROOFTOP, scene2.backgroundId)
        assertEquals("kenji_sato", scene2.characters[0].characterId)
        assertEquals(CharacterExpression.SMUG, scene2.characters[0].expression)
        assertEquals(CharacterAction.CLASH, scene2.characters[0].action)
    }

    @Test
    fun expandedExpressionsActionsAndFuzzyIdsResolveCleanly() {
        assertTrue(CharacterExpression.entries.size >= 20)
        assertEquals(CharacterExpression.SMUG, CharacterExpression.fromWire("cocky"))
        assertEquals(CharacterExpression.EXHAUSTED, CharacterExpression.fromWire("tired"))
        assertEquals(CharacterExpression.LOVE_STRUCK, CharacterExpression.fromWire("loveStruck"))
        assertEquals(CharacterExpression.ANGRY, CharacterExpression.fromWire("angry"))
        assertEquals(CharacterExpression.NEUTRAL, CharacterExpression.fromWire("unknownMood"))
        CharacterExpression.entries.forEach { assertEquals(it, CharacterExpression.fromWire(it.wireName)) }

        assertTrue(CharacterAction.entries.size >= 25)
        assertEquals(CharacterAction.POWER_UP, CharacterAction.fromWire("powerUp"))
        assertEquals(CharacterAction.POWER_UP, CharacterAction.fromWire("charge"))
        assertEquals(CharacterAction.CLASH, CharacterAction.fromWire("slash"))
        assertEquals(CharacterAction.DODGE, CharacterAction.fromWire("evade"))
        assertEquals(CharacterAction.WAVE, CharacterAction.fromWire("wave"))
        assertEquals(CharacterAction.CROSS_ARMS, CharacterAction.fromWire("crossArms"))
        assertEquals(CharacterAction.HEAL, CharacterAction.fromWire("heal"))
        assertEquals(CharacterAction.IDLE, CharacterAction.fromWire("unknown_move"))
        CharacterAction.entries.forEach { assertEquals(it, CharacterAction.fromWire(it.wireName)) }

        val charIds = StarterCatalog.defaultCharacters.map { it.id }.toSet()
        val bgIds = StarterCatalog.defaultBackgrounds.map { it.id }.toSet()

        assertEquals("kenji_sato", StarterCatalog.normalizeCharacterId("samurai", charIds))
        assertEquals(StarterCatalog.CHAR_REN, StarterCatalog.normalizeCharacterId("nonexistent_xyz", charIds))

        assertEquals("storm_sea_deck", StarterCatalog.normalizeBackgroundId("pirate ship", bgIds))
        assertEquals("volcanic_caldera", StarterCatalog.normalizeBackgroundId("volcano", bgIds))
        assertEquals("tournament_stadium", StarterCatalog.normalizeBackgroundId("tournament ring", bgIds))
        assertEquals(StarterCatalog.BG_ROOFTOP, StarterCatalog.normalizeBackgroundId("nonexistent_xyz", bgIds))
    }

    @Test
    fun savedCharacterBlueprintRoundTripsAndCombinatorialCatalogIsLarge() {
        val blueprint = ShonenCharacterCatalog.randomBlueprint()
        val encoded = CharacterBlueprintCodec.encode(blueprint)
        assertEquals(blueprint, CharacterBlueprintCodec.decode(encoded))
        assertNull(CharacterBlueprintCodec.decode("not valid JSON"))

        val combinations = HairStyle.entries.size.toLong() * OutfitStyle.entries.size * FaceAccessory.entries.size *
            BuildType.entries.size * EyeShape.entries.size * WeaponProp.entries.size * ShonenCharacterCatalog.palettePresets.size
        assertTrue("Creator should offer a large combinatorial library: $combinations", combinations > 100_000_000L)
    }

    @Test
    fun packManifestLoadsBulkPacksAndExpandedCatalog() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manifest = AnimePackLoader(context).loadManifest()
        assertTrue(manifest.loadedFromAssets)
        assertEquals(28, manifest.characters.size)
        assertEquals(25, manifest.backgrounds.size)
        assertTrue("Expected root + expansion pack loaded", manifest.loadedPacks.size >= 2)
        assertTrue("Unexpected pack warnings: ${manifest.warnings}", manifest.warnings.isEmpty())

        val charIds = manifest.characters.map { it.id }.toSet()
        assertTrue(charIds.containsAll(listOf(
            StarterCatalog.CHAR_REN, StarterCatalog.CHAR_SORA, StarterCatalog.CHAR_HANA, StarterCatalog.CHAR_KURO
        )))
        val bgIds = manifest.backgrounds.map { it.id }.toSet()
        assertTrue(bgIds.containsAll(listOf(
            StarterCatalog.BG_ROOFTOP, StarterCatalog.BG_DOJO, StarterCatalog.BG_CYBER,
            StarterCatalog.BG_CLIFF, StarterCatalog.BG_ACADEMY, StarterCatalog.BG_SHRINE
        )))
    }

    @Test
    fun stageRendererDrawsAllSampleScenesAndFullExpandedCatalog() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manifest = AnimePackLoader(context).loadManifest()
        val assetManager = AnimeAssetManager(context, manifest)
        val renderer = AnimeStageRenderer(context)
        val bitmap = Bitmap.createBitmap(640, 360, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val sample = SampleScripts.createSampleProject()
        assertEquals(7, sample.scenes.size)
        sample.scenes.forEach { scene ->
            renderer.drawFrame(
                canvas = canvas,
                width = 640f,
                height = 360f,
                state = StageFrameState(
                    scene = scene,
                    sceneElapsedSec = 1.2f,
                    globalElapsedSec = 2.4f,
                    isPlaying = true
                ),
                assetManager = assetManager
            )
            val slice = AnimeStageRenderer.resolveActiveDialogue(scene, 1.0f, true)
            assertNotNull(slice)
        }

        // Render every expanded character across all 7 expressions & 7 actions, and every background
        val expressions = CharacterExpression.entries
        val actions = CharacterAction.entries
        val maxCount = maxOf(manifest.characters.size, manifest.backgrounds.size)
        for (i in 0 until maxCount) {
            val ch = manifest.characters[i % manifest.characters.size]
            val bg = manifest.backgrounds[i % manifest.backgrounds.size]
            val testScene = AnimeScene(
                sceneNumber = i + 1,
                title = "Catalog Test ${i + 1}",
                durationSec = 4f,
                backgroundId = bg.id,
                cameraMotion = CameraMotion.entries[i % CameraMotion.entries.size],
                speedLines = i % 2 == 0,
                characters = listOf(
                    SceneCharacter(
                        characterId = ch.id,
                        position = StagePosition.entries[i % StagePosition.entries.size],
                        expression = expressions[i % expressions.size],
                        action = actions[i % actions.size],
                        dialogueLine = "Testing ${ch.displayName}!"
                    )
                )
            )
            renderer.drawFrame(
                canvas = canvas,
                width = 640f,
                height = 360f,
                state = StageFrameState(
                    scene = testScene,
                    sceneElapsedSec = 0.1f,
                    globalElapsedSec = i * 0.5f,
                    isPlaying = true
                ),
                assetManager = assetManager
            )
        }
        bitmap.recycle()
    }

    @Test
    fun thumbnailCacheRendersCachesAndClearsCleanly() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manifest = AnimePackLoader(context).loadManifest()
        val assetManager = AnimeAssetManager(context, manifest)

        assertNull(assetManager.getCachedCharacterThumbnail("kenji_sato"))
        val charBmp = assetManager.getOrRenderCharacterThumbnail("kenji_sato")
        assertNotNull(charBmp)
        assertNotNull(assetManager.getCachedCharacterThumbnail("kenji_sato"))

        assertNull(assetManager.getCachedBackgroundThumbnail("tournament_stadium"))
        val bgBmp = assetManager.getOrRenderBackgroundThumbnail("tournament_stadium")
        assertNotNull(bgBmp)
        assertNotNull(assetManager.getCachedBackgroundThumbnail("tournament_stadium"))

        val stats = assetManager.cacheStats.value
        assertTrue(stats.thumbnailCount >= 2)
        assertTrue(stats.approxMemoryKb > 0)

        assetManager.clearCaches()
        val cleared = assetManager.cacheStats.value
        assertEquals(0, cleared.thumbnailCount)
        assertEquals(0, cleared.fullImageCount)
        assertNull(assetManager.getCachedCharacterThumbnail("kenji_sato"))
    }
}
