package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

class ShonenBackgroundPainter {

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val path = Path()
    private val srcRect = Rect()
    private val dstRect = RectF()
    private val layers = ShonenBackgroundLayers(fillPaint, strokePaint, path, dstRect)

    fun drawBackdrop(
        canvas: Canvas,
        width: Float,
        height: Float,
        visual: ResolvedBackgroundVisual,
        backgroundId: String,
        camZoom: Float,
        camPanX: Float,
        camPanY: Float,
        shakeX: Float,
        shakeY: Float,
        timeSec: Float
    ) {
        canvas.drawColor(Color.parseColor("#0C0E16"))
        val bp = ShonenBackgroundCatalog.getBlueprint(backgroundId)

        when (visual) {
            is ResolvedBackgroundVisual.SingleBitmap -> {
                drawParallaxBitmap(canvas, visual.bitmap, width, height, camZoom, camPanX, camPanY, shakeX, shakeY, 0.42f)
            }
            is ResolvedBackgroundVisual.LayeredBitmaps -> {
                visual.sky?.let { drawParallaxBitmap(canvas, it, width, height, camZoom, camPanX, camPanY, shakeX, shakeY, 0.22f) }
                visual.far?.let { drawParallaxBitmap(canvas, it, width, height, camZoom, camPanX, camPanY, shakeX, shakeY, 0.45f) }
                visual.mid?.let { drawParallaxBitmap(canvas, it, width, height, camZoom, camPanX, camPanY, shakeX, shakeY, 0.72f) }
            }
            is ResolvedBackgroundVisual.Builtin -> {
                if (visual.backdropBitmap != null) {
                    drawParallaxBitmap(canvas, visual.backdropBitmap, width, height, camZoom, camPanX, camPanY, shakeX, shakeY, 0.42f)
                } else {
                    val resolvedBp = ShonenBackgroundCatalog.getBlueprint(visual.builtinId)
                    layers.drawTemplate(canvas, width, height, resolvedBp, camZoom, camPanX, camPanY, shakeX, shakeY, timeSec)
                }
            }
        }

        drawAtmosphere(canvas, width, height, bp.atmosphere, timeSec, camPanX, camPanY)
    }

    fun drawForegroundFraming(
        canvas: Canvas,
        width: Float,
        height: Float,
        visual: ResolvedBackgroundVisual,
        backgroundId: String,
        camZoom: Float,
        camPanX: Float,
        camPanY: Float,
        shakeX: Float,
        shakeY: Float
    ) {
        if (visual is ResolvedBackgroundVisual.LayeredBitmaps && visual.foreground != null) {
            drawParallaxBitmap(canvas, visual.foreground, width, height, camZoom, camPanX, camPanY, shakeX, shakeY, 1.32f)
            return
        }
        val frame = ShonenBackgroundCatalog.getBlueprint(backgroundId).foreground
        if (frame == ForegroundFrame.NONE) return

        canvas.save()
        val fgZoom = 1f + (camZoom - 1f) * 1.25f
        canvas.translate(width * 0.5f + camPanX * 1.32f + shakeX * 1.2f, height * 0.5f + camPanY * 1.20f + shakeY * 1.2f)
        canvas.scale(fgZoom, fgZoom)
        canvas.translate(-width * 0.5f, -height * 0.5f)

        val ink = Color.argb(190, 10, 12, 20)
        fillPaint.shader = null
        fillPaint.color = ink
        strokePaint.shader = null
        strokePaint.color = ink

        when (frame) {
            ForegroundFrame.WIRES_AND_RAILS -> {
                strokePaint.strokeWidth = max(2f, height * 0.005f)
                canvas.drawLine(-width * 0.08f, height * 0.09f, width * 0.42f, -height * 0.02f, strokePaint)
                strokePaint.strokeWidth = max(1.4f, height * 0.003f)
                canvas.drawLine(-width * 0.08f, height * 0.14f, width * 0.56f, -height * 0.03f, strokePaint)
            }
            ForegroundFrame.PILLARS -> {
                canvas.drawRect(-width * 0.07f, -height * 0.07f, width * 0.028f, height * 1.07f, fillPaint)
                canvas.drawRect(width * 0.972f, -height * 0.07f, width * 1.07f, height * 1.07f, fillPaint)
                canvas.drawRect(-width * 0.07f, -height * 0.07f, width * 1.07f, height * 0.025f, fillPaint)
            }
            ForegroundFrame.POWER_CABLES -> {
                strokePaint.strokeWidth = max(2.2f, height * 0.006f)
                path.reset()
                path.moveTo(-width * 0.08f, height * 0.04f)
                path.quadTo(width * 0.45f, height * 0.16f, width * 1.08f, height * 0.02f)
                canvas.drawPath(path, strokePaint)
            }
            ForegroundFrame.ROCK_CRAGS -> {
                path.reset()
                path.moveTo(-width * 0.08f, height * 1.08f)
                path.lineTo(-width * 0.08f, height * 0.72f)
                path.lineTo(width * 0.04f, height * 0.80f)
                path.lineTo(width * 0.14f, height * 1.08f)
                path.close()
                canvas.drawPath(path, fillPaint)
                path.reset()
                path.moveTo(width * 1.08f, height * 1.08f)
                path.lineTo(width * 1.08f, height * 0.75f)
                path.lineTo(width * 0.95f, height * 0.85f)
                path.lineTo(width * 0.88f, height * 1.08f)
                path.close()
                canvas.drawPath(path, fillPaint)
            }
            ForegroundFrame.TORII_BEAM -> {
                canvas.drawRect(-width * 0.08f, -height * 0.06f, width * 1.08f, height * 0.03f, fillPaint)
            }
            ForegroundFrame.BAMBOO_STALKS -> {
                canvas.drawRect(-width * 0.02f, -height * 0.06f, width * 0.036f, height * 1.06f, fillPaint)
                canvas.drawRect(width * 0.964f, -height * 0.06f, width * 1.02f, height * 1.06f, fillPaint)
            }
            ForegroundFrame.SHIP_RIGGING -> {
                strokePaint.strokeWidth = max(2f, height * 0.005f)
                canvas.drawLine(-width * 0.04f, height * 0.90f, width * 0.18f, -height * 0.04f, strokePaint)
                canvas.drawLine(width * 1.04f, height * 0.90f, width * 0.82f, -height * 0.04f, strokePaint)
            }
            ForegroundFrame.STADIUM_BANNERS -> {
                fillPaint.color = Color.argb(185, 255, 59, 78)
                canvas.drawRect(-width * 0.04f, -height * 0.04f, width * 0.03f, height * 0.28f, fillPaint)
                canvas.drawRect(width * 0.97f, -height * 0.04f, width * 1.04f, height * 0.28f, fillPaint)
            }
            ForegroundFrame.NONE -> Unit
        }
        canvas.restore()
    }

