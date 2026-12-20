package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import com.example.model.CharacterAction
import com.example.model.CharacterExpression
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sin

class ShonenCharacterPainter {

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val path = Path()
    private val tmpPath = Path()
    private val rect = RectF()
    private val srcRect = Rect()
    private val inkColor = Color.parseColor("#10121B")

    private val parts = ShonenCharacterParts(fillPaint, strokePaint, path, tmpPath, rect, inkColor)

    fun drawCharacter(
        canvas: Canvas,
        visual: ResolvedCharacterVisual,
        anchorX: Float,
        anchorY: Float,
        heightPx: Float,
        facingRight: Boolean,
        expression: CharacterExpression,
        action: CharacterAction,
        mouthOpen: Float,
        isSpeaking: Boolean,
        timeSec: Float,
        phaseOffset: Float,
        enterProgress: Float
    ) {
        val t = timeSec + phaseOffset
        val exhaustedSlouch = if (expression == CharacterExpression.EXHAUSTED) heightPx * 0.024f else 0f
        val breathRate = if (expression == CharacterExpression.EXHAUSTED) 5.2f else 2.5f
        val breath = sin(t * breathRate) * heightPx * 0.0085f
        val talkBob = if (isSpeaking || action == CharacterAction.TALK) {
            abs(sin(t * 11.5f)) * heightPx * 0.011f * (0.35f + mouthOpen * 0.65f)
        } else 0f
        val powerShakeX = if (action == CharacterAction.POWER_UP) sin(t * 48f) * heightPx * 0.007f else 0f
        val jumpLift = when (action) {
            CharacterAction.JUMP -> (0.04f + abs(sin(t * 8f)) * 0.055f) * heightPx
            CharacterAction.FLY -> (0.025f + abs(sin(t * 3f)) * 0.022f) * heightPx
            CharacterAction.LAND -> -abs(sin(t * 11f)) * heightPx * 0.015f
            else -> 0f
        }

        val leanDeg = when (action) {
            CharacterAction.DASH, CharacterAction.THROW, CharacterAction.SWORD_DRAW -> 12.0f
            CharacterAction.CLASH, CharacterAction.LAND -> 6.5f
            CharacterAction.POINT, CharacterAction.POSE -> 4.0f
            CharacterAction.DODGE, CharacterAction.SNEAK -> -15.5f
            CharacterAction.TALK -> if (isSpeaking) 1.8f else 0f
            CharacterAction.POWER_UP, CharacterAction.CAST_SPELL -> -2.5f
            CharacterAction.JUMP, CharacterAction.FLY, CharacterAction.CHEER -> -7.0f
            CharacterAction.KNEEL -> 8.0f
            CharacterAction.LAUGH -> 3.5f
            CharacterAction.CRY -> 5.0f
            CharacterAction.IDLE -> if (expression == CharacterExpression.EXHAUSTED || expression == CharacterExpression.SAD) 3.5f else 0f
            else -> 0f
        }
        val dodgeShiftX = if (action == CharacterAction.DODGE || action == CharacterAction.SNEAK) -heightPx * 0.07f else 0f
        val dir = if (facingRight) 1f else -1f
        val entrySlide = (1f - enterProgress) * heightPx * 0.14f * -dir
        val focusScale = if (isSpeaking) 1.04f else 0.965f

        canvas.save()
        canvas.translate(anchorX + entrySlide + dodgeShiftX * dir + powerShakeX, anchorY - breath - talkBob - jumpLift + exhaustedSlouch)
        canvas.scale(dir * focusScale, focusScale)
        canvas.rotate(leanDeg)

        when (visual) {
            is ResolvedCharacterVisual.SingleBitmap -> {
                drawBitmapSprite(canvas, visual.bitmap, heightPx, action, mouthOpen, isSpeaking, t)
            }
            is ResolvedCharacterVisual.LayeredBitmaps -> {
                drawLayeredSprite(canvas, visual, heightPx, expression, action, mouthOpen, t)
            }
            is ResolvedCharacterVisual.Builtin -> {
                val bp = visual.blueprintOverride ?: ShonenCharacterCatalog.getBlueprint(visual.builtinId, visual.accentHex)
                val p = bp.palette
                when (action) {
                    CharacterAction.DASH -> {
                        drawActionAura(canvas, heightPx, p.aura, t, intense = false)
                        drawAfterimage(canvas, heightPx, p.aura, -0.09f, -0.015f, 72)
                    }
                    CharacterAction.POWER_UP -> {
                        drawActionAura(canvas, heightPx, p.aura, t, intense = true)
                    }
                    CharacterAction.DODGE -> {
                        drawAfterimage(canvas, heightPx, p.aura, 0.12f, -0.02f, 80)
                        drawAfterimage(canvas, heightPx, p.aura, 0.22f, -0.03f, 42)
                    }
                    CharacterAction.CAST_SPELL, CharacterAction.HEAL -> drawActionAura(canvas, heightPx, p.aura, t, intense = action == CharacterAction.CAST_SPELL)
                    CharacterAction.JUMP, CharacterAction.FLY -> drawAfterimage(canvas, heightPx, p.aura, -0.02f, 0.10f, 48)
                    CharacterAction.LAND -> drawImpactEffect(canvas, heightPx, p.jacketTrim, t)
                    CharacterAction.SPIN -> {
                        strokePaint.color = Color.argb(170, Color.red(p.aura), Color.green(p.aura), Color.blue(p.aura))
                        strokePaint.strokeWidth = heightPx * 0.008f
                        canvas.drawArc(-heightPx * 0.35f, -heightPx * 0.85f, heightPx * 0.35f, -heightPx * 0.14f, -160f + sin(t * 6f) * 30f, 250f, false, strokePaint)
                    }
                    else -> {
                        if (isSpeaking && mouthOpen > 0.1f) {
                            fillPaint.shader = RadialGradient(
                                0f, -heightPx * 0.56f, heightPx * 0.34f,
                                intArrayOf(
                                    Color.argb(60, Color.red(p.aura), Color.green(p.aura), Color.blue(p.aura)),
                                    Color.TRANSPARENT
                                ),
                                floatArrayOf(0.2f, 1f),
                                Shader.TileMode.CLAMP
                            )
                            canvas.drawCircle(0f, -heightPx * 0.56f, heightPx * 0.34f, fillPaint)
                            fillPaint.shader = null
                        }
                    }
                }
                drawBuiltinHero(canvas, heightPx, bp, expression, action, mouthOpen.coerceIn(0f, 1f), t)
            }
        }
        canvas.restore()
    }

    private fun drawBitmapSprite(
        canvas: Canvas,
        bitmap: Bitmap,
        heightPx: Float,
        action: CharacterAction,
        mouthOpen: Float,
        isSpeaking: Boolean,
        t: Float
    ) {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return
        val aspect = bitmap.width.toFloat() / bitmap.height.toFloat()
        val drawH = heightPx * (1f + if (isSpeaking) mouthOpen * 0.018f else 0f)
        val drawW = drawH * aspect
        if (action == CharacterAction.DASH || action == CharacterAction.POWER_UP) {
            drawActionAura(canvas, heightPx, Color.parseColor("#18E0FF"), t, intense = action == CharacterAction.POWER_UP)
        }
        srcRect.set(0, 0, bitmap.width, bitmap.height)
        rect.set(-drawW * 0.5f, -drawH, drawW * 0.5f, drawH * 0.05f)
        canvas.drawBitmap(bitmap, srcRect, rect, bitmapPaint)
    }

