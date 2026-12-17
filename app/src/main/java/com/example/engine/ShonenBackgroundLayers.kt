package com.example.engine

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.max
import kotlin.math.sin

internal class ShonenBackgroundLayers(
    private val fill: Paint,
    private val stroke: Paint,
    private val path: Path,
    private val rect: RectF
) {
    private val ink = Color.parseColor("#0D101B")

    fun drawTemplate(
        canvas: Canvas,
        w: Float,
        h: Float,
        bp: BackgroundBlueprint,
        camZoom: Float,
        panX: Float,
        panY: Float,
        sx: Float,
        sy: Float,
        t: Float
    ) {
        val sw = max(1.8f, h * 0.005f)
        stroke.color = ink
        stroke.strokeWidth = sw

        // Layer 0: Dramatic 3-stop shonen sky gradient
        fill.shader = LinearGradient(
            0f, 0f, 0f, h * 0.80f,
            intArrayOf(bp.skyTop, bp.skyMid, bp.skyHorizon),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, fill)
        fill.shader = null

        // Celestial body (sun / full moon / crescent / solar eclipse / stadium floodlights)
        drawCelestial(canvas, w, h, bp, panX, panY, sx, sy, t)

        // Layer 1 & 2: Template-specific far & midground architecture + ground
        canvas.save()
        val z = (1f + (camZoom - 1f) * 0.52f) * 1.12f
        canvas.translate(w * 0.5f + panX * 0.52f + sx * 0.45f, h * 0.5f + panY * 0.50f + sy * 0.45f)
        canvas.scale(z, z)
        canvas.translate(-w * 0.5f, -h * 0.5f)

        when (bp.template) {
            StageTemplate.ROOFTOP -> drawRooftop(canvas, w, h, bp, sw)
            StageTemplate.URBAN_ALLEY -> drawUrbanAlley(canvas, w, h, bp, sw)
            StageTemplate.LANTERN_STREET -> drawLanternStreet(canvas, w, h, bp, sw)
            StageTemplate.OVERPASS_BRIDGE -> drawOverpass(canvas, w, h, bp, sw)
            StageTemplate.SUBWAY_STATION -> drawSubway(canvas, w, h, bp, sw)
            StageTemplate.MOUNTAIN_DOJO -> drawMountainDojo(canvas, w, h, bp, sw)
            StageTemplate.FOREST_TRAINING -> drawForestTraining(canvas, w, h, bp, sw)
            StageTemplate.WATERFALL_CLIFF -> drawWaterfall(canvas, w, h, bp, sw, t)
            StageTemplate.SHIP_DECK -> drawShipDeck(canvas, w, h, bp, sw, t)
            StageTemplate.BAMBOO_GROVE -> drawBambooGrove(canvas, w, h, bp, sw)
            StageTemplate.SAKURA_RIVER -> drawSakuraRiver(canvas, w, h, bp, sw)
            StageTemplate.VOLCANO_CRATER -> drawVolcano(canvas, w, h, bp, sw)
            StageTemplate.SHRINE_STAIRS -> drawShrineStairs(canvas, w, h, bp, sw)
            StageTemplate.RUINED_TEMPLE -> drawRuinedTemple(canvas, w, h, bp, sw, t)
            StageTemplate.TOURNAMENT_ARENA -> drawTournamentArena(canvas, w, h, bp, sw)
            StageTemplate.ECLIPSE_CANYON -> drawEclipseCanyon(canvas, w, h, bp, sw)
            StageTemplate.ACADEMY_HALL -> drawAcademyHall(canvas, w, h, bp, sw)
            StageTemplate.ACADEMY_COURTYARD -> drawAcademyCourtyard(canvas, w, h, bp, sw)
            StageTemplate.MOONLIT_SHRINE -> drawMoonlitShrine(canvas, w, h, bp, sw)
            StageTemplate.CLIFF_STORM -> drawCliffStorm(canvas, w, h, bp, sw)
        }
        canvas.restore()
    }

    private fun drawCelestial(canvas: Canvas, w: Float, h: Float, bp: BackgroundBlueprint, panX: Float, panY: Float, sx: Float, sy: Float, t: Float) {
        if (bp.celestial == CelestialType.NONE) return
        canvas.save()
        canvas.translate(panX * 0.16f + sx * 0.12f, panY * 0.16f + sy * 0.12f)
        val cx = w * 0.52f
        val cy = h * 0.34f
        val r = h * 0.21f
        val cr = Color.red(bp.celestialColor)
        val cg = Color.green(bp.celestialColor)
        val cb = Color.blue(bp.celestialColor)

        when (bp.celestial) {
            CelestialType.SUN_GLOW -> {
                fill.shader = RadialGradient(cx, h * 0.50f, r * 2.2f, intArrayOf(Color.argb(170, cr, cg, cb), Color.argb(40, cr, cg, cb), Color.TRANSPARENT), floatArrayOf(0.2f, 0.6f, 1f), Shader.TileMode.CLAMP)
                canvas.drawCircle(cx, h * 0.50f, r * 2.2f, fill)
                fill.shader = null
            }
            CelestialType.FULL_MOON -> {
                fill.shader = RadialGradient(cx, cy, r * 1.9f, intArrayOf(Color.argb(145, cr, cg, cb), Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
                canvas.drawCircle(cx, cy, r * 1.9f, fill)
                fill.shader = null
                fill.color = bp.celestialColor
                canvas.drawCircle(cx, cy, r, fill)
                val drift = sin(t * 0.25f) * w * 0.025f
                fill.color = Color.argb(140, Color.red(bp.skyMid), Color.green(bp.skyMid), Color.blue(bp.skyMid))
                canvas.drawRoundRect(w * 0.22f + drift, cy - r * 0.3f, w * 0.50f + drift, cy - r * 0.1f, h * 0.02f, h * 0.02f, fill)
            }
            CelestialType.CRESCENT_MOON -> {
                val mx = w * 0.72f
                val my = h * 0.24f
                val mr = h * 0.14f
                fill.color = bp.celestialColor
                canvas.drawCircle(mx, my, mr, fill)
                fill.color = bp.skyTop
                canvas.drawCircle(mx - mr * 0.38f, my - mr * 0.14f, mr * 0.92f, fill)
            }
            CelestialType.SOLAR_ECLIPSE -> {
                // Iconic blazing crimson-ringed final battle eclipse!
                val er = h * 0.22f
                fill.shader = RadialGradient(cx, cy, er * 1.9f, intArrayOf(Color.argb(230, cr, cg, cb), Color.argb(70, cr, cg, cb), Color.TRANSPARENT), floatArrayOf(0.42f, 0.72f, 1f), Shader.TileMode.CLAMP)
                canvas.drawCircle(cx, cy, er * 1.9f, fill)
                fill.shader = null
                fill.color = Color.parseColor("#080306")
                canvas.drawCircle(cx, cy, er * 0.92f, fill)
                stroke.color = bp.celestialColor
                stroke.strokeWidth = max(3f, h * 0.014f)
                canvas.drawCircle(cx, cy, er * 0.94f, stroke)
            }
            CelestialType.FLOODLIGHTS -> {
                for (fx in floatArrayOf(0.14f, 0.86f)) {
                    fill.shader = RadialGradient(w * fx, h * 0.14f, h * 0.45f, intArrayOf(Color.argb(210, 255, 250, 225), Color.argb(45, 255, 250, 225), Color.TRANSPARENT), floatArrayOf(0.08f, 0.45f, 1f), Shader.TileMode.CLAMP)
                    canvas.drawCircle(w * fx, h * 0.14f, h * 0.45f, fill)
                    fill.shader = null
                    fill.color = Color.WHITE
                    canvas.drawRoundRect(w * fx - w * 0.05f, h * 0.10f, w * fx + w * 0.05f, h * 0.17f, 6f, 6f, fill)
                }
            }
            CelestialType.NONE -> Unit
        }
        canvas.restore()
    }

    private fun drawGround(canvas: Canvas, w: Float, h: Float, topFrac: Float, bp: BackgroundBlueprint) {
        fill.shader = LinearGradient(0f, h * topFrac, 0f, h, bp.groundTop, bp.groundBottom, Shader.TileMode.CLAMP)
        canvas.drawRect(-w * 0.1f, h * topFrac, w * 1.1f, h * 1.1f, fill)
        fill.shader = null
        stroke.color = ink
        canvas.drawLine(-w * 0.1f, h * topFrac, w * 1.1f, h * topFrac, stroke)
    }

    private fun drawClouds(canvas: Canvas, w: Float, h: Float, color: Int) {
        fill.color = color
        canvas.drawCircle(w * 0.18f, h * 0.46f, h * 0.14f, fill)
        canvas.drawCircle(w * 0.30f, h * 0.40f, h * 0.19f, fill)
        canvas.drawCircle(w * 0.43f, h * 0.47f, h * 0.14f, fill)
        canvas.drawCircle(w * 0.72f, h * 0.42f, h * 0.17f, fill)
        canvas.drawCircle(w * 0.85f, h * 0.48f, h * 0.13f, fill)
    }

    private fun drawRooftop(canvas: Canvas, w: Float, h: Float, bp: BackgroundBlueprint, sw: Float) {
        drawClouds(canvas, w, h, Color.argb(140, 255, 250, 240))
        // City skyline
        fill.color = bp.farColor
        for (i in 0..16) {
            val bx = w * (i * 0.068f - 0.06f)
            val bh = h * (0.16f + ((i * 37 + 11) % 21) * 0.014f)
            canvas.drawRect(bx, h * 0.72f - bh, bx + w * 0.062f, h * 0.76f, fill)
            if (i % 2 == 0) {
                fill.color = Color.argb(115, Color.red(bp.accent), Color.green(bp.accent), Color.blue(bp.accent))
                for (wy in 0..2) {
                    canvas.drawRect(bx + w * 0.014f, h * 0.70f - bh + wy * h * 0.045f, bx + w * 0.044f, h * 0.715f - bh + wy * h * 0.045f, fill)
                }
                fill.color = bp.farColor
            }
        }
        // Iconic anime chain-link fence
        stroke.color = ink
        stroke.strokeWidth = sw * 0.9f
        canvas.drawLine(0f, h * 0.50f, w, h * 0.50f, stroke)
        for (i in 0..20) {
            val fx = w * (i / 20f)
            if (i % 4 == 0) {
                stroke.strokeWidth = sw * 1.4f
                canvas.drawLine(fx, h * 0.50f, fx, h * 0.72f, stroke)
            } else {
                stroke.strokeWidth = sw * 0.35f
                canvas.drawLine(fx, h * 0.50f, fx + w * 0.04f, h * 0.72f, stroke)
                canvas.drawLine(fx + w * 0.04f, h * 0.50f, fx, h * 0.72f, stroke)
            }
        }
        // Low parapet wall
        fill.color = bp.midPrimary
        canvas.drawRect(-w * 0.05f, h * 0.69f, w * 1.05f, h * 0.74f, fill)
        stroke.strokeWidth = sw
        canvas.drawRect(-w * 0.05f, h * 0.69f, w * 1.05f, h * 0.74f, stroke)
        drawGround(canvas, w, h, 0.74f, bp)
    }

    private fun drawUrbanAlley(canvas: Canvas, w: Float, h: Float, bp: BackgroundBlueprint, sw: Float) {
        // Flanking tall converging alleyway buildings
        fill.color = bp.midPrimary
        stroke.strokeWidth = sw * 1.2f
        val leftB = RectF(-w * 0.05f, -h * 0.05f, w * 0.30f, h * 0.78f)
        val rightB = RectF(w * 0.70f, -h * 0.05f, w * 1.05f, h * 0.78f)
        canvas.drawRect(leftB, fill); canvas.drawRect(leftB, stroke)
        canvas.drawRect(rightB, fill); canvas.drawRect(rightB, stroke)
        // Distant center alley tower
        fill.color = bp.farColor
        canvas.drawRect(w * 0.38f, h * 0.14f, w * 0.62f, h * 0.76f, fill)
        // Glowing neon geometric signage (text-free)
        for (i in 0..3) {
            val sy = h * (0.20f + i * 0.13f)
            fill.color = if (i % 2 == 0) bp.accent else Color.parseColor("#FFB703")
            canvas.drawRoundRect(w * 0.24f, sy, w * 0.34f, sy + h * 0.07f, 6f, 6f, fill)
            canvas.drawRoundRect(w * 0.66f, sy + h * 0.04f, w * 0.76f, sy + h * 0.11f, 6f, 6f, fill)
        }
        drawGround(canvas, w, h, 0.74f, bp)
        // Wet asphalt neon puddle reflections
        fill.color = Color.argb(95, Color.red(bp.accent), Color.green(bp.accent), Color.blue(bp.accent))
        canvas.drawOval(w * 0.28f, h * 0.80f, w * 0.56f, h * 0.88f, fill)
    }

    private fun drawLanternStreet(canvas: Canvas, w: Float, h: Float, bp: BackgroundBlueprint, sw: Float) {
        drawUrbanAlley(canvas, w, h, bp, sw)
        // Overhead glowing paper lantern festoon wires
        stroke.color = ink
        stroke.strokeWidth = sw * 0.8f
        for (row in 0..1) {
            val yBase = h * (0.24f + row * 0.16f)
            path.reset()
            path.moveTo(w * 0.12f, yBase - h * 0.04f)
            path.quadTo(w * 0.50f, yBase + h * 0.10f, w * 0.88f, yBase - h * 0.04f)
            canvas.drawPath(path, stroke)
            for (k in 0..6) {
                val frac = k / 6f
                val lx = w * (0.18f + frac * 0.64f)
                val sag = sin(frac * Math.PI).toFloat() * h * 0.06f
                val ly = yBase + sag
                fill.color = if (k % 2 == 0) Color.parseColor("#FF3B4E") else Color.parseColor("#FFB703")
                canvas.drawOval(lx - w * 0.022f, ly - h * 0.036f, lx + w * 0.022f, ly + h * 0.036f, fill)
                canvas.drawOval(lx - w * 0.022f, ly - h * 0.036f, lx + w * 0.022f, ly + h * 0.036f, stroke)
            }
        }
    }

    private fun drawOverpass(canvas: Canvas, w: Float, h: Float, bp: BackgroundBlueprint, sw: Float) {
        drawClouds(canvas, w, h, Color.argb(120, 255, 225, 175))
        // Steel truss arch bridge silhouette spanning across
        stroke.color = bp.midSecondary
        stroke.strokeWidth = sw * 2.2f
        canvas.drawLine(0f, h * 0.42f, w, h * 0.42f, stroke)
        canvas.drawLine(0f, h * 0.68f, w, h * 0.68f, stroke)
        for (i in 0..8) {
            val x1 = w * (i / 8f)
            val x2 = w * ((i + 1) / 8f)
            canvas.drawLine(x1, h * 0.42f, x1, h * 0.68f, stroke)
            canvas.drawLine(x1, h * 0.68f, x2, h * 0.42f, stroke)
        }
        drawGround(canvas, w, h, 0.72f, bp)
    }

    private fun drawSubway(canvas: Canvas, w: Float, h: Float, bp: BackgroundBlueprint, sw: Float) {
        // Recessed tiled wall
        fill.color = bp.midPrimary
        canvas.drawRect(0f, 0f, w, h * 0.74f, fill)
        // Bright horizontal cyan/white ceiling light strips
        fill.color = Color.parseColor("#E0F2FE")
        for (i in 0..3) {
            canvas.drawRect(w * (0.08f + i * 0.24f), h * 0.08f, w * (0.24f + i * 0.24f), h * 0.12f, fill)
        }
        // Dark horizontal tunnel accent band
        fill.color = Color.parseColor("#0EA5E9")
        canvas.drawRect(0f, h * 0.44f, w, h * 0.48f, fill)
        // Structural station pillars
        fill.color = bp.midSecondary
        for (px in floatArrayOf(0.18f, 0.50f, 0.82f)) {
            canvas.drawRect(w * px - w * 0.032f, 0f, w * px + w * 0.032f, h * 0.74f, fill)
            canvas.drawRect(w * px - w * 0.032f, 0f, w * px + w * 0.032f, h * 0.74f, stroke)
        }
        drawGround(canvas, w, h, 0.74f, bp)
        // Yellow platform safety tactile strip
        fill.color = bp.accent
        canvas.drawRect(0f, h * 0.84f, w, h * 0.875f, fill)
    }

    private fun drawMountainDojo(canvas: Canvas, w: Float, h: Float, bp: BackgroundBlueprint, sw: Float) {
        drawMountainRidge(canvas, w, h, 0.48f, bp.farColor)
        // Open wooden dojo veranda beams & shoji frame
        fill.color = bp.midPrimary
        canvas.drawRect(0f, 0f, w, h * 0.18f, fill)
        canvas.drawRect(0f, 0f, w * 0.22f, h * 0.74f, fill)
        canvas.drawRect(w * 0.78f, 0f, w, h * 0.74f, fill)
        stroke.strokeWidth = sw * 1.4f
        canvas.drawRect(0f, 0f, w * 0.22f, h * 0.74f, stroke)
        canvas.drawRect(w * 0.78f, 0f, w, h * 0.74f, stroke)
        // Low wooden railing across open mountain view
        fill.color = bp.midSecondary
        canvas.drawRect(w * 0.20f, h * 0.62f, w * 0.80f, h * 0.66f, fill)
        drawGround(canvas, w, h, 0.72f, bp)
    }

    private fun drawForestTraining(canvas: Canvas, w: Float, h: Float, bp: BackgroundBlueprint, sw: Float) {
        drawMountainRidge(canvas, w, h, 0.56f, bp.farColor)
        // Layered pine silhouettes
        for (i in 0..10) {
            val tx = w * (i * 0.10f)
            val th = h * (0.28f + (i % 3) * 0.08f)
            fill.color = if (i % 2 == 0) bp.midPrimary else bp.midSecondary
            path.reset()
            path.moveTo(tx, h * 0.74f - th)
            path.lineTo(tx - w * 0.07f, h * 0.74f)
            path.lineTo(tx + w * 0.07f, h * 0.74f)
            path.close()
            canvas.drawPath(path, fill)
        }
        drawGround(canvas, w, h, 0.72f, bp)
        // Iconic scarred wooden sparring posts
        fill.color = Color.parseColor("#6B4226")
        for (px in floatArrayOf(0.16f, 0.84f)) {
            canvas.drawRect(w * px - w * 0.022f, h * 0.44f, w * px + w * 0.022f, h * 0.76f, fill)
            canvas.drawRect(w * px - w * 0.022f, h * 0.44f, w * px + w * 0.022f, h * 0.76f, stroke)
        }
    }

    private fun drawWaterfall(canvas: Canvas, w: Float, h: Float, bp: BackgroundBlueprint, sw: Float, t: Float) {
        // Towering basalt cliff wall
        fill.color = bp.midPrimary
        canvas.drawRect(0f, h * 0.16f, w, h * 0.76f, fill)
        // Foaming twin cascading anime waterfalls
        for (wx in floatArrayOf(0.30f, 0.66f)) {
            val ww = w * 0.14f
            fill.shader = LinearGradient(0f, h * 0.16f, 0f, h * 0.76f, Color.WHITE, Color.parseColor("#7DD3FC"), Shader.TileMode.CLAMP)
            canvas.drawRect(w * wx - ww * 0.5f, h * 0.16f, w * wx + ww * 0.5f, h * 0.76f, fill)
            fill.shader = null
            stroke.color = Color.WHITE
            stroke.strokeWidth = sw * 0.9f
            val shift = (t * h * 0.6f) % (h * 0.14f)
            for (k in 0..4) {
                val ly = h * 0.18f + k * h * 0.12f + shift
                canvas.drawLine(w * wx - ww * 0.25f, ly, w * wx - ww * 0.25f, ly + h * 0.06f, stroke)
                canvas.drawLine(w * wx + ww * 0.2f, ly - h * 0.04f, w * wx + ww * 0.2f, ly + h * 0.03f, stroke)
            }
        }
        drawGround(canvas, w, h, 0.74f, bp)
    }

    private fun drawShipDeck(canvas: Canvas, w: Float, h: Float, bp: BackgroundBlueprint, sw: Float, t: Float) {
        // Churning stormy ocean horizon waves
        fill.color = bp.farColor
        path.reset()
        path.moveTo(-w * 0.1f, h)
        for (i in 0..10) {
            val wx = w * (i * 0.12f - 0.1f)
            val wy = h * 0.62f + sin(t * 2.5f + i) * h * 0.03f
            path.lineTo(wx, wy)
        }
        path.lineTo(w * 1.1f, h)
        path.close()
        canvas.drawPath(path, fill)
        // Central thick timber mast & billowing sail
        fill.color = bp.midSecondary
        canvas.drawRect(w * 0.47f, -h * 0.05f, w * 0.53f, h * 0.72f, fill)
        fill.color = Color.parseColor("#E2E8F0")
        path.reset()
        path.moveTo(w * 0.20f, h * 0.12f)
        path.lineTo(w * 0.80f, h * 0.12f)
        path.quadTo(w * 0.88f, h * 0.36f, w * 0.76f, h * 0.52f)
        path.lineTo(w * 0.24f, h * 0.52f)
        path.quadTo(w * 0.32f, h * 0.36f, w * 0.20f, h * 0.12f)
        path.close()
        canvas.drawPath(path, fill); canvas.drawPath(path, stroke)
        // Wooden ship rail & plank deck
        fill.color = bp.midPrimary
        canvas.drawRect(-w * 0.05f, h * 0.64f, w * 1.05f, h * 0.72f, fill)
        drawGround(canvas, w, h, 0.72f, bp)
    }

    private fun drawBambooGrove(canvas: Canvas, w: Float, h: Float, bp: BackgroundBlueprint, sw: Float) {
        // Dense soaring bamboo stalks
        for (i in 0..14) {
            val bx = w * (i * 0.075f - 0.02f)
            val bw = w * (0.024f + (i % 3) * 0.012f)
            fill.color = if (i % 2 == 0) bp.midPrimary else bp.midSecondary
            canvas.drawRect(bx, -h * 0.05f, bx + bw, h * 0.78f, fill)
            stroke.color = ink
            stroke.strokeWidth = sw * 0.7f
            for (seg in 0..5) {
                val sy = h * (0.12f + seg * 0.13f + (i % 2) * 0.04f)
                canvas.drawLine(bx, sy, bx + bw, sy, stroke)
            }
        }
        // Misty slanted jade sunbeam
        fill.shader = LinearGradient(w * 0.2f, 0f, w * 0.7f, h, Color.argb(95, 220, 252, 231), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        path.reset()
        path.moveTo(w * 0.32f, 0f); path.lineTo(w * 0.54f, 0f); path.lineTo(w * 0.80f, h); path.lineTo(w * 0.45f, h); path.close()
        canvas.drawPath(path, fill)
        fill.shader = null
        drawGround(canvas, w, h, 0.76f, bp)
    }

    private fun drawSakuraRiver(canvas: Canvas, w: Float, h: Float, bp: BackgroundBlueprint, sw: Float) {
        drawClouds(canvas, w, h, Color.WHITE)
        // Sparkling river band
        fill.color = bp.farColor
        canvas.drawRect(0f, h * 0.60f, w, h * 0.74f, fill)
        // Blooming cherry blossom canopies framing left & right
        for (cx in floatArrayOf(0.10f, 0.22f, 0.78f, 0.92f)) {
            fill.color = bp.midSecondary
            canvas.drawCircle(w * cx, h * 0.36f, h * 0.20f, fill)
            fill.color = bp.midPrimary
            canvas.drawCircle(w * cx, h * 0.31f, h * 0.18f, fill)
        }
        drawGround(canvas, w, h, 0.72f, bp)
    }

    private fun drawVolcano(canvas: Canvas, w: Float, h: Float, bp: BackgroundBlueprint, sw: Float) {
        drawMountainRidge(canvas, w, h, 0.44f, bp.farColor)
        // Glowing molten magma river & fissures
        fill.shader = LinearGradient(0f, h * 0.58f, 0f, h * 0.78f, Color.parseColor("#FDE047"), Color.parseColor("#DC2626"), Shader.TileMode.CLAMP)
        canvas.drawRect(0f, h * 0.58f, w, h * 0.78f, fill)
        fill.shader = null
        drawGround(canvas, w, h, 0.74f, bp)
        // Jagged glowing lava crack on obsidian floor
        stroke.color = Color.parseColor("#FF9F1C")
        stroke.strokeWidth = sw * 1.4f
        canvas.drawLine(w * 0.22f, h * 0.76f, w * 0.36f, h * 0.88f, stroke)
        canvas.drawLine(w * 0.36f, h * 0.88f, w * 0.54f, h * 0.84f, stroke)
    }

    private fun drawShrineStairs(canvas: Canvas, w: Float, h: Float, bp: BackgroundBlueprint, sw: Float) {
        // Receding perspective vermilion Torii gates ascending into the sky
        for (i in 0..3) {
            val scale = 1f - i * 0.18f
            val gw = w * 0.56f * scale
            val gh = h * 0.56f * scale
            val top = h * (0.14f + i * 0.08f)
            val left = (w - gw) * 0.5f
            fill.color = if (i % 2 == 0) bp.midPrimary else bp.midSecondary
            canvas.drawRect(left, top, left + gw * 0.10f, top + gh, fill)
            canvas.drawRect(left + gw * 0.90f, top, left + gw, top + gh, fill)
            canvas.drawRect(left - gw * 0.08f, top, left + gw * 1.08f, top + gh * 0.10f, fill)
        }
        drawGround(canvas, w, h, 0.72f, bp)
        // Horizontal stone step lines
        stroke.color = ink
        for (s in 0..4) {
            val sy = h * (0.76f + s * 0.055f)
            canvas.drawLine(0f, sy, w, sy, stroke)
        }
    }

    private fun drawRuinedTemple(canvas: Canvas, w: Float, h: Float, bp: BackgroundBlueprint, sw: Float, t: Float) {
        drawMountainRidge(canvas, w, h, 0.54f, bp.farColor)
        // Shattered ancient stone monolith columns
        val cols = floatArrayOf(0.14f, 0.22f, 0.30f, 0.42f, 0.68f, 0.32f, 0.84f, 0.20f)
        for (i in cols.indices step 2) {
            val cx = w * cols[i]
            val topY = h * cols[i + 1]
            fill.color = bp.midPrimary
            canvas.drawRect(cx - w * 0.04f, topY, cx + w * 0.04f, h * 0.76f, fill)
            canvas.drawRect(cx - w * 0.04f, topY, cx + w * 0.04f, h * 0.76f, stroke)
        }
        // Floating glowing ancient cyan rune shard
        val bob = sin(t * 2.2f) * h * 0.025f
        fill.color = bp.accent
        path.reset()
        path.moveTo(w * 0.50f, h * 0.34f + bob)
        path.lineTo(w * 0.54f, h * 0.46f + bob)
        path.lineTo(w * 0.50f, h * 0.58f + bob)
        path.lineTo(w * 0.46f, h * 0.46f + bob)
        path.close()
        canvas.drawPath(path, fill)
        drawGround(canvas, w, h, 0.74f, bp)
    }

    private fun drawTournamentArena(canvas: Canvas, w: Float, h: Float, bp: BackgroundBlueprint, sw: Float) {
        // Sweeping tiered stadium seating bowl
        fill.color = bp.midSecondary
        canvas.drawRect(0f, h * 0.34f, w, h * 0.72f, fill)
        stroke.color = Color.argb(120, 255, 255, 255)
        stroke.strokeWidth = sw * 0.6f
        for (row in 0..5) {
            val ry = h * (0.40f + row * 0.055f)
            canvas.drawLine(0f, ry, w, ry, stroke)
        }
        // Raised crimson-trimmed tournament ring barrier
        fill.color = bp.accent
        canvas.drawRect(0f, h * 0.68f, w, h * 0.73f, fill)
        drawGround(canvas, w, h, 0.73f, bp)
        // Perspective stone ring tiles
        stroke.color = Color.argb(130, 80, 70, 55)
        for (i in -2..9) {
            canvas.drawLine(w * (i * 0.14f), h * 0.73f, w * (i * 0.22f - 0.18f), h, stroke)
        }
    }

    private fun drawEclipseCanyon(canvas: Canvas, w: Float, h: Float, bp: BackgroundBlueprint, sw: Float) {
        drawMountainRidge(canvas, w, h, 0.50f, bp.farColor)
        drawGround(canvas, w, h, 0.72f, bp)
        // Dramatic cracked desert wasteland fissures
        stroke.color = ink
        stroke.strokeWidth = sw
        canvas.drawLine(w * 0.18f, h * 0.78f, w * 0.38f, h * 0.90f, stroke)
        canvas.drawLine(w * 0.78f, h * 0.76f, w * 0.60f, h * 0.92f, stroke)
    }

    private fun drawAcademyHall(canvas: Canvas, w: Float, h: Float, bp: BackgroundBlueprint, sw: Float) {
        drawClouds(canvas, w, h, Color.parseColor("#FFF8EE"))
        fill.color = Color.parseColor("#2B344D")
        canvas.drawRect(0f, 0f, w, h * 0.16f, fill)
        stroke.color = ink
        stroke.strokeWidth = sw * 1.4f
        for (i in 0..5) {
            val wx = w * (i / 5f)
            fill.color = bp.midPrimary
            canvas.drawRect(wx - w * 0.018f, h * 0.16f, wx + w * 0.018f, h * 0.64f, fill)
            canvas.drawRect(wx - w * 0.018f, h * 0.16f, wx + w * 0.018f, h * 0.64f, stroke)
        }
        fill.color = bp.midSecondary
        canvas.drawRect(0f, h * 0.63f, w, h * 0.72f, fill)
        drawGround(canvas, w, h, 0.72f, bp)
        // Golden slanted sunbeams
        fill.shader = LinearGradient(0f, h * 0.2f, w * 0.3f, h, Color.argb(95, 255, 240, 195), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        for (i in 0..4) {
            val sx = w * (i * 0.2f + 0.03f)
            path.reset()
            path.moveTo(sx, h * 0.20f); path.lineTo(sx + w * 0.14f, h * 0.20f); path.lineTo(sx + w * 0.32f, h); path.lineTo(sx + w * 0.15f, h); path.close()
            canvas.drawPath(path, fill)
        }
        fill.shader = null
    }

    private fun drawAcademyCourtyard(canvas: Canvas, w: Float, h: Float, bp: BackgroundBlueprint, sw: Float) {
        drawClouds(canvas, w, h, Color.WHITE)
        // Classic anime school building facade + center clock tower
        fill.color = bp.midPrimary
        canvas.drawRect(w * 0.08f, h * 0.34f, w * 0.92f, h * 0.74f, fill)
        canvas.drawRect(w * 0.42f, h * 0.18f, w * 0.58f, h * 0.34f, fill)
        fill.color = Color.WHITE
        canvas.drawCircle(w * 0.50f, h * 0.26f, h * 0.05f, fill)
        canvas.drawCircle(w * 0.50f, h * 0.26f, h * 0.05f, stroke)
        // Window grid
        fill.color = Color.parseColor("#38BDF8")
        for (row in 0..1) {
            for (col in 0..7) {
                canvas.drawRect(w * (0.12f + col * 0.095f), h * (0.42f + row * 0.12f), w * (0.19f + col * 0.095f), h * (0.50f + row * 0.12f), fill)
            }
        }
        // Cherry blossom trees framing edges
        fill.color = bp.accent
        canvas.drawCircle(w * 0.08f, h * 0.48f, h * 0.16f, fill)
        canvas.drawCircle(w * 0.92f, h * 0.48f, h * 0.16f, fill)
        drawGround(canvas, w, h, 0.72f, bp)
    }

    private fun drawMoonlitShrine(canvas: Canvas, w: Float, h: Float, bp: BackgroundBlueprint, sw: Float) {
        drawMountainRidge(canvas, w, h, 0.48f, bp.farColor)
        stroke.color = ink
        stroke.strokeWidth = sw * 1.2f
        fill.color = bp.midPrimary
        canvas.drawRect(w * 0.30f, h * 0.22f, w * 0.345f, h * 0.76f, fill)
        canvas.drawRect(w * 0.655f, h * 0.22f, w * 0.70f, h * 0.76f, fill)
        canvas.drawRect(w * 0.24f, h * 0.30f, w * 0.76f, h * 0.34f, fill)
        fill.color = Color.parseColor("#1D2130")
        path.reset()
        path.moveTo(w * 0.19f, h * 0.18f)
        path.quadTo(w * 0.50f, h * 0.24f, w * 0.81f, h * 0.18f)
        path.lineTo(w * 0.79f, h * 0.235f)
        path.quadTo(w * 0.50f, h * 0.275f, w * 0.21f, h * 0.235f)
        path.close()
        canvas.drawPath(path, fill)
        drawGround(canvas, w, h, 0.74f, bp)
    }

    private fun drawCliffStorm(canvas: Canvas, w: Float, h: Float, bp: BackgroundBlueprint, sw: Float) {
        drawMountainRidge(canvas, w, h, 0.52f, bp.farColor)
        drawGround(canvas, w, h, 0.74f, bp)
    }

    private fun drawMountainRidge(canvas: Canvas, w: Float, h: Float, peakFrac: Float, color: Int) {
        fill.color = color
        path.reset()
        path.moveTo(-w * 0.1f, h)
        path.lineTo(w * 0.08f, h * (peakFrac + 0.04f))
        path.lineTo(w * 0.24f, h * (peakFrac + 0.16f))
        path.lineTo(w * 0.40f, h * peakFrac)
        path.lineTo(w * 0.56f, h * (peakFrac + 0.18f))
        path.lineTo(w * 0.74f, h * (peakFrac - 0.02f))
        path.lineTo(w * 0.90f, h * (peakFrac + 0.12f))
        path.lineTo(w * 1.1f, h * (peakFrac - 0.04f))
        path.lineTo(w * 1.1f, h)
        path.close()
        canvas.drawPath(path, fill)
    }
}
