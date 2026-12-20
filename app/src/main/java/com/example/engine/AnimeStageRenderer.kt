package com.example.engine

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.AnimeScene
import com.example.model.CameraMotion
import com.example.model.CharacterAction
import com.example.model.SceneCharacter
import com.example.model.StagePosition
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

data class StageFrameState(
    val scene: AnimeScene,
    val sceneElapsedSec: Float,
    val globalElapsedSec: Float,
    val isPlaying: Boolean,
    val showDialogueBanner: Boolean = true,
    val showSceneBadge: Boolean = true,
    val previewStaticMouth: Boolean = false
)

data class ActiveDialogueSlice(
    val speaker: SceneCharacter,
    val speakerIndex: Int,
    val localProgress: Float, // 0..1 across this speaker's slice
    val revealedText: String,
    val isActivelyTalking: Boolean
)

class AnimeStageRenderer(context: Context) {

    private val backgroundPainter = ShonenBackgroundPainter()
    private val characterPainter = ShonenCharacterPainter()

    private val displayTypeface: Typeface = runCatching {
        ResourcesCompat.getFont(context, R.font.chakra_petch)
    }.getOrNull()?.let { Typeface.create(it, Typeface.BOLD) } ?: Typeface.DEFAULT_BOLD

    private val bodyTypeface: Typeface = runCatching {
        ResourcesCompat.getFont(context, R.font.plus_jakarta_sans)
    }.getOrNull()?.let { Typeface.create(it, Typeface.BOLD) } ?: Typeface.DEFAULT_BOLD

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = bodyTypeface
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = displayTypeface
    }
    private val path = Path()
    private val rect = RectF()

    fun drawFrame(
        canvas: Canvas,
        width: Float,
        height: Float,
        state: StageFrameState,
        assetManager: AnimeAssetManager
    ) {
        if (width <= 2f || height <= 2f) return
        val scene = state.scene
        val duration = scene.clampedDuration()
        val progress = (state.sceneElapsedSec / duration).coerceIn(0f, 1f)
        val eased = easeInOutCubic(progress)
        val t = state.globalElapsedSec

        // 1. Camera motion transform
        var camZoom = 1.0f
        var camPanX = 0f
        var camPanY = 0f
        var shakeX = 0f
        var shakeY = 0f

        when (scene.cameraMotion) {
            CameraMotion.STATIC -> {
                camZoom = 1.02f + sin(t * 0.8f) * 0.008f
            }
            CameraMotion.ZOOM_IN -> {
                camZoom = 1.0f + eased * 0.16f
                camPanY = -eased * height * 0.03f
            }
            CameraMotion.ZOOM_OUT -> {
                camZoom = 1.18f - eased * 0.16f
                camPanY = -(1f - eased) * height * 0.025f
            }
            CameraMotion.PAN_LEFT -> {
                camZoom = 1.08f
                camPanX = (0.5f - eased) * width * 0.10f
            }
            CameraMotion.PAN_RIGHT -> {
                camZoom = 1.08f
                camPanX = (eased - 0.5f) * width * 0.10f
            }
            CameraMotion.SHAKE -> {
                camZoom = 1.08f + eased * 0.04f
                val decay = (1f - progress * 0.45f).coerceIn(0.45f, 1f)
                val amp = height * 0.016f * decay
                shakeX = (sin(t * 53f) * 0.65f + cos(t * 89f) * 0.35f) * amp
                shakeY = (cos(t * 61f) * 0.65f + sin(t * 97f) * 0.35f) * amp
            }
        }

        val resolvedBg = assetManager.resolveBackground(scene.backgroundId)

        // 2. Backdrop + animated atmosphere
        backgroundPainter.drawBackdrop(
            canvas = canvas,
            width = width,
            height = height,
            visual = resolvedBg,
            backgroundId = scene.backgroundId,
            camZoom = camZoom,
            camPanX = camPanX,
            camPanY = camPanY,
            shakeX = shakeX,
            shakeY = shakeY,
            timeSec = t
        )

        // 3. Determine active speaking dialogue slice
        val activeDialogue = resolveActiveDialogue(scene, state.sceneElapsedSec, state.isPlaying)

        // 4. Cast (1.0x parallax plane)
        canvas.save()
        canvas.translate(width * 0.5f + camPanX + shakeX, height * 0.5f + camPanY + shakeY)
        canvas.scale(camZoom, camZoom)
        canvas.translate(-width * 0.5f, -height * 0.5f)

        val enterProgress = easeOutCubic((state.sceneElapsedSec / 0.32f).coerceIn(0f, 1f))
        val charCount = scene.characters.size
        val baseCharHeight = when (charCount) {
            1 -> height * 0.88f
            2 -> height * 0.82f
            else -> height * 0.76f
        }
        val anchorY = height * 1.02f

        // Draw non-speaking characters first so the active speaker overlaps cleanly
        val ordered = scene.characters.mapIndexed { idx, ch -> idx to ch }
            .sortedBy { (idx, _) -> if (idx == activeDialogue?.speakerIndex) 1 else 0 }

        for ((idx, ch) in ordered) {
            val visual = assetManager.resolveCharacter(ch.characterId)
            val isSpeaking = activeDialogue?.speakerIndex == idx
            val mouth = when {
                state.previewStaticMouth -> if (isSpeaking) 0.45f else 0f
                isSpeaking && state.isPlaying && activeDialogue?.isActivelyTalking == true -> {
                    // Multi-sine syllable-like lip-sync envelope
                    val wave = 0.5f + 0.5f * sin(t * 19.5f + idx) * cos(t * 7.8f + idx * 0.7f)
                    if (wave < 0.22f) 0f else ((wave - 0.22f) / 0.78f).coerceIn(0f, 1f)
                }
                else -> 0f
            }
            val facingRight = when (ch.position) {
                StagePosition.LEFT -> true
                StagePosition.RIGHT -> false
                StagePosition.CENTER -> true
            }
            characterPainter.drawCharacter(
                canvas = canvas,
                visual = visual,
                anchorX = width * ch.position.anchorX,
                anchorY = anchorY,
                heightPx = baseCharHeight,
                facingRight = facingRight,
                expression = ch.expression,
                action = ch.action,
                mouthOpen = mouth,
                isSpeaking = isSpeaking || activeDialogue == null,
                timeSec = t,
                phaseOffset = idx * 1.37f,
                enterProgress = if (state.sceneElapsedSec <= 0.001f && !state.isPlaying) 1f else enterProgress
            )
        }
        canvas.restore()

        // 5. Foreground framing parallax plane (1.35x)
        backgroundPainter.drawForegroundFraming(
            canvas = canvas,
            width = width,
            height = height,
            visual = resolvedBg,
            backgroundId = scene.backgroundId,
            camZoom = camZoom,
            camPanX = camPanX,
            camPanY = camPanY,
            shakeX = shakeX,
            shakeY = shakeY
        )

        // 6. Optional shonen radial action speed lines
        val hasClash = scene.characters.any { it.action == CharacterAction.CLASH }
        val powerUpChar = scene.characters.firstOrNull { it.action == CharacterAction.POWER_UP }
        if (scene.speedLines) {
            drawSpeedLines(canvas, width, height, t)
        }

        // 7. Subtle power-up energy rim glow and impact flash on cut/clash
        if (powerUpChar != null) {
            val def = assetManager.getCharacterDefinition(powerUpChar.characterId)
            val accent = runCatching { Color.parseColor(def.accentHex) }.getOrDefault(Color.parseColor("#FF3B4E"))
            val pulse = 0.65f + 0.35f * sin(t * 14f)
            val edgeAlpha = (56f * pulse).toInt().coerceIn(0, 72)
            fillPaint.shader = LinearGradient(
                0f, 0f, 0f, height * 0.24f,
                Color.argb(edgeAlpha, Color.red(accent), Color.green(accent), Color.blue(accent)),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, width, height * 0.24f, fillPaint)
            fillPaint.shader = null
        }
        if ((scene.speedLines || scene.cameraMotion == CameraMotion.SHAKE || hasClash) && state.sceneElapsedSec in 0.001f..0.24f) {
            val flashAlpha = ((1f - state.sceneElapsedSec / 0.24f) * if (hasClash) 135f else 110f).toInt().coerceIn(0, 135)
            fillPaint.shader = null
            fillPaint.color = Color.argb(flashAlpha, 255, 255, 255)
            canvas.drawRect(0f, 0f, width, height, fillPaint)
        }

        // 8. Soft bottom readability vignette
        fillPaint.shader = LinearGradient(
            0f, height * 0.62f, 0f, height,
            Color.TRANSPARENT, Color.argb(175, 8, 10, 18), Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, height * 0.62f, width, height, fillPaint)
        fillPaint.shader = null

        // 9. Scene badge overlay (top-left, fades gently after 2.4s while playing)
        if (state.showSceneBadge && height >= 160f) {
            val badgeAlpha = if (!state.isPlaying || state.sceneElapsedSec < 2.1f) {
                1f
            } else {
                (1f - (state.sceneElapsedSec - 2.1f) / 0.6f).coerceIn(0f, 1f)
            }
            if (badgeAlpha > 0.02f) {
                drawSceneBadge(canvas, width, height, scene, badgeAlpha)
            }
        }

        // 10. Crisp shonen anime dialogue banner & speaker nameplate
        if (state.showDialogueBanner && activeDialogue != null && height >= 120f) {
            val def = assetManager.getCharacterDefinition(activeDialogue.speaker.characterId)
            val accent = runCatching { Color.parseColor(def.accentHex) }.getOrDefault(Color.parseColor("#FF3B4E"))
            drawDialogueBanner(
                canvas = canvas,
                width = width,
                height = height,
                speakerName = def.displayName.uppercase(),
                accentColor = accent,
                text = if (state.isPlaying) activeDialogue.revealedText else activeDialogue.speaker.dialogueLine,
                showCaret = state.isPlaying && !activeDialogue.isActivelyTalking && (sin(t * 7f) > 0f)
            )
        }
    }

    fun drawCharacterPortrait(
        canvas: Canvas,
        width: Float,
        height: Float,
        characterId: String,
        assetManager: AnimeAssetManager,
        accentHex: String,
        blueprint: ShonenCharacterBlueprint? = null
    ) {
        val accent = runCatching { Color.parseColor(accentHex) }.getOrDefault(Color.parseColor("#FF3B4E"))
        fillPaint.shader = LinearGradient(
            0f, 0f, width, height,
            Color.parseColor("#181D2B"),
            Color.argb(255, (Color.red(accent) * 0.28f + 16).toInt(), (Color.green(accent) * 0.28f + 20).toInt(), (Color.blue(accent) * 0.28f + 32).toInt()),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width, height, fillPaint)
        fillPaint.shader = null

        // Subtle diagonal manga accent stripe
        fillPaint.color = Color.argb(38, Color.red(accent), Color.green(accent), Color.blue(accent))
        path.reset()
        path.moveTo(width * 0.55f, 0f)
        path.lineTo(width, 0f)
        path.lineTo(width * 0.45f, height)
        path.lineTo(0f, height)
        path.close()
        canvas.drawPath(path, fillPaint)

        val visual = blueprint?.let {
            ResolvedCharacterVisual.Builtin(
                builtinId = com.example.model.StarterCatalog.CHAR_REN,
                isFallback = false,
                accentHex = accentHex,
                blueprintOverride = it
            )
        } ?: assetManager.resolveCharacter(characterId)
        characterPainter.drawCharacter(
            canvas = canvas,
            visual = visual,
            anchorX = width * 0.5f,
            anchorY = height * 1.38f,
            heightPx = height * 1.32f,
            facingRight = true,
            expression = com.example.model.CharacterExpression.DETERMINED,
            action = com.example.model.CharacterAction.IDLE,
            mouthOpen = 0f,
            isSpeaking = true,
            timeSec = 0.6f,
            phaseOffset = 0f,
            enterProgress = 1f
        )
    }

    private fun drawSpeedLines(canvas: Canvas, w: Float, h: Float, t: Float) {
        val cx = w * 0.5f
        val cy = h * 0.44f
        val outerR = max(w, h) * 0.85f
        val innerBase = min(w, h) * 0.36f
        val stepFrame = (t * 18f).toInt()
        val count = 52
        fillPaint.shader = null

        for (i in 0 until count) {
            val angle = (i.toFloat() / count.toFloat()) * (2f * PI.toFloat()) + (stepFrame * 0.037f)
            val hash = abs(sin((i * 127.1f + stepFrame * 13.7f)))
            val innerR = innerBase * (0.85f + hash * 0.62f)
            val halfThick = max(1.2f, h * (0.002f + hash * 0.007f))

            val cosA = cos(angle)
            val sinA = sin(angle)
            val perpX = -sinA * halfThick
            val perpY = cosA * halfThick

            val tipX = cx + cosA * innerR
            val tipY = cy + sinA * innerR
            val endX = cx + cosA * outerR
            val endY = cy + sinA * outerR

            path.reset()
            path.moveTo(tipX, tipY)
            path.lineTo(endX + perpX, endY + perpY)
            path.lineTo(endX - perpX, endY - perpY)
            path.close()

            fillPaint.color = if (i % 3 == 0) {
                Color.argb((125 + hash * 90).toInt(), 255, 255, 255)
            } else {
                Color.argb((110 + hash * 85).toInt(), 10, 12, 22)
            }
            canvas.drawPath(path, fillPaint)
        }
    }

    private fun drawSceneBadge(canvas: Canvas, w: Float, h: Float, scene: AnimeScene, alpha: Float) {
        val margin = h * 0.045f
        val textSize = (h * 0.034f).coerceIn(10f, 28f)
        labelPaint.textSize = textSize
        val numText = "SC %02d".format(scene.sceneNumber)
        val titleText = "  ${scene.title.uppercase().take(30)}"
        val numW = labelPaint.measureText(numText)
        val titleW = labelPaint.measureText(titleText)
        val padH = textSize * 0.65f
        val pillH = textSize * 1.75f
        val skew = pillH * 0.25f

        val aInt = (alpha * 255f).toInt().coerceIn(0, 255)
        // Dark ink backing
        path.reset()
        path.moveTo(margin + skew, margin)
        path.lineTo(margin + numW + titleW + padH * 2.2f + skew, margin)
        path.lineTo(margin + numW + titleW + padH * 2.2f, margin + pillH)
        path.lineTo(margin, margin + pillH)
        path.close()
        fillPaint.color = Color.argb((aInt * 0.84f).toInt(), 12, 15, 24)
        canvas.drawPath(path, fillPaint)

        // Crimson scene-number tag
        path.reset()
        path.moveTo(margin + skew, margin)
        path.lineTo(margin + numW + padH * 1.2f + skew, margin)
        path.lineTo(margin + numW + padH * 1.2f, margin + pillH)
        path.lineTo(margin, margin + pillH)
        path.close()
        fillPaint.color = Color.argb(aInt, 255, 59, 78)
        canvas.drawPath(path, fillPaint)

        val baseline = margin + pillH * 0.5f - (labelPaint.descent() + labelPaint.ascent()) * 0.5f
        labelPaint.color = Color.argb(aInt, 255, 255, 255)
        canvas.drawText(numText, margin + padH * 0.65f + skew * 0.4f, baseline, labelPaint)
        canvas.drawText(titleText, margin + numW + padH * 1.25f + skew * 0.3f, baseline, labelPaint)
    }

    private fun drawDialogueBanner(
        canvas: Canvas,
        width: Float,
        height: Float,
        speakerName: String,
        accentColor: Int,
        text: String,
        showCaret: Boolean
    ) {
        val marginX = width * 0.045f
        val marginBottom = height * 0.042f
        val boxH = height * 0.215f
        val boxTop = height - marginBottom - boxH
        val boxLeft = marginX
        val boxRight = width - marginX
        val cut = boxH * 0.14f

        // Crisp dark-ink chamfered panel
        path.reset()
        path.moveTo(boxLeft + cut, boxTop)
        path.lineTo(boxRight, boxTop)
        path.lineTo(boxRight, boxTop + boxH - cut)
        path.lineTo(boxRight - cut, boxTop + boxH)
        path.lineTo(boxLeft, boxTop + boxH)
        path.lineTo(boxLeft, boxTop + cut)
        path.close()

        fillPaint.shader = null
        fillPaint.color = Color.argb(226, 11, 14, 23)
        canvas.drawPath(path, fillPaint)

        // Bright accent left vertical bar
        fillPaint.color = accentColor
        canvas.drawRect(boxLeft, boxTop + cut, boxLeft + max(3f, width * 0.006f), boxTop + boxH, fillPaint)

        // Crisp border stroke
        strokePaint.color = Color.argb(215, 240, 244, 255)
        strokePaint.strokeWidth = max(1.5f, height * 0.0042f)
        canvas.drawPath(path, strokePaint)

        // Overlapping skewed speaker nameplate
        val nameSize = (height * 0.036f).coerceIn(10f, 30f)
        labelPaint.textSize = nameSize
        val nameW = labelPaint.measureText(speakerName)
        val tagPadX = nameSize * 0.85f
        val tagH = nameSize * 1.55f
        val tagSkew = tagH * 0.28f
        val tagLeft = boxLeft + width * 0.022f
        val tagTop = boxTop - tagH * 0.72f

        path.reset()
        path.moveTo(tagLeft + tagSkew, tagTop)
        path.lineTo(tagLeft + nameW + tagPadX * 2f + tagSkew, tagTop)
        path.lineTo(tagLeft + nameW + tagPadX * 2f, tagTop + tagH)
        path.lineTo(tagLeft, tagTop + tagH)
        path.close()
        fillPaint.color = accentColor
        canvas.drawPath(path, fillPaint)
        strokePaint.color = Color.parseColor("#0D1018")
        strokePaint.strokeWidth = max(1.5f, height * 0.004f)
        canvas.drawPath(path, strokePaint)

        val nameBaseline = tagTop + tagH * 0.5f - (labelPaint.descent() + labelPaint.ascent()) * 0.5f
        labelPaint.color = if (isLightColor(accentColor)) Color.parseColor("#0D1018") else Color.WHITE
        canvas.drawText(speakerName, tagLeft + tagPadX + tagSkew * 0.35f, nameBaseline, labelPaint)

        // Wrapped subtitle dialogue text
        val textSize = (height * 0.044f).coerceIn(11f, 36f)
        textPaint.textSize = textSize
        textPaint.color = Color.parseColor("#F5F7FF")
        textPaint.setShadowLayer(2f, 1f, 1.5f, Color.argb(180, 0, 0, 0))
        val textLeft = boxLeft + width * 0.032f
        val textWidth = (boxRight - boxLeft - width * 0.075f).toInt().coerceAtLeast(40)
        val display = text.ifEmpty { " " }

        val layout = StaticLayout.Builder.obtain(display, 0, display.length, textPaint, textWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, 1.15f)
            .setMaxLines(3)
            .build()

        val textTop = boxTop + tagH * 0.28f + ((boxH - tagH * 0.28f - layout.height) * 0.5f).coerceAtLeast(0f)
        canvas.save()
        canvas.translate(textLeft, textTop)
        layout.draw(canvas)
        canvas.restore()

        // Blinking anime advance triangle
        if (showCaret) {
            val tri = height * 0.018f
            val tx = boxRight - width * 0.028f
            val ty = boxTop + boxH - height * 0.026f
            path.reset()
            path.moveTo(tx - tri, ty - tri * 0.7f)
            path.lineTo(tx + tri, ty - tri * 0.7f)
            path.lineTo(tx, ty + tri * 0.7f)
            path.close()
            fillPaint.color = accentColor
            canvas.drawPath(path, fillPaint)
        }
    }

    private fun isLightColor(color: Int): Boolean {
        val luminance = (0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)) / 255.0
        return luminance > 0.62
    }

    private fun easeInOutCubic(x: Float): Float =
        if (x < 0.5f) 4f * x * x * x else 1f - (-2f * x + 2f) * (-2f * x + 2f) * (-2f * x + 2f) / 2f

    private fun easeOutCubic(x: Float): Float {
        val inv = 1f - x
        return 1f - inv * inv * inv
    }

    companion object {
        fun resolveActiveDialogue(
            scene: AnimeScene,
            sceneElapsedSec: Float,
            isPlaying: Boolean
        ): ActiveDialogueSlice? {
            val speakers = scene.characters.mapIndexedNotNull { idx, ch ->
                if (ch.dialogueLine.isNotBlank()) idx to ch else null
            }
            if (speakers.isEmpty()) return null
            val duration = scene.clampedDuration()
            val totalWeight = speakers.sumOf { it.second.dialogueLine.length.coerceAtLeast(10) }.toFloat()
            val clampedElapsed = sceneElapsedSec.coerceIn(0f, duration)

            var cursor = 0f
            for ((idx, ch) in speakers) {
                val sliceDur = duration * (ch.dialogueLine.length.coerceAtLeast(10) / totalWeight)
                val end = cursor + sliceDur
                if (clampedElapsed <= end || (idx == speakers.last().first)) {
                    val localProgress = if (sliceDur <= 0.01f) 1f else ((clampedElapsed - cursor) / sliceDur).coerceIn(0f, 1f)
                    // Typewriter completes within first 78% of the speaker's slice so viewer can savor the full line
                    val typeProgress = (localProgress / 0.78f).coerceIn(0f, 1f)
                    val charCount = (ch.dialogueLine.length * typeProgress).toInt().coerceIn(0, ch.dialogueLine.length)
                    return ActiveDialogueSlice(
                        speaker = ch,
                        speakerIndex = idx,
                        localProgress = localProgress,
                        revealedText = ch.dialogueLine.take(charCount.coerceAtLeast(1)),
                        isActivelyTalking = isPlaying && typeProgress < 0.99f
                    )
                }
                cursor = end
            }
            val first = speakers.first()
            return ActiveDialogueSlice(first.second, first.first, 1f, first.second.dialogueLine, false)
        }
    }
}