    private fun drawLayeredSprite(
        canvas: Canvas,
        layers: ResolvedCharacterVisual.LayeredBitmaps,
        heightPx: Float,
        expression: CharacterExpression,
        action: CharacterAction,
        mouthOpen: Float,
        t: Float
    ) {
        fun drawIfPresent(bmp: Bitmap?, dy: Float = 0f) {
            if (bmp == null || bmp.isRecycled || bmp.width <= 0 || bmp.height <= 0) return
            val aspect = bmp.width.toFloat() / bmp.height.toFloat()
            val drawW = heightPx * aspect
            srcRect.set(0, 0, bmp.width, bmp.height)
            rect.set(-drawW * 0.5f, -heightPx + dy, drawW * 0.5f, heightPx * 0.05f + dy)
            canvas.drawBitmap(bmp, srcRect, rect, bitmapPaint)
        }
        val sway = sin(t * 3.1f) * heightPx * 0.005f
        drawIfPresent(layers.hairBack, sway)
        drawIfPresent(layers.torso)
        drawIfPresent(layers.head)
        drawIfPresent(layers.eyesByExpression[expression] ?: layers.eyesByExpression[CharacterExpression.NEUTRAL])
        val mouth = when {
            mouthOpen > 0.62f -> layers.mouthOpen ?: layers.mouthHalf ?: layers.mouthClosed
            mouthOpen > 0.22f -> layers.mouthHalf ?: layers.mouthOpen ?: layers.mouthClosed
            else -> layers.mouthClosed ?: layers.mouthHalf
        }
        drawIfPresent(mouth)
        drawIfPresent(layers.hairFront, sway * 0.5f)
        drawIfPresent(layers.armsByAction[action] ?: layers.armsByAction[CharacterAction.IDLE])
        drawIfPresent(layers.prop, sway)
    }