    private fun drawParallaxBitmap(
        canvas: Canvas,
        bitmap: Bitmap,
        width: Float,
        height: Float,
        camZoom: Float,
        camPanX: Float,
        camPanY: Float,
        shakeX: Float,
        shakeY: Float,
        parallax: Float
    ) {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return
        val bleed = 1.18f
        val layerZoom = (1f + (camZoom - 1f) * parallax) * bleed
        val tx = camPanX * parallax + shakeX * parallax
        val ty = camPanY * parallax + shakeY * parallax
        val scale = max((width * layerZoom) / bitmap.width.toFloat(), (height * layerZoom) / bitmap.height.toFloat())
        val drawW = bitmap.width * scale
        val drawH = bitmap.height * scale
        val left = (width - drawW) * 0.5f + tx
        val top = (height - drawH) * 0.5f + ty
        srcRect.set(0, 0, bitmap.width, bitmap.height)
        dstRect.set(left, top, left + drawW, top + drawH)
        canvas.drawBitmap(bitmap, srcRect, dstRect, bitmapPaint)
    }

    private fun drawAtmosphere(canvas: Canvas, w: Float, h: Float, type: AtmosphereType, t: Float, panX: Float, panY: Float) {
        if (type == AtmosphereType.NONE) return
        fillPaint.shader = null
        strokePaint.shader = null
        canvas.save()
        canvas.translate(panX * 0.68f, panY * 0.68f)

        when (type) {
            AtmosphereType.RAIN -> {
                strokePaint.color = Color.argb(125, 175, 238, 255)
                strokePaint.strokeWidth = max(1.2f, h * 0.0028f)
                for (i in 0 until 40) {
                    val s = i * 73.13f
                    val rx = ((s * 19.7f - t * w * 0.45f) % (w * 1.2f) + w * 1.2f) % (w * 1.2f) - w * 0.1f
                    val ry = ((s * 41.3f + t * h * 1.9f) % (h * 1.2f) + h * 1.2f) % (h * 1.2f) - h * 0.1f
                    val len = h * (0.045f + (i % 4) * 0.015f)
                    canvas.drawLine(rx, ry, rx - len * 0.24f, ry + len, strokePaint)
                }
            }
            AtmosphereType.LIGHTNING_SPARKS -> {
                val flashWave = sin(t * 4.7f) * sin(t * 11.3f)
                if (flashWave > 0.88f) {
                    val a = ((flashWave - 0.88f) / 0.12f * 95f).toInt().coerceIn(0, 95)
                    fillPaint.color = Color.argb(a, 120, 235, 255)
                    canvas.drawRect(-w * 0.2f, -h * 0.2f, w * 1.2f, h * 1.2f, fillPaint)
                }
                strokePaint.color = Color.argb(145, 100, 235, 255)
                strokePaint.strokeWidth = max(1.4f, h * 0.003f)
                for (i in 0 until 16) {
                    val s = i * 29.3f
                    val px = ((s * 41f + t * w * 0.52f) % (w * 1.2f)) - w * 0.1f
                    val py = ((s * 13f + sin(t * 3.5f + s) * h * 0.06f) % h + h) % h
                    canvas.drawLine(px, py, px + w * 0.035f, py - h * 0.008f, strokePaint)
                }
            }
            AtmosphereType.EMBERS -> drawDriftingParticles(canvas, w, h, t, 22, 0.14f, -0.10f, Color.argb(175, 255, 190, 90), Color.argb(155, 255, 95, 70), false)
            AtmosphereType.DUST_MOTES -> drawDriftingParticles(canvas, w, h, t, 18, 0.06f, 0.0f, Color.argb(140, 255, 244, 205), Color.argb(115, 255, 244, 205), false)
            AtmosphereType.FIREFLIES -> {
                for (i in 0 until 16) {
                    val s = i * 43.1f
                    val px = ((s * 27f + sin(t * 0.9f + s) * w * 0.04f) % w + w) % w
                    val py = ((s * 19f - t * h * 0.05f) % h + h) % h
                    val pulse = 0.5f + 0.5f * sin(t * 3.0f * PI.toFloat() * 0.5f + s)
                    fillPaint.color = Color.argb((80 + pulse * 140).toInt(), 90, 235, 255)
                    canvas.drawCircle(px, py, h * (0.005f + pulse * 0.003f), fillPaint)
                }
            }
            AtmosphereType.SAKURA_PETALS -> drawDriftingParticles(canvas, w, h, t, 22, 0.11f, 0.12f, Color.argb(200, 255, 195, 215), Color.argb(185, 255, 145, 185), true)
            AtmosphereType.AUTUMN_LEAVES -> drawDriftingParticles(canvas, w, h, t, 20, 0.12f, 0.14f, Color.argb(205, 249, 115, 22), Color.argb(195, 220, 38, 38), true)
            AtmosphereType.BAMBOO_LEAVES -> drawDriftingParticles(canvas, w, h, t, 18, 0.10f, 0.12f, Color.argb(185, 134, 239, 172), Color.argb(170, 34, 197, 94), true)
            AtmosphereType.LANTERN_GLOW -> drawDriftingParticles(canvas, w, h, t, 14, 0.02f, -0.06f, Color.argb(165, 255, 195, 90), Color.argb(140, 255, 120, 75), false)
            AtmosphereType.MIST_SPRAY -> {
                fillPaint.color = Color.argb(55, 224, 242, 254)
                for (i in 0..8) {
                    val mx = ((w * i * 0.14f + sin(t + i) * w * 0.03f) % (w * 1.1f))
                    canvas.drawCircle(mx, h * 0.78f, h * 0.11f, fillPaint)
                }
            }
            AtmosphereType.NONE -> Unit
        }
        canvas.restore()
    }

    private fun drawDriftingParticles(canvas: Canvas, w: Float, h: Float, t: Float, count: Int, vx: Float, vy: Float, c1: Int, c2: Int, ovalLeaf: Boolean) {
        for (i in 0 until count) {
            val s = i * 51.7f
            val px = ((s * 23f + t * w * (vx + (i % 3) * 0.03f)) % (w * 1.15f) + w * 1.15f) % (w * 1.15f) - w * 0.08f
            val py = ((s * 17f + t * h * vy + cos(t * 2.0f + s) * h * 0.04f) % h + h) % h
            val r = h * (0.0055f + (i % 3) * 0.0025f)
            fillPaint.color = if (i % 2 == 0) c1 else c2
            if (ovalLeaf) {
                canvas.save()
                canvas.translate(px, py)
                canvas.rotate((t * 90f + s * 10f) % 360f)
                canvas.drawOval(-r * 1.7f, -r * 0.75f, r * 1.7f, r * 0.75f, fillPaint)
                canvas.restore()
            } else {
                canvas.drawCircle(px, py, r, fillPaint)
            }
        }
    }
}