    private fun drawActionAura(canvas: Canvas, u: Float, auraColor: Int, t: Float, intense: Boolean) {
        val pulse = 0.88f + 0.16f * sin(t * 20f)
        val radius = u * (if (intense) 0.62f else 0.48f) * pulse
        val r = Color.red(auraColor)
        val g = Color.green(auraColor)
        val b = Color.blue(auraColor)

        fillPaint.shader = RadialGradient(
            0f, -u * 0.52f, radius,
            intArrayOf(Color.argb(if (intense) 205 else 150, r, g, b), Color.argb(55, r, g, b), Color.TRANSPARENT),
            floatArrayOf(0.25f, 0.72f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(0f, -u * 0.52f, radius, fillPaint)
        fillPaint.shader = null

        val range = if (intense) -4..4 else -3..3
        fillPaint.color = Color.argb(if (intense) 200 else 170, r, g, b)
        for (i in range) {
            val bx = i * u * 0.085f
            val spikeH = u * ((if (intense) 0.46f else 0.26f) + (abs(i) % 2) * 0.15f + 0.08f * sin(t * 26f + i * 1.3f))
            path.reset()
            path.moveTo(bx - u * 0.055f, u * 0.04f)
            path.lineTo(bx - u * 0.015f, -u * 0.58f - spikeH * 0.62f)
            path.lineTo(bx + u * 0.055f, u * 0.04f)
            path.close()
            canvas.drawPath(path, fillPaint)
        }

        if (intense) {
            // Crackling jagged shonen lightning arcs for POWER_UP
            strokePaint.color = Color.WHITE
            strokePaint.strokeWidth = max(1.6f, u * 0.006f)
            for (side in floatArrayOf(-1f, 1f)) {
                val jitter = sin(t * 34f + side) * u * 0.025f
                path.reset()
                path.moveTo(side * u * 0.28f, -u * 0.08f)
                path.lineTo(side * u * 0.36f + jitter, -u * 0.36f)
                path.lineTo(side * u * 0.26f - jitter, -u * 0.62f)
                path.lineTo(side * u * 0.38f + jitter, -u * 0.90f)
                canvas.drawPath(path, strokePaint)
            }
        }
    }

    private fun drawAfterimage(canvas: Canvas, u: Float, auraColor: Int, dx: Float, dy: Float, alpha: Int) {
        canvas.save()
        canvas.translate(u * dx, u * dy)
        fillPaint.shader = null
        fillPaint.color = Color.argb(alpha, Color.red(auraColor), Color.green(auraColor), Color.blue(auraColor))
        canvas.drawOval(-u * 0.14f, -u * 0.88f, u * 0.14f, -u * 0.52f, fillPaint)
        rect.set(-u * 0.25f, -u * 0.47f, u * 0.25f, u * 0.08f)
        canvas.drawRoundRect(rect, u * 0.08f, u * 0.08f, fillPaint)
        canvas.restore()
    }

    private fun drawBuiltinHero(
        canvas: Canvas,
        u: Float,
        bp: ShonenCharacterBlueprint,
        expression: CharacterExpression,
        action: CharacterAction,
        mouthOpen: Float,
        t: Float
    ) {
        val p = bp.palette
        val inkW = max(1.8f, u * 0.0092f)
        val thinInk = max(1.2f, u * 0.0052f)
        val windAmp = when (action) {
            CharacterAction.POWER_UP -> 0.048f
            CharacterAction.DASH, CharacterAction.DODGE, CharacterAction.JUMP, CharacterAction.FLY, CharacterAction.SPIN -> 0.036f
            CharacterAction.THROW, CharacterAction.SWORD_DRAW -> 0.029f
            else -> 0.014f
        }
        val wind = sin(t * (if (action == CharacterAction.POWER_UP) 9.5f else 4.2f)) * u * windAmp
        val sw = u * bp.build.shoulderFactor
        val headW = u * bp.build.headFactor
        val neckW = u * bp.build.neckFactor

        // 1. Back hair & cloaks/scarf tail
        parts.drawBackHair(canvas, u, bp.hair, p, inkW, wind)
        parts.drawBackOutfit(canvas, u, bp.outfit, p, inkW, wind)

        // 2. Torso & outfit
        parts.drawTorso(canvas, u, sw, bp.outfit, p, inkW, thinInk)

        // 3. Neck + sharp chin cel shadow
        path.reset()
        path.moveTo(-neckW, -u * 0.56f)
        path.lineTo(neckW, -u * 0.56f)
        path.lineTo(neckW * 1.18f, -u * 0.42f)
        path.lineTo(-neckW * 1.18f, -u * 0.42f)
        path.close()
        fillPaint.shader = null
        fillPaint.color = p.skin
        canvas.drawPath(path, fillPaint)

        tmpPath.reset()
        tmpPath.moveTo(-neckW * 1.05f, -u * 0.55f)
        tmpPath.lineTo(neckW * 1.05f, -u * 0.55f)
        tmpPath.lineTo(neckW * 0.65f, -u * 0.46f)
        tmpPath.lineTo(-neckW * 1.1f, -u * 0.45f)
        tmpPath.close()
        fillPaint.color = p.skinShadow
        canvas.drawPath(tmpPath, fillPaint)
        strokePaint.color = inkColor
        strokePaint.strokeWidth = inkW * 0.85f
        canvas.drawLine(-neckW, -u * 0.54f, -neckW * 1.15f, -u * 0.43f, strokePaint)
        canvas.drawLine(neckW, -u * 0.54f, neckW * 1.15f, -u * 0.43f, strokePaint)

        // 4. Collar / Scarf wrap
        parts.drawCollar(canvas, u, bp.outfit, p, inkW, thinInk)

        // 5. Ears
        for (side in floatArrayOf(-1f, 1f)) {
            val ex = side * (headW * 0.98f)
            val ey = -u * 0.665f
            rect.set(ex - u * 0.022f, ey - u * 0.042f, ex + u * 0.022f, ey + u * 0.042f)
            fillPaint.color = p.skin
            canvas.drawOval(rect, fillPaint)
            strokePaint.strokeWidth = inkW * 0.78f
            canvas.drawOval(rect, strokePaint)
        }

        // 6. Angular tapered shonen jawline
        val chinShift = u * 0.012f
        val chinY = u * bp.build.chinY
        val crownY = -u * 0.845f
        path.reset()
        path.moveTo(-headW, -u * 0.70f)
        path.cubicTo(-headW, -u * 0.82f, -headW * 0.52f, crownY, chinShift * 0.3f, crownY)
        path.cubicTo(headW * 0.58f, crownY, headW, -u * 0.82f, headW, -u * 0.70f)
        path.lineTo(headW * 0.89f, -u * 0.595f)
        path.lineTo(chinShift + u * 0.016f, chinY + u * 0.008f)
        path.quadTo(chinShift, chinY, chinShift - u * 0.016f, chinY + u * 0.008f)
        path.lineTo(-headW * 0.89f, -u * 0.595f)
        path.close()
        fillPaint.color = p.skin
        canvas.drawPath(path, fillPaint)

        canvas.save()
        canvas.clipPath(path)
        fillPaint.color = p.skinShadow
        tmpPath.reset()
        tmpPath.moveTo(-headW * 1.1f, crownY)
        tmpPath.lineTo(-headW * 0.55f, crownY)
        tmpPath.lineTo(-headW * 0.68f, -u * 0.62f)
        tmpPath.lineTo(chinShift - u * 0.025f, chinY)
        tmpPath.lineTo(-headW * 1.1f, chinY)
        tmpPath.close()
        canvas.drawPath(tmpPath, fillPaint)
        canvas.restore()

        strokePaint.color = inkColor
        strokePaint.strokeWidth = inkW * 0.92f
        canvas.drawPath(path, strokePaint)

        // 7. Eyes with periodic blinking
        val blinkCycle = ((t % 3.6f) + 3.6f) % 3.6f
        val isBlinking = expression != CharacterExpression.SHOCKED && blinkCycle in 3.38f..3.52f
        val eyeY = -u * 0.665f
        val eyeSpacing = headW * 0.44f
        drawAnimeEye(canvas, u, -eyeSpacing + chinShift, eyeY, true, bp.eyeShape, p, expression, isBlinking, inkW, thinInk)
        drawAnimeEye(canvas, u, eyeSpacing + chinShift, eyeY, false, bp.eyeShape, p, expression, isBlinking, inkW, thinInk)

        // 8. Minimal sharp anime nose
        val noseX = chinShift + u * 0.005f
        fillPaint.color = p.skinShadow
        path.reset()
        path.moveTo(noseX, -u * 0.635f)
        path.lineTo(noseX - u * 0.011f, -u * 0.604f)
        path.lineTo(noseX + u * 0.004f, -u * 0.604f)
        path.close()
        canvas.drawPath(path, fillPaint)
        strokePaint.color = inkColor
        strokePaint.strokeWidth = thinInk * 0.95f
        canvas.drawLine(noseX + u * 0.001f, -u * 0.625f, noseX + u * 0.005f, -u * 0.604f, strokePaint)

        // 9. Expression-specific mouth shapes and dialogue lip-sync
        drawAnimeMouth(canvas, u, chinShift, -u * 0.558f, expression, mouthOpen, inkW, thinInk)

        // 10. Expression blush / exhaustion scuff marks
        if (expression == CharacterExpression.HAPPY) {
            strokePaint.color = Color.argb(150, 255, 95, 115)
            strokePaint.strokeWidth = thinInk * 0.9f
            for (side in floatArrayOf(-1f, 1f)) {
                val bx = side * eyeSpacing * 1.18f + chinShift
                for (k in -1..1) {
                    val ox = k * u * 0.011f
                    canvas.drawLine(bx + ox, -u * 0.618f, bx + ox - u * 0.006f, -u * 0.605f, strokePaint)
                }
            }
        } else if (expression == CharacterExpression.EXHAUSTED) {
            // Subtle battle scuff cross-hatch on cheek
            strokePaint.color = Color.argb(145, 70, 50, 45)
            strokePaint.strokeWidth = thinInk * 0.8f
            val bx = eyeSpacing * 1.15f + chinShift
            for (k in -1..1) {
                canvas.drawLine(bx + k * u * 0.009f, -u * 0.618f, bx + k * u * 0.005f, -u * 0.600f, strokePaint)
            }
            // Blue anime sweat drop
            fillPaint.color = Color.parseColor("#7DD3FC")
            path.reset()
            path.moveTo(-headW * 0.72f, -u * 0.72f)
            path.quadTo(-headW * 0.62f, -u * 0.67f, -headW * 0.72f, -u * 0.65f)
            path.quadTo(-headW * 0.82f, -u * 0.67f, -headW * 0.72f, -u * 0.72f)
            path.close()
            canvas.drawPath(path, fillPaint)
            strokePaint.color = inkColor
            canvas.drawPath(path, strokePaint)
        }

        // 11. Face accessories (scars, masks, glasses, etc. behind or over eyes)
        if (bp.accessory != FaceAccessory.FOREHEAD_HEADBAND && bp.accessory != FaceAccessory.HORN_CREST &&
            bp.accessory != FaceAccessory.CROWN && bp.accessory != FaceAccessory.FLOWER_CLIP
        ) {
            parts.drawFaceAccessory(canvas, u, headW, chinShift, eyeY, eyeSpacing, bp.accessory, p, inkW, thinInk, wind)
        }

        // 12. Front layered hair + crown highlight
        parts.drawFrontHair(canvas, u, bp.hair, p, inkW, wind)

        // 13. Headband / Horns drawn crisp above hair crown
        if (bp.accessory == FaceAccessory.FOREHEAD_HEADBAND || bp.accessory == FaceAccessory.HORN_CREST ||
            bp.accessory == FaceAccessory.CROWN || bp.accessory == FaceAccessory.FLOWER_CLIP
        ) {
            parts.drawFaceAccessory(canvas, u, headW, chinShift, eyeY, eyeSpacing, bp.accessory, p, inkW, thinInk, wind)
        }

        // 14. Eyebrows crisp above bangs
        drawEyebrows(canvas, u, eyeSpacing, chinShift, eyeY - u * 0.052f, p.hairShadow, expression, inkW)

        // 15. Expression VFX
        drawExpressionVfx(canvas, u, headW, expression, thinInk)

        // 16. Action poses (POINT / TALK / CLASH / DODGE swoosh)
        when (action) {
            CharacterAction.POINT -> drawPointingArm(canvas, u, sw, p, inkW, thinInk)
            CharacterAction.TALK -> drawGestureArm(canvas, u, sw, p, inkW, t)
            CharacterAction.CLASH -> parts.drawClashWeapon(canvas, u, sw, bp.weapon, p, inkW, t)
            CharacterAction.DODGE -> {
                strokePaint.color = Color.argb(190, 255, 255, 255)
                strokePaint.strokeWidth = inkW * 0.9f
                canvas.drawArc(-u * 0.36f, -u * 0.85f, u * 0.38f, -u * 0.15f, -40f, 80f, false, strokePaint)
            }
            else -> Unit
        }
        drawActionPose(canvas, u, sw, p, inkW, thinInk, action, t, bp.weapon)
    }

    private fun drawAnimeEye(
        canvas: Canvas,
        u: Float,
        cx: Float,
        cy: Float,
        isLeft: Boolean,
        shape: EyeShape,
        p: ShonenCharacterPalette,
        expression: CharacterExpression,
        blinking: Boolean,
        inkW: Float,
        thinInk: Float
    ) {
        val ew = u * shape.widthFactor
        val eh = u * shape.heightFactor
        val outerSign = if (isLeft) -1f else 1f

        if (blinking || expression == CharacterExpression.HAPPY || expression == CharacterExpression.LAUGHING) {
            strokePaint.color = inkColor
            strokePaint.strokeWidth = inkW * 1.15f
            path.reset()
            val smilingEyes = expression == CharacterExpression.HAPPY || expression == CharacterExpression.LAUGHING
            path.moveTo(cx - ew * 0.9f, cy + if (smilingEyes) u * 0.005f else 0f)
            val ctrlY = if (smilingEyes) cy - eh * 0.95f else cy + eh * 0.45f
            path.quadTo(cx, ctrlY, cx + ew * 0.9f, cy + if (smilingEyes) u * 0.005f else 0f)
            canvas.drawPath(path, strokePaint)
            return
        }

        val topTilt = when (expression) {
            CharacterExpression.ANGRY -> eh * 0.50f
            CharacterExpression.DETERMINED -> eh * 0.25f
            CharacterExpression.SMUG -> if (isLeft) eh * 0.38f else eh * 0.20f
            CharacterExpression.EXHAUSTED, CharacterExpression.SLEEPY, CharacterExpression.BORED, CharacterExpression.SAD -> -eh * 0.12f
            CharacterExpression.SHOCKED, CharacterExpression.FEARFUL, CharacterExpression.CURIOUS, CharacterExpression.LOVE_STRUCK -> -eh * 0.22f
            CharacterExpression.CONFUSED, CharacterExpression.WORRIED -> -eh * 0.12f
            CharacterExpression.DISGUSTED, CharacterExpression.EVIL_GRIN -> eh * 0.42f
            CharacterExpression.EMBARRASSED, CharacterExpression.TEARY, CharacterExpression.PAINED -> eh * 0.08f
            CharacterExpression.PROUD, CharacterExpression.RELIEVED -> -eh * 0.06f
            CharacterExpression.LAUGHING -> eh * 0.02f
            else -> 0f
        }
        val heightMult = when (expression) {
            CharacterExpression.SHOCKED -> 1.25f
            CharacterExpression.SMUG -> 0.72f
            CharacterExpression.EXHAUSTED, CharacterExpression.SLEEPY -> 0.62f
            CharacterExpression.BORED -> 0.68f
            CharacterExpression.SAD, CharacterExpression.TEARY, CharacterExpression.PAINED -> 0.78f
            CharacterExpression.DISGUSTED -> 0.82f
            CharacterExpression.EMBARRASSED, CharacterExpression.WORRIED -> 0.92f
            CharacterExpression.FEARFUL, CharacterExpression.LOVE_STRUCK, CharacterExpression.CURIOUS -> 1.22f
            CharacterExpression.CONFUSED -> 1.08f
            else -> 1.0f
        }
        val hNow = eh * heightMult
        val innerX = cx - outerSign * ew * 0.85f
        val outerX = cx + outerSign * ew * 0.95f

        path.reset()
        path.moveTo(innerX, cy + topTilt)
        path.quadTo(cx, cy - hNow * 1.05f + topTilt * 0.3f, outerX, cy - hNow * 0.25f)
        path.lineTo(outerX - outerSign * ew * 0.20f, cy + hNow * 0.65f)
        path.quadTo(cx, cy + hNow * 0.92f, innerX + outerSign * ew * 0.12f, cy + hNow * 0.55f)
        path.close()

        fillPaint.shader = null
        fillPaint.color = Color.parseColor("#FAFBFD")
        canvas.drawPath(path, fillPaint)

        canvas.save()
        canvas.clipPath(path)
        fillPaint.color = Color.parseColor("#D6DCEB")
        canvas.drawRect(cx - ew * 1.1f, cy - hNow * 1.2f, cx + ew * 1.1f, cy - hNow * 0.28f, fillPaint)

        val irisR = if (expression == CharacterExpression.SHOCKED) hNow * 0.46f else eh * 0.82f
        val irisX = cx + u * 0.004f
        val irisY = cy + hNow * 0.06f
        if (expression == CharacterExpression.LOVE_STRUCK) {
            fillPaint.color = p.eyeIrisTop
            path.reset()
            path.moveTo(irisX, irisY + irisR * 0.85f)
            path.cubicTo(irisX - irisR * 1.45f, irisY - irisR * 0.02f, irisX - irisR * 0.75f, irisY - irisR * 1.05f, irisX, irisY - irisR * 0.40f)
            path.cubicTo(irisX + irisR * 0.75f, irisY - irisR * 1.05f, irisX + irisR * 1.45f, irisY - irisR * 0.02f, irisX, irisY + irisR * 0.85f)
            path.close()
            canvas.drawPath(path, fillPaint)
            fillPaint.color = Color.WHITE
            canvas.drawCircle(irisX - irisR * 0.28f, irisY - irisR * 0.36f, irisR * 0.16f, fillPaint)
        } else {
            fillPaint.shader = LinearGradient(irisX, irisY - irisR, irisX, irisY + irisR, p.eyeIrisTop, p.eyeIrisBottom, Shader.TileMode.CLAMP)
            canvas.drawOval(irisX - irisR * 0.86f, irisY - irisR, irisX + irisR * 0.86f, irisY + irisR, fillPaint)
            fillPaint.shader = null

            val pupilR = if (expression == CharacterExpression.SHOCKED || expression == CharacterExpression.FEARFUL) irisR * 0.34f else irisR * 0.46f
            fillPaint.color = Color.parseColor("#0B0D14")
            canvas.drawOval(irisX - pupilR * 0.78f, irisY - pupilR, irisX + pupilR * 0.78f, irisY + pupilR, fillPaint)

            fillPaint.color = Color.argb(175, 255, 255, 255)
            canvas.drawArc(irisX - irisR * 0.56f, irisY + irisR * 0.08f, irisX + irisR * 0.56f, irisY + irisR * 0.78f, 15f, 150f, false, fillPaint)

            fillPaint.color = Color.WHITE
            canvas.drawCircle(irisX + irisR * 0.38f, irisY - irisR * 0.36f, irisR * 0.28f, fillPaint)
            canvas.drawCircle(irisX - irisR * 0.30f, irisY + irisR * 0.28f, irisR * 0.14f, fillPaint)
        }
        canvas.restore()

        strokePaint.color = inkColor
        strokePaint.strokeWidth = inkW * shape.lashFactor
        tmpPath.reset()
        tmpPath.moveTo(innerX, cy + topTilt)
        tmpPath.quadTo(cx, cy - hNow * 1.05f + topTilt * 0.3f, outerX + outerSign * ew * 0.12f, cy - hNow * 0.34f)
        canvas.drawPath(tmpPath, strokePaint)

        strokePaint.strokeWidth = thinInk * 0.85f
        canvas.drawLine(outerX - outerSign * ew * 0.18f, cy + hNow * 0.65f, innerX + outerSign * ew * 0.22f, cy + hNow * 0.62f, strokePaint)
    }

    private fun drawEyebrows(
        canvas: Canvas,
        u: Float,
        eyeSpacing: Float,
        chinShift: Float,
        by: Float,
        browColor: Int,
        expression: CharacterExpression,
        inkW: Float
    ) {
        val bw = u * 0.044f
        strokePaint.color = inkColor
        strokePaint.strokeWidth = inkW * 1.05f

        for (isLeft in booleanArrayOf(true, false)) {
            val outerSign = if (isLeft) -1f else 1f
            val cx = (if (isLeft) -eyeSpacing else eyeSpacing) + chinShift
            val innerX = cx - outerSign * bw * 0.9f
            val outerX = cx + outerSign * bw * 0.95f

            val (innerDy, outerDy, archDy) = when (expression) {
                CharacterExpression.ANGRY -> Triple(u * 0.024f, -u * 0.016f, -u * 0.002f)
                CharacterExpression.DETERMINED -> Triple(u * 0.014f, -u * 0.011f, -u * 0.004f)
                CharacterExpression.SHOCKED -> Triple(-u * 0.022f, -u * 0.010f, -u * 0.028f)
                CharacterExpression.HAPPY -> Triple(-u * 0.008f, -u * 0.002f, -u * 0.016f)
                CharacterExpression.SMUG -> if (isLeft) Triple(u * 0.012f, -u * 0.004f, 0f) else Triple(-u * 0.004f, -u * 0.016f, -u * 0.024f)
                CharacterExpression.EXHAUSTED, CharacterExpression.SLEEPY, CharacterExpression.BORED -> Triple(-u * 0.010f, u * 0.014f, -u * 0.004f)
                CharacterExpression.SAD, CharacterExpression.TEARY -> Triple(-u * 0.022f, u * 0.004f, -u * 0.016f)
                CharacterExpression.FEARFUL, CharacterExpression.WORRIED -> Triple(-u * 0.020f, -u * 0.006f, -u * 0.025f)
                CharacterExpression.CONFUSED -> if (isLeft) Triple(-u * 0.010f, u * 0.003f, -u * 0.02f) else Triple(u * 0.005f, -u * 0.012f, -u * 0.006f)
                CharacterExpression.EMBARRASSED, CharacterExpression.LOVE_STRUCK -> Triple(-u * 0.016f, -u * 0.008f, -u * 0.022f)
                CharacterExpression.PROUD, CharacterExpression.RELIEVED -> Triple(-u * 0.006f, -u * 0.015f, -u * 0.018f)
                CharacterExpression.DISGUSTED -> Triple(u * 0.010f, -u * 0.017f, -u * 0.002f)
                CharacterExpression.EVIL_GRIN -> if (isLeft) Triple(u * 0.018f, -u * 0.012f, u * 0.005f) else Triple(-u * 0.015f, -u * 0.020f, -u * 0.025f)
                CharacterExpression.PAINED -> Triple(u * 0.018f, -u * 0.004f, -u * 0.010f)
                CharacterExpression.LAUGHING -> Triple(-u * 0.012f, -u * 0.002f, -u * 0.018f)
                CharacterExpression.CURIOUS -> if (isLeft) Triple(-u * 0.015f, -u * 0.004f, -u * 0.02f) else Triple(0f, u * 0.003f, -u * 0.008f)
                CharacterExpression.NEUTRAL -> Triple(u * 0.003f, -u * 0.004f, -u * 0.008f)
            }
            path.reset()
            path.moveTo(innerX, by + innerDy)
            path.quadTo(cx, by + archDy, outerX, by + outerDy)
            canvas.drawPath(path, strokePaint)
        }
        if (expression == CharacterExpression.ANGRY || expression == CharacterExpression.DETERMINED || expression == CharacterExpression.DISGUSTED || expression == CharacterExpression.EVIL_GRIN) {
            strokePaint.strokeWidth = inkW * 0.52f
            strokePaint.color = Color.argb(175, Color.red(browColor), Color.green(browColor), Color.blue(browColor))
            canvas.drawLine(chinShift - u * 0.007f, by + u * 0.014f, chinShift - u * 0.005f, by + u * 0.030f, strokePaint)
            canvas.drawLine(chinShift + u * 0.007f, by + u * 0.014f, chinShift + u * 0.005f, by + u * 0.030f, strokePaint)
        }
    }

    private fun drawAnimeMouth(
        canvas: Canvas,
        u: Float,
        cx: Float,
        cy: Float,
        expression: CharacterExpression,
        mouthOpen: Float,
        inkW: Float,
        thinInk: Float
    ) {
        val mw = u * 0.034f
        if (mouthOpen < 0.16f) {
            strokePaint.color = inkColor
            strokePaint.strokeWidth = inkW * 0.78f
            path.reset()
            when (expression) {
                CharacterExpression.HAPPY, CharacterExpression.RELIEVED, CharacterExpression.PROUD, CharacterExpression.LOVE_STRUCK -> {
                    path.moveTo(cx - mw * 0.9f, cy - u * 0.004f)
                    path.quadTo(cx, cy + u * 0.018f, cx + mw * 0.95f, cy - u * 0.006f)
                }
                CharacterExpression.DETERMINED -> {
                    path.moveTo(cx - mw * 0.75f, cy + u * 0.002f)
                    path.quadTo(cx + mw * 0.2f, cy + u * 0.006f, cx + mw * 0.88f, cy - u * 0.008f)
                }
                CharacterExpression.SMUG, CharacterExpression.EVIL_GRIN -> {
                    // Cocky high-curved crooked rival smirk
                    path.moveTo(cx - mw * 0.55f, cy + u * 0.006f)
                    path.quadTo(cx + mw * 0.35f, cy + u * 0.008f, cx + mw * 1.15f, cy - u * 0.016f)
                }
                CharacterExpression.ANGRY -> {
                    path.moveTo(cx - mw * 0.85f, cy + u * 0.008f)
                    path.quadTo(cx, cy - u * 0.009f, cx + mw * 0.85f, cy + u * 0.008f)
                }
                CharacterExpression.SHOCKED, CharacterExpression.EXHAUSTED, CharacterExpression.FEARFUL,
                CharacterExpression.SLEEPY, CharacterExpression.CURIOUS, CharacterExpression.PAINED -> {
                    fillPaint.color = Color.parseColor("#5C1624")
                    val rx = if (expression == CharacterExpression.EXHAUSTED || expression == CharacterExpression.SLEEPY) mw * 0.58f else mw * 0.42f
                    val ry = if (expression == CharacterExpression.EXHAUSTED || expression == CharacterExpression.SLEEPY) u * 0.010f else u * 0.013f
                    canvas.drawOval(cx - rx, cy - ry, cx + rx, cy + ry, fillPaint)
                    canvas.drawOval(cx - rx, cy - ry, cx + rx, cy + ry, strokePaint)
                    return
                }
                CharacterExpression.SAD, CharacterExpression.TEARY -> {
                    path.moveTo(cx - mw * 0.85f, cy + u * 0.008f)
                    path.quadTo(cx, cy - u * 0.015f, cx + mw * 0.85f, cy + u * 0.008f)
                }
                CharacterExpression.WORRIED, CharacterExpression.EMBARRASSED -> {
                    path.moveTo(cx - mw * 0.8f, cy + u * 0.004f)
                    path.quadTo(cx, cy - u * 0.010f, cx + mw * 0.8f, cy + u * 0.004f)
                }
                CharacterExpression.CONFUSED -> {
                    path.moveTo(cx - mw * 0.75f, cy + u * 0.002f)
                    path.cubicTo(cx - mw * 0.2f, cy - u * 0.014f, cx + mw * 0.2f, cy + u * 0.014f, cx + mw * 0.75f, cy - u * 0.003f)
                }
                CharacterExpression.BORED -> {
                    path.moveTo(cx - mw * 0.8f, cy + u * 0.004f)
                    path.lineTo(cx + mw * 0.8f, cy + u * 0.004f)
                }
                CharacterExpression.DISGUSTED -> {
                    path.moveTo(cx - mw * 0.8f, cy + u * 0.005f)
                    path.quadTo(cx - mw * 0.15f, cy - u * 0.004f, cx + mw * 0.12f, cy + u * 0.009f)
                    path.quadTo(cx + mw * 0.65f, cy + u * 0.020f, cx + mw * 0.85f, cy - u * 0.002f)
                }
                CharacterExpression.LAUGHING -> {
                    path.moveTo(cx - mw, cy - u * 0.004f)
                    path.quadTo(cx, cy + u * 0.03f, cx + mw, cy - u * 0.004f)
                }
                CharacterExpression.NEUTRAL -> {
                    path.moveTo(cx - mw * 0.65f, cy)
                    path.lineTo(cx + mw * 0.65f, cy - u * 0.002f)
                }
            }
            canvas.drawPath(path, strokePaint)
            return
        }

        val openH = u * (0.010f + mouthOpen * 0.026f)
        val openW = mw * (0.78f + mouthOpen * 0.45f)
        path.reset()
        if (expression == CharacterExpression.ANGRY) {
            path.moveTo(cx - openW, cy + openH * 0.5f)
            path.lineTo(cx - openW * 0.72f, cy - openH * 0.65f)
            path.lineTo(cx + openW * 0.72f, cy - openH * 0.65f)
            path.lineTo(cx + openW, cy + openH * 0.5f)
            path.quadTo(cx, cy + openH * 0.85f, cx - openW, cy + openH * 0.5f)
        } else {
            path.moveTo(cx - openW, cy - openH * 0.25f)
            path.quadTo(cx, cy - openH * 0.55f, cx + openW, cy - openH * 0.25f)
            path.quadTo(cx + openW * 0.85f, cy + openH * 0.85f, cx, cy + openH * 0.92f)
            path.quadTo(cx - openW * 0.85f, cy + openH * 0.85f, cx - openW, cy - openH * 0.25f)
        }
        path.close()
        fillPaint.shader = null
        fillPaint.color = Color.parseColor("#6B1526")
        canvas.drawPath(path, fillPaint)
        canvas.save()
        canvas.clipPath(path)
        fillPaint.color = Color.parseColor("#D95B6E")
        canvas.drawOval(cx - openW * 0.65f, cy + openH * 0.12f, cx + openW * 0.65f, cy + openH * 1.1f, fillPaint)
        fillPaint.color = Color.WHITE
        canvas.drawRect(cx - openW, cy - openH * 0.75f, cx + openW, cy - openH * 0.12f, fillPaint)
        canvas.restore()
        strokePaint.color = inkColor
        strokePaint.strokeWidth = thinInk * 1.25f
        canvas.drawPath(path, strokePaint)
    }

    private fun drawPointingArm(canvas: Canvas, u: Float, sw: Float, p: ShonenCharacterPalette, inkW: Float, thinInk: Float) {
        fillPaint.shader = null
        strokePaint.color = inkColor
        strokePaint.strokeWidth = inkW * 0.95f
        path.reset()
        path.moveTo(sw * 0.72f, -u * 0.28f)
        path.lineTo(sw + u * 0.17f, -u * 0.36f)
        path.lineTo(sw + u * 0.18f, -u * 0.25f)
        path.lineTo(sw * 0.70f, -u * 0.14f)
        path.close()
        fillPaint.color = p.jacket
        canvas.drawPath(path, fillPaint)
        canvas.drawPath(path, strokePaint)

        val gx = sw + u * 0.18f
        val gy = -u * 0.305f
        fillPaint.color = Color.parseColor("#1B2030")
        rect.set(gx - u * 0.02f, gy - u * 0.048f, gx + u * 0.068f, gy + u * 0.048f)
        canvas.drawRoundRect(rect, u * 0.022f, u * 0.022f, fillPaint)
        canvas.drawRoundRect(rect, u * 0.022f, u * 0.022f, strokePaint)

        path.reset()
        path.moveTo(gx + u * 0.055f, gy - u * 0.042f)
        path.lineTo(gx + u * 0.145f, gy - u * 0.036f)
        path.lineTo(gx + u * 0.145f, gy - u * 0.008f)
        path.lineTo(gx + u * 0.055f, gy - u * 0.005f)
        path.close()
        fillPaint.color = p.skin
        canvas.drawPath(path, fillPaint)
        strokePaint.strokeWidth = thinInk * 1.3f
        canvas.drawPath(path, strokePaint)
    }

    private fun drawGestureArm(canvas: Canvas, u: Float, sw: Float, p: ShonenCharacterPalette, inkW: Float, t: Float) {
        val lift = sin(t * 7f) * u * 0.012f
        fillPaint.shader = null
        strokePaint.color = inkColor
        strokePaint.strokeWidth = inkW * 0.9f
        fillPaint.color = p.skin
        canvas.drawCircle(sw * 0.85f, -u * 0.18f + lift, u * 0.042f, fillPaint)
        canvas.drawCircle(sw * 0.85f, -u * 0.18f + lift, u * 0.042f, strokePaint)
    }

    private fun drawActionPose(
        canvas: Canvas,
        u: Float,
        sw: Float,
        p: ShonenCharacterPalette,
        inkW: Float,
        thinInk: Float,
        action: CharacterAction,
        t: Float,
        weapon: WeaponProp
    ) {
        fun arm(side: Float, elbowX: Float, elbowY: Float, handX: Float, handY: Float, openHand: Boolean = false) {
            drawPosedArm(canvas, u, p, inkW, thinInk, side * sw * 0.72f, -u * 0.34f,
                elbowX, elbowY, handX, handY + sin(t * 6f) * u * 0.004f, openHand)
        }
        when (action) {
            CharacterAction.WAVE -> {
                arm(1f, sw * 0.91f, -u * 0.50f, sw + u * 0.13f, -u * 0.67f, openHand = true)
                strokePaint.color = p.jacketTrim
                strokePaint.strokeWidth = thinInk * 1.2f
                canvas.drawArc(sw + u * 0.10f, -u * 0.77f, sw + u * 0.24f, -u * 0.62f, -50f + sin(t * 9f) * 12f, 95f, false, strokePaint)
            }
            CharacterAction.CHEER -> {
                arm(-1f, -sw * 0.90f, -u * 0.54f, -sw - u * 0.08f, -u * 0.68f, true)
                arm(1f, sw * 0.90f, -u * 0.54f, sw + u * 0.08f, -u * 0.68f, true)
            }
            CharacterAction.THINK -> {
                arm(1f, sw * 0.92f, -u * 0.46f, u * 0.075f, -u * 0.56f, true)
                fillPaint.color = Color.argb(220, 255, 255, 255)
                canvas.drawCircle(sw + u * 0.13f, -u * 0.72f, u * 0.014f, fillPaint)
                canvas.drawCircle(sw + u * 0.18f, -u * 0.77f, u * 0.021f, fillPaint)
            }
            CharacterAction.CROSS_ARMS -> {
                arm(-1f, -u * 0.05f, -u * 0.25f, sw * 0.70f, -u * 0.13f)
                arm(1f, u * 0.04f, -u * 0.32f, -sw * 0.70f, -u * 0.21f)
            }
            CharacterAction.LAUGH -> {
                arm(1f, sw * 0.95f, -u * 0.48f, u * 0.09f, -u * 0.53f)
                strokePaint.color = p.jacketTrim
                strokePaint.strokeWidth = thinInk
                canvas.drawArc(-u * 0.34f, -u * 0.94f, u * 0.34f, -u * 0.27f, 215f, 65f, false, strokePaint)
            }
            CharacterAction.CRY -> {
                arm(1f, sw * 0.95f, -u * 0.50f, u * 0.13f, -u * 0.67f, true)
                fillPaint.color = Color.parseColor("#7DD3FC")
                canvas.drawOval(u * 0.10f, -u * 0.62f, u * 0.12f, -u * 0.56f, fillPaint)
            }
            CharacterAction.FACEPALM -> arm(1f, sw * 0.98f, -u * 0.52f, u * 0.02f, -u * 0.73f, true)
            CharacterAction.SALUTE -> {
                arm(1f, sw * 0.92f, -u * 0.52f, u * 0.16f, -u * 0.76f, true)
                strokePaint.color = p.jacketTrim
                strokePaint.strokeWidth = thinInk
                canvas.drawLine(u * 0.12f, -u * 0.755f, u * 0.21f, -u * 0.755f, strokePaint)
            }
            CharacterAction.KNEEL -> {
                arm(-1f, -sw * 0.80f, -u * 0.14f, -sw * 0.40f, u * 0.03f)
                arm(1f, sw * 0.75f, -u * 0.18f, sw * 0.56f, -u * 0.04f)
            }
            CharacterAction.SWORD_DRAW -> {
                arm(1f, sw * 0.95f, -u * 0.48f, sw + u * 0.19f, -u * 0.61f)
                parts.drawClashWeapon(canvas, u, sw, weapon, p, inkW, t)
                strokePaint.color = Color.argb(210, 255, 255, 255)
                strokePaint.strokeWidth = thinInk * 1.2f
                canvas.drawArc(-u * 0.16f, -u * 0.94f, u * 0.39f, -u * 0.35f, -70f, 100f, false, strokePaint)
            }
            CharacterAction.SPIN -> {
                arm(-1f, -sw - u * 0.10f, -u * 0.42f, -sw - u * 0.21f, -u * 0.33f, true)
                arm(1f, sw + u * 0.10f, -u * 0.42f, sw + u * 0.21f, -u * 0.33f, true)
            }
            CharacterAction.JUMP -> {
                arm(-1f, -sw * 0.95f, -u * 0.52f, -sw - u * 0.06f, -u * 0.67f, true)
                arm(1f, sw * 0.95f, -u * 0.52f, sw + u * 0.06f, -u * 0.67f, true)
            }
            CharacterAction.LAND -> {
                arm(-1f, -sw * 0.84f, -u * 0.17f, -sw - u * 0.07f, -u * 0.02f)
                arm(1f, sw * 0.84f, -u * 0.17f, sw + u * 0.07f, -u * 0.02f)
                strokePaint.color = p.jacketTrim
                strokePaint.strokeWidth = thinInk * 1.5f
                canvas.drawLine(-u * 0.31f, u * 0.015f, -u * 0.42f, u * 0.04f, strokePaint)
                canvas.drawLine(u * 0.31f, u * 0.015f, u * 0.42f, u * 0.04f, strokePaint)
            }
            CharacterAction.BLOCK -> {
                arm(1f, sw + u * 0.05f, -u * 0.48f, u * 0.12f, -u * 0.67f)
                arm(-1f, -sw * 0.93f, -u * 0.48f, -sw * 0.62f, -u * 0.33f)
                fillPaint.color = Color.argb(85, Color.red(p.aura), Color.green(p.aura), Color.blue(p.aura))
                rect.set(-u * 0.05f, -u * 0.79f, u * 0.25f, -u * 0.50f)
                canvas.drawRoundRect(rect, u * 0.06f, u * 0.06f, fillPaint)
                strokePaint.color = p.aura
                strokePaint.strokeWidth = thinInk
                canvas.drawRoundRect(rect, u * 0.06f, u * 0.06f, strokePaint)
            }
            CharacterAction.CAST_SPELL -> {
                arm(1f, sw + u * 0.09f, -u * 0.48f, sw + u * 0.25f, -u * 0.57f, true)
                fillPaint.shader = RadialGradient(sw + u * 0.29f, -u * 0.59f, u * 0.10f,
                    intArrayOf(Color.WHITE, p.aura, Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
                canvas.drawCircle(sw + u * 0.29f, -u * 0.59f, u * 0.10f, fillPaint)
                fillPaint.shader = null
                strokePaint.color = Color.WHITE
                strokePaint.strokeWidth = thinInk
                for (i in 0..3) {
                    val a = i * (Math.PI / 2.0) + t
                    val x = sw + u * 0.29f + kotlin.math.cos(a).toFloat() * u * 0.13f
                    val y = -u * 0.59f + kotlin.math.sin(a).toFloat() * u * 0.13f
                    canvas.drawCircle(x, y, u * 0.008f, fillPaint.apply { color = p.jacketTrim })
                }
            }
            CharacterAction.HEAL -> {
                arm(1f, sw * 0.90f, -u * 0.50f, u * 0.08f, -u * 0.33f, true)
                strokePaint.color = Color.argb(210, 172, 255, 205)
                strokePaint.strokeWidth = thinInk * 1.3f
                canvas.drawCircle(0f, -u * 0.27f, u * 0.12f, strokePaint)
                canvas.drawLine(-u * 0.045f, -u * 0.27f, u * 0.045f, -u * 0.27f, strokePaint)
                canvas.drawLine(0f, -u * 0.315f, 0f, -u * 0.225f, strokePaint)
            }
            CharacterAction.THROW -> {
                arm(1f, sw * 0.98f, -u * 0.55f, sw + u * 0.27f, -u * 0.42f, true)
                strokePaint.color = p.jacketTrim
                strokePaint.strokeWidth = thinInk * 1.2f
                canvas.drawArc(sw + u * 0.17f, -u * 0.57f, sw + u * 0.47f, -u * 0.28f, 190f, 150f, false, strokePaint)
            }
            CharacterAction.FLY -> {
                arm(-1f, -sw - u * 0.12f, -u * 0.40f, -sw - u * 0.24f, -u * 0.27f, true)
                arm(1f, sw + u * 0.12f, -u * 0.40f, sw + u * 0.24f, -u * 0.27f, true)
            }
            CharacterAction.SNEAK -> {
                arm(-1f, -sw * 0.95f, -u * 0.27f, -u * 0.13f, -u * 0.19f)
                arm(1f, sw * 0.95f, -u * 0.27f, u * 0.13f, -u * 0.19f)
            }
            CharacterAction.POSE -> {
                arm(1f, sw + u * 0.09f, -u * 0.52f, sw + u * 0.05f, -u * 0.65f)
                strokePaint.color = p.jacketTrim
                strokePaint.strokeWidth = inkW * 0.85f
                canvas.drawCircle(sw + u * 0.13f, -u * 0.48f, u * 0.045f, strokePaint)
            }
            CharacterAction.SHRUG -> {
                arm(-1f, -sw - u * 0.03f, -u * 0.49f, -sw - u * 0.13f, -u * 0.49f, true)
                arm(1f, sw + u * 0.03f, -u * 0.49f, sw + u * 0.13f, -u * 0.49f, true)
            }
            else -> Unit
        }
    }

    private fun drawPosedArm(
        canvas: Canvas,
        u: Float,
        p: ShonenCharacterPalette,
        inkW: Float,
        thinInk: Float,
        sx: Float,
        sy: Float,
        ex: Float,
        ey: Float,
        hx: Float,
        hy: Float,
        openHand: Boolean
    ) {
        fun segment(ax: Float, ay: Float, bx: Float, by: Float, width: Float) {
            val dx = bx - ax
            val dy = by - ay
            val length = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
            val nx = -dy / length * width * 0.5f
            val ny = dx / length * width * 0.5f
            path.reset()
            path.moveTo(ax + nx, ay + ny)
            path.lineTo(bx + nx * 0.72f, by + ny * 0.72f)
            path.lineTo(bx - nx * 0.72f, by - ny * 0.72f)
            path.lineTo(ax - nx, ay - ny)
            path.close()
            fillPaint.color = p.jacket
            canvas.drawPath(path, fillPaint)
            strokePaint.color = inkColor
            strokePaint.strokeWidth = inkW * 0.78f
            canvas.drawPath(path, strokePaint)
        }
        fillPaint.shader = null
        segment(sx, sy, ex, ey, u * 0.073f)
        segment(ex, ey, hx, hy, u * 0.058f)
        strokePaint.color = p.jacketTrim
        strokePaint.strokeWidth = thinInk * 1.2f
        canvas.drawLine(hx - u * 0.023f, hy - u * 0.018f, hx + u * 0.023f, hy + u * 0.018f, strokePaint)
        fillPaint.color = p.skin
        canvas.drawCircle(hx, hy, u * 0.034f, fillPaint)
        strokePaint.color = inkColor
        strokePaint.strokeWidth = thinInk * 0.9f
        canvas.drawCircle(hx, hy, u * 0.034f, strokePaint)
        if (openHand) {
            strokePaint.color = inkColor
            strokePaint.strokeWidth = thinInk * 0.7f
            for (i in -1..1) {
                canvas.drawLine(hx + i * u * 0.011f, hy - u * 0.020f, hx + i * u * 0.015f, hy - u * 0.060f, strokePaint)
            }
        }
    }

    private fun drawImpactEffect(canvas: Canvas, u: Float, color: Int, t: Float) {
        val pulse = 1f + abs(sin(t * 15f)) * 0.08f
        strokePaint.color = Color.argb(210, Color.red(color), Color.green(color), Color.blue(color))
        strokePaint.strokeWidth = u * 0.009f
        canvas.drawOval(-u * 0.43f * pulse, -u * 0.20f, u * 0.43f * pulse, u * 0.04f, strokePaint)
        for (side in floatArrayOf(-1f, 1f)) {
            canvas.drawLine(side * u * 0.18f, -u * 0.04f, side * u * 0.34f, -u * 0.14f, strokePaint)
            canvas.drawLine(side * u * 0.28f, -u * 0.01f, side * u * 0.44f, -u * 0.05f, strokePaint)
        }
    }

    private fun drawExpressionVfx(canvas: Canvas, u: Float, headW: Float, expression: CharacterExpression, thinInk: Float) {
        if (expression == CharacterExpression.ANGRY) {
            val vx = headW * 0.72f
            val vy = -u * 0.80f
            val r = u * 0.018f
            strokePaint.color = Color.parseColor("#FF3B4E")
            strokePaint.strokeWidth = thinInk * 1.45f
            canvas.drawArc(vx - r * 1.4f, vy - r * 1.4f, vx - r * 0.1f, vy - r * 0.1f, 0f, 90f, false, strokePaint)
            canvas.drawArc(vx + r * 0.1f, vy - r * 1.4f, vx + r * 1.4f, vy - r * 0.1f, 90f, 90f, false, strokePaint)
            canvas.drawArc(vx - r * 1.4f, vy + r * 0.1f, vx - r * 0.1f, vy + r * 1.4f, 270f, 90f, false, strokePaint)
            canvas.drawArc(vx + r * 0.1f, vy + r * 0.1f, vx + r * 1.4f, vy + r * 1.4f, 180f, 90f, false, strokePaint)
        } else if (expression == CharacterExpression.SHOCKED || expression == CharacterExpression.FEARFUL) {
            val sx = headW * 0.98f
            val sy = -u * 0.79f
            strokePaint.color = Color.WHITE
            strokePaint.strokeWidth = thinInk * 1.5f
            canvas.drawLine(sx, sy, sx + u * 0.032f, sy - u * 0.036f, strokePaint)
            canvas.drawLine(sx + u * 0.012f, sy + u * 0.022f, sx + u * 0.048f, sy + u * 0.010f, strokePaint)
        }
        if (expression == CharacterExpression.LOVE_STRUCK) {
            fillPaint.color = Color.parseColor("#FF5B8A")
            for (side in floatArrayOf(-1f, 1f)) {
                val hx = side * headW * 0.82f
                val hy = -u * 0.79f + sin(hx * 40f) * u * 0.008f
                path.reset()
                path.moveTo(hx, hy + u * 0.026f)
                path.cubicTo(hx - u * 0.055f, hy - u * 0.012f, hx - u * 0.030f, hy - u * 0.045f, hx, hy - u * 0.018f)
                path.cubicTo(hx + u * 0.030f, hy - u * 0.045f, hx + u * 0.055f, hy - u * 0.012f, hx, hy + u * 0.026f)
                path.close()
                canvas.drawPath(path, fillPaint)
            }
        } else if (expression == CharacterExpression.EMBARRASSED) {
            strokePaint.color = Color.argb(180, 255, 95, 135)
            strokePaint.strokeWidth = thinInk * 1.25f
            for (side in floatArrayOf(-1f, 1f)) {
                val x = side * headW * 0.72f
                canvas.drawLine(x - u * 0.018f, -u * 0.60f, x + u * 0.018f, -u * 0.59f, strokePaint)
                canvas.drawLine(x - u * 0.015f, -u * 0.585f, x + u * 0.020f, -u * 0.578f, strokePaint)
            }
        } else if (expression == CharacterExpression.TEARY || expression == CharacterExpression.SAD) {
            fillPaint.color = Color.parseColor("#7DD3FC")
            val dropX = headW * 0.75f
            val dropY = -u * 0.63f
            canvas.drawOval(dropX - u * 0.012f, dropY, dropX + u * 0.006f, dropY + u * 0.050f, fillPaint)
            fillPaint.color = Color.argb(160, 255, 255, 255)
            canvas.drawCircle(dropX - u * 0.005f, dropY + u * 0.012f, u * 0.003f, fillPaint)
        } else if (expression == CharacterExpression.CONFUSED) {
            fillPaint.color = Color.WHITE
            fillPaint.textSize = u * 0.075f
            fillPaint.typeface = android.graphics.Typeface.DEFAULT_BOLD
            canvas.drawText("?", headW * 0.85f, -u * 0.75f, fillPaint)
        }
    }
}
