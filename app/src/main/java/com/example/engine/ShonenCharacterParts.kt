package com.example.engine

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.abs
import kotlin.math.sin

internal class ShonenCharacterParts(
    private val fill: Paint,
    private val stroke: Paint,
    private val path: Path,
    private val tmp: Path,
    private val rect: RectF,
    private val ink: Int
) {

    fun drawBackHair(canvas: Canvas, u: Float, style: HairStyle, p: ShonenCharacterPalette, inkW: Float, wind: Float) {
        fill.shader = null
        stroke.color = ink
        stroke.strokeWidth = inkW
        path.reset()

        when (style) {
            HairStyle.HIGH_PONYTAIL -> {
                path.moveTo(-u * 0.08f, -u * 0.82f)
                path.cubicTo(-u * 0.26f, -u * 0.90f, -u * 0.34f - wind, -u * 0.68f, -u * 0.28f - wind * 1.8f, -u * 0.40f)
                path.lineTo(-u * 0.21f - wind * 1.2f, -u * 0.49f)
                path.lineTo(-u * 0.17f - wind, -u * 0.36f)
                path.cubicTo(-u * 0.11f, -u * 0.52f, -u * 0.14f, -u * 0.68f, -u * 0.06f, -u * 0.74f)
                path.close()
                fillAndStroke(canvas, path, p.hairShadow)
                fill.color = p.accent
                canvas.drawCircle(-u * 0.11f, -u * 0.79f, u * 0.028f, fill)
                canvas.drawCircle(-u * 0.11f, -u * 0.79f, u * 0.028f, stroke)
            }
            HairStyle.TWIN_TAILS -> {
                for (side in floatArrayOf(-1f, 1f)) {
                    path.reset()
                    val bx = side * u * 0.13f
                    val w = if (side < 0) -wind * 1.5f else wind * 1.1f
                    path.moveTo(bx, -u * 0.82f)
                    path.cubicTo(bx + side * u * 0.18f, -u * 0.86f, bx + side * u * 0.24f + w, -u * 0.62f, bx + side * u * 0.16f + w, -u * 0.30f)
                    path.lineTo(bx + side * u * 0.10f + w * 0.7f, -u * 0.40f)
                    path.lineTo(bx + side * u * 0.06f + w * 0.5f, -u * 0.28f)
                    path.cubicTo(bx + side * u * 0.04f, -u * 0.50f, bx + side * u * 0.07f, -u * 0.68f, bx, -u * 0.75f)
                    path.close()
                    fillAndStroke(canvas, path, p.hairShadow)
                    fill.color = p.accent
                    canvas.drawCircle(bx + side * u * 0.02f, -u * 0.79f, u * 0.026f, fill)
                    canvas.drawCircle(bx + side * u * 0.02f, -u * 0.79f, u * 0.026f, stroke)
                }
            }
            HairStyle.SAMURAI_TOP_KNOT -> {
                // High sharp samurai chonmage ponytail tied at crown
                path.moveTo(-u * 0.04f, -u * 0.88f)
                path.cubicTo(-u * 0.10f, -u * 1.06f, -u * 0.28f - wind, -u * 1.05f, -u * 0.32f - wind * 1.7f, -u * 0.82f)
                path.lineTo(-u * 0.24f - wind * 1.1f, -u * 0.86f)
                path.lineTo(-u * 0.21f - wind, -u * 0.74f)
                path.cubicTo(-u * 0.14f, -u * 0.88f, -u * 0.08f, -u * 0.90f, u * 0.02f, -u * 0.86f)
                path.close()
                fillAndStroke(canvas, path, p.hair)
                fill.color = p.accent
                rect.set(-u * 0.06f, -u * 0.95f, u * 0.02f, -u * 0.89f)
                canvas.drawRoundRect(rect, u * 0.015f, u * 0.015f, fill)
                canvas.drawRoundRect(rect, u * 0.015f, u * 0.015f, stroke)
            }
            HairStyle.LONG_WILD_LION -> {
                // Huge dramatic sweeping mane
                path.moveTo(-u * 0.16f, -u * 0.84f)
                path.lineTo(-u * 0.30f - wind, -u * 0.74f)
                path.lineTo(-u * 0.24f - wind, -u * 0.60f)
                path.lineTo(-u * 0.34f - wind * 1.4f, -u * 0.38f)
                path.lineTo(-u * 0.22f - wind, -u * 0.24f)
                path.lineTo(u * 0.22f + wind * 0.6f, -u * 0.24f)
                path.lineTo(u * 0.32f + wind * 0.8f, -u * 0.42f)
                path.lineTo(u * 0.24f + wind * 0.5f, -u * 0.62f)
                path.lineTo(u * 0.29f + wind * 0.4f, -u * 0.78f)
                path.lineTo(u * 0.16f, -u * 0.88f)
                path.close()
                fillAndStroke(canvas, path, p.hairShadow)
            }
            HairStyle.LONG_STRAIGHT_FLOW -> {
                path.moveTo(-u * 0.17f, -u * 0.82f)
                path.cubicTo(-u * 0.21f, -u * 0.56f, -u * 0.22f - wind, -u * 0.28f, -u * 0.18f - wind * 1.3f, u * 0.06f)
                path.lineTo(u * 0.18f + wind * 0.6f, u * 0.06f)
                path.cubicTo(u * 0.22f + wind * 0.4f, -u * 0.28f, u * 0.21f, -u * 0.56f, u * 0.17f, -u * 0.82f)
                path.close()
                fillAndStroke(canvas, path, p.hairShadow)
            }
            HairStyle.BRAIDED_WARRIOR -> {
                // Rounded back volume + thick diagonal braid over left shoulder
                canvas.drawOval(-u * 0.17f, -u * 0.88f, u * 0.17f, -u * 0.54f, fill.apply { color = p.hairShadow })
                canvas.drawOval(-u * 0.17f, -u * 0.88f, u * 0.17f, -u * 0.54f, stroke)
                for (i in 0..4) {
                    val bx = -u * 0.14f - i * u * 0.015f - wind * (i * 0.18f)
                    val by = -u * 0.56f + i * u * 0.072f
                    val r = u * (0.036f - i * 0.003f)
                    fill.color = if (i % 2 == 0) p.hair else p.hairShadow
                    canvas.drawOval(bx - r, by - r * 1.15f, bx + r, by + r * 1.15f, fill)
                    canvas.drawOval(bx - r, by - r * 1.15f, bx + r, by + r * 1.15f, stroke)
                }
                // Braid tie ribbon
                fill.color = p.accent
                canvas.drawCircle(-u * 0.20f - wind * 0.8f, -u * 0.24f, u * 0.024f, fill)
            }
            HairStyle.CURTAIN_BOB -> {
                path.moveTo(-u * 0.17f, -u * 0.80f)
                path.lineTo(-u * 0.19f - wind * 0.4f, -u * 0.50f)
                path.lineTo(-u * 0.08f, -u * 0.46f)
                path.lineTo(u * 0.08f, -u * 0.46f)
                path.lineTo(u * 0.19f + wind * 0.3f, -u * 0.50f)
                path.lineTo(u * 0.17f, -u * 0.80f)
                path.close()
                fillAndStroke(canvas, path, p.hairShadow)
            }
            HairStyle.SHORT_CROP_FADE -> {
                // Tight clean athletic silhouette — minimal back overhang
                canvas.drawOval(-u * 0.15f, -u * 0.88f, u * 0.15f, -u * 0.62f, fill.apply { color = p.hairShadow })
                canvas.drawOval(-u * 0.15f, -u * 0.88f, u * 0.15f, -u * 0.62f, stroke)
            }
            HairStyle.SWEPT_RIVAL, HairStyle.MESSY_SHAG -> {
                path.moveTo(-u * 0.17f, -u * 0.78f)
                path.lineTo(-u * 0.21f - wind * 0.7f, -u * 0.50f)
                path.lineTo(-u * 0.12f, -u * 0.55f)
                path.lineTo(-u * 0.07f, -u * 0.45f)
                path.lineTo(u * 0.08f, -u * 0.46f)
                path.lineTo(u * 0.14f, -u * 0.55f)
                path.lineTo(u * 0.20f + wind * 0.4f, -u * 0.50f)
                path.lineTo(u * 0.17f, -u * 0.78f)
                path.close()
                fillAndStroke(canvas, path, p.hairShadow)
            }
            HairStyle.SLICK_CAPTAIN -> {
                path.moveTo(-u * 0.16f, -u * 0.80f)
                path.lineTo(-u * 0.19f - wind * 0.4f, -u * 0.58f)
                path.lineTo(-u * 0.10f, -u * 0.50f)
                path.lineTo(u * 0.10f, -u * 0.50f)
                path.lineTo(u * 0.18f, -u * 0.58f)
                path.lineTo(u * 0.16f, -u * 0.80f)
                path.close()
                fillAndStroke(canvas, path, p.hairShadow)
            }
            HairStyle.DOUBLE_BUNS -> {
                for (side in floatArrayOf(-1f, 1f)) {
                    val bx = side * u * 0.19f + wind * side * 0.25f
                    fill.color = p.hairShadow
                    canvas.drawCircle(bx, -u * 0.79f, u * 0.075f, fill)
                    canvas.drawCircle(bx, -u * 0.79f, u * 0.075f, stroke)
                    fill.color = p.hairHighlight
                    canvas.drawCircle(bx - side * u * 0.018f, -u * 0.815f, u * 0.020f, fill)
                    fill.color = p.accent
                    canvas.drawCircle(bx, -u * 0.72f, u * 0.018f, fill)
                }
            }
            HairStyle.CURLY_CROWN -> {
                fill.color = p.hairShadow
                canvas.drawOval(-u * 0.22f, -u * 0.94f, u * 0.22f, -u * 0.55f, fill)
                canvas.drawOval(-u * 0.22f, -u * 0.94f, u * 0.22f, -u * 0.55f, stroke)
                for (i in -3..3) {
                    val x = i * u * 0.055f
                    val y = -u * (0.88f - (3 - kotlin.math.abs(i)) * 0.012f)
                    fill.color = if (i % 2 == 0) p.hair else p.hairHighlight
                    canvas.drawCircle(x, y, u * 0.045f, fill)
                    canvas.drawCircle(x, y, u * 0.045f, stroke)
                }
            }
            HairStyle.SIDE_BRAID -> {
                for (i in 0..5) {
                    val bx = -u * 0.16f - i * u * 0.014f - wind * (i * 0.12f)
                    val by = -u * 0.62f + i * u * 0.064f
                    val r = u * (0.038f - i * 0.002f)
                    fill.color = if (i % 2 == 0) p.hair else p.hairShadow
                    canvas.drawOval(bx - r, by - r, bx + r, by + r, fill)
                    canvas.drawOval(bx - r, by - r, bx + r, by + r, stroke)
                }
                fill.color = p.accent
                canvas.drawCircle(-u * 0.23f - wind, -u * 0.29f, u * 0.025f, fill)
            }
            HairStyle.WAVY_SHOULDER, HairStyle.FEATHERED_LAYERS -> {
                path.moveTo(-u * 0.17f, -u * 0.82f)
                path.cubicTo(-u * 0.22f, -u * 0.53f, -u * 0.24f - wind, -u * 0.26f, -u * 0.19f - wind * 1.3f, u * 0.04f)
                path.quadTo(-u * 0.12f - wind, -u * 0.04f, -u * 0.10f, -u * 0.18f)
                path.quadTo(-u * 0.02f, -u * 0.03f, 0f, -u * 0.17f)
                path.quadTo(u * 0.08f, -u * 0.02f, u * 0.10f, -u * 0.18f)
                path.quadTo(u * 0.17f + wind, -u * 0.02f, u * 0.20f + wind * 0.7f, u * 0.04f)
                path.cubicTo(u * 0.24f + wind, -u * 0.28f, u * 0.21f, -u * 0.57f, u * 0.17f, -u * 0.82f)
                path.close()
                fillAndStroke(canvas, path, p.hairShadow)
                stroke.color = p.hairHighlight
                stroke.strokeWidth = inkW * 0.45f
                canvas.drawLine(-u * 0.14f, -u * 0.15f, -u * 0.12f - wind, u * 0.015f, stroke)
                canvas.drawLine(u * 0.12f, -u * 0.15f, u * 0.15f + wind, u * 0.015f, stroke)
            }
            HairStyle.UNDERCUT_RIDGE -> {
                path.moveTo(-u * 0.14f, -u * 0.73f)
                path.lineTo(-u * 0.17f, -u * 0.58f)
                path.lineTo(-u * 0.08f, -u * 0.51f)
                path.lineTo(u * 0.12f, -u * 0.50f)
                path.lineTo(u * 0.18f, -u * 0.62f)
                path.lineTo(u * 0.15f, -u * 0.78f)
                path.close()
                fillAndStroke(canvas, path, p.hairShadow)
                stroke.color = p.hairHighlight
                stroke.strokeWidth = inkW * 0.6f
                for (i in 0..2) canvas.drawLine(-u * 0.12f + i * u * 0.035f, -u * 0.56f, -u * 0.10f + i * u * 0.035f, -u * 0.51f, stroke)
            }
            HairStyle.FLAME_UPWARD -> {
                // Tall towering upward blazing hair spikes
                path.moveTo(-u * 0.16f, -u * 0.62f)
                path.lineTo(-u * 0.25f - wind * 0.6f, -u * 0.78f)
                path.lineTo(-u * 0.17f, -u * 0.84f)
                path.lineTo(-u * 0.22f - wind * 0.5f, -u * 1.00f)
                path.lineTo(-u * 0.08f, -u * 0.92f)
                path.lineTo(-u * 0.01f, -u * 1.07f)
                path.lineTo(u * 0.08f, -u * 0.92f)
                path.lineTo(u * 0.21f + wind * 0.4f, -u * 1.01f)
                path.lineTo(u * 0.17f, -u * 0.84f)
                path.lineTo(u * 0.25f + wind * 0.5f, -u * 0.76f)
                path.lineTo(u * 0.15f, -u * 0.62f)
                path.close()
                fillAndStroke(canvas, path, p.hairShadow)
            }
            else -> { // SPIKY_HERO, SWEPT_BACK_MENTOR
                path.moveTo(-u * 0.15f, -u * 0.58f)
                path.lineTo(-u * 0.23f - wind * 0.8f, -u * 0.64f)
                path.lineTo(-u * 0.18f, -u * 0.72f)
                path.lineTo(-u * 0.26f - wind * 0.6f, -u * 0.81f)
                path.lineTo(-u * 0.16f, -u * 0.84f)
                path.lineTo(-u * 0.19f, -u * 0.96f)
                path.lineTo(-u * 0.06f, -u * 0.89f)
                path.lineTo(u * 0.02f, -u * 0.99f)
                path.lineTo(u * 0.10f, -u * 0.89f)
                path.lineTo(u * 0.22f + wind * 0.3f, -u * 0.95f)
                path.lineTo(u * 0.18f, -u * 0.83f)
                path.lineTo(u * 0.26f + wind * 0.5f, -u * 0.77f)
                path.lineTo(u * 0.18f, -u * 0.70f)
                path.lineTo(u * 0.22f + wind * 0.4f, -u * 0.61f)
                path.lineTo(u * 0.14f, -u * 0.56f)
                path.close()
                fillAndStroke(canvas, path, p.hairShadow)
            }
        }
    }

    fun drawFrontHair(canvas: Canvas, u: Float, style: HairStyle, p: ShonenCharacterPalette, inkW: Float, wind: Float) {
        fill.shader = null
        stroke.color = ink
        stroke.strokeWidth = inkW * 0.92f
        path.reset()

        when (style) {
            HairStyle.SWEPT_RIVAL -> {
                path.moveTo(-u * 0.16f, -u * 0.72f)
                path.cubicTo(-u * 0.19f, -u * 0.88f, -u * 0.06f, -u * 0.94f, u * 0.04f, -u * 0.93f)
                path.cubicTo(u * 0.15f, -u * 0.92f, u * 0.19f, -u * 0.80f, u * 0.16f, -u * 0.68f)
                path.lineTo(u * 0.145f, -u * 0.58f)
                path.lineTo(u * 0.11f, -u * 0.70f)
                path.lineTo(u * 0.07f, -u * 0.65f)
                path.lineTo(u * 0.02f, -u * 0.73f)
                path.lineTo(-u * 0.03f, -u * 0.64f)
                path.lineTo(-u * 0.07f, -u * 0.72f)
                path.lineTo(-u * 0.11f, -u * 0.62f)
                path.lineTo(-u * 0.145f, -u * 0.56f)
                path.close()
            }
            HairStyle.HIGH_PONYTAIL, HairStyle.TWIN_TAILS, HairStyle.BRAIDED_WARRIOR -> {
                path.moveTo(-u * 0.15f, -u * 0.70f)
                path.cubicTo(-u * 0.18f, -u * 0.86f, -u * 0.07f, -u * 0.93f, 0f, -u * 0.92f)
                if (style == HairStyle.HIGH_PONYTAIL) {
                    path.lineTo(u * 0.04f + wind * 0.5f, -u * 0.985f)
                    path.lineTo(u * 0.06f, -u * 0.91f)
                }
                path.cubicTo(u * 0.16f, -u * 0.89f, u * 0.18f, -u * 0.78f, u * 0.15f, -u * 0.68f)
                path.lineTo(u * 0.15f + wind * 0.4f, -u * 0.53f)
                path.lineTo(u * 0.115f, -u * 0.67f)
                path.lineTo(u * 0.08f, -u * 0.68f)
                path.lineTo(u * 0.045f, -u * 0.74f)
                path.lineTo(0f, -u * 0.665f)
                path.lineTo(-u * 0.045f, -u * 0.74f)
                path.lineTo(-u * 0.09f, -u * 0.68f)
                path.lineTo(-u * 0.135f - wind * 0.4f, -u * 0.54f)
                path.close()
            }
            HairStyle.CURTAIN_BOB, HairStyle.LONG_STRAIGHT_FLOW -> {
                val sideLen = if (style == HairStyle.LONG_STRAIGHT_FLOW) -u * 0.42f else -u * 0.51f
                path.moveTo(-u * 0.155f, -u * 0.72f)
                path.cubicTo(-u * 0.18f, -u * 0.88f, -u * 0.05f, -u * 0.93f, 0.01f * u, -u * 0.93f)
                path.cubicTo(u * 0.15f, -u * 0.92f, u * 0.18f, -u * 0.80f, u * 0.155f, -u * 0.70f)
                path.lineTo(u * 0.145f, sideLen)
                path.lineTo(u * 0.105f, -u * 0.69f)
                path.lineTo(u * 0.055f, -u * 0.69f)
                path.lineTo(u * 0.02f, -u * 0.76f)
                path.lineTo(-u * 0.02f, -u * 0.69f)
                path.lineTo(-u * 0.065f, -u * 0.70f)
                path.lineTo(-u * 0.105f, -u * 0.68f)
                path.lineTo(-u * 0.145f, sideLen)
                path.close()
            }
            HairStyle.SHORT_CROP_FADE -> {
                path.moveTo(-u * 0.145f, -u * 0.74f)
                path.lineTo(-u * 0.14f, -u * 0.85f)
                path.lineTo(-u * 0.08f, -u * 0.91f)
                path.lineTo(-u * 0.03f, -u * 0.88f)
                path.lineTo(u * 0.02f, -u * 0.93f)
                path.lineTo(u * 0.07f, -u * 0.89f)
                path.lineTo(u * 0.13f, -u * 0.90f)
                path.lineTo(u * 0.148f, -u * 0.74f)
                path.lineTo(u * 0.115f, -u * 0.72f)
                path.lineTo(u * 0.07f, -u * 0.755f)
                path.lineTo(u * 0.02f, -u * 0.725f)
                path.lineTo(-u * 0.03f, -u * 0.755f)
                path.lineTo(-u * 0.08f, -u * 0.725f)
                path.lineTo(-u * 0.12f, -u * 0.75f)
                path.close()
            }
            HairStyle.SLICK_CAPTAIN, HairStyle.SAMURAI_TOP_KNOT -> {
                // High pulled-back crown + dramatic single stray forehead strand
                path.moveTo(-u * 0.148f, -u * 0.73f)
                path.cubicTo(-u * 0.16f, -u * 0.89f, -u * 0.05f, -u * 0.94f, u * 0.02f, -u * 0.94f)
                path.cubicTo(u * 0.14f, -u * 0.93f, u * 0.16f, -u * 0.82f, u * 0.148f, -u * 0.73f)
                path.lineTo(u * 0.125f, -u * 0.67f)
                path.lineTo(u * 0.105f, -u * 0.76f)
                path.quadTo(u * 0.05f, -u * 0.80f, u * 0.01f, -u * 0.77f)
                // Signature dramatic hanging stray strand
                path.lineTo(-u * 0.015f, -u * 0.635f)
                path.lineTo(-u * 0.038f, -u * 0.77f)
                path.quadTo(-u * 0.08f, -u * 0.80f, -u * 0.115f, -u * 0.76f)
                path.lineTo(-u * 0.128f, -u * 0.67f)
                path.close()
            }
            HairStyle.MESSY_SHAG -> {
                path.moveTo(-u * 0.165f, -u * 0.70f)
                path.cubicTo(-u * 0.20f, -u * 0.87f, -u * 0.06f, -u * 0.95f, u * 0.04f, -u * 0.94f)
                path.cubicTo(u * 0.16f, -u * 0.92f, u * 0.20f, -u * 0.80f, u * 0.165f, -u * 0.68f)
                path.lineTo(u * 0.15f, -u * 0.56f)
                path.lineTo(u * 0.11f, -u * 0.68f)
                path.lineTo(u * 0.08f, -u * 0.62f)
                path.lineTo(u * 0.04f, -u * 0.71f)
                path.lineTo(-u * 0.01f, -u * 0.63f)
                path.lineTo(-u * 0.05f, -u * 0.69f)
                path.lineTo(-u * 0.09f, -u * 0.59f) // low roguish bang
                path.lineTo(-u * 0.135f, -u * 0.56f)
                path.close()
            }
            HairStyle.FLAME_UPWARD -> {
                path.moveTo(-u * 0.16f, -u * 0.70f)
                path.lineTo(-u * 0.19f - wind * 0.4f, -u * 0.84f)
                path.lineTo(-u * 0.12f, -u * 0.96f)
                path.lineTo(-u * 0.04f, -u * 0.89f)
                path.lineTo(u * 0.02f, -u * 1.03f)
                path.lineTo(u * 0.09f, -u * 0.89f)
                path.lineTo(u * 0.17f + wind * 0.3f, -u * 0.95f)
                path.lineTo(u * 0.165f, -u * 0.70f)
                path.lineTo(u * 0.125f, -u * 0.63f)
                path.lineTo(u * 0.095f, -u * 0.74f)
                path.lineTo(u * 0.05f, -u * 0.67f)
                path.lineTo(0f, -u * 0.75f)
                path.lineTo(-u * 0.05f, -u * 0.68f)
                path.lineTo(-u * 0.10f, -u * 0.74f)
                path.lineTo(-u * 0.13f, -u * 0.63f)
                path.close()
            }
            HairStyle.CURLY_CROWN -> {
                path.moveTo(-u * 0.16f, -u * 0.70f)
                path.cubicTo(-u * 0.20f, -u * 0.91f, -u * 0.04f, -u * 0.98f, u * 0.04f, -u * 0.95f)
                path.cubicTo(u * 0.17f, -u * 0.93f, u * 0.19f, -u * 0.78f, u * 0.16f, -u * 0.68f)
                for (i in 2 downTo -2) {
                    val x = i * u * 0.052f
                    path.quadTo(x + u * 0.028f, -u * 0.70f, x, -u * 0.64f - abs(i) * u * 0.004f)
                }
                path.close()
            }
            HairStyle.UNDERCUT_RIDGE -> {
                path.moveTo(-u * 0.15f, -u * 0.70f)
                path.lineTo(-u * 0.14f, -u * 0.83f)
                path.quadTo(-u * 0.03f, -u * 0.99f, u * 0.09f, -u * 0.90f)
                path.quadTo(u * 0.18f, -u * 0.85f, u * 0.15f, -u * 0.69f)
                path.lineTo(u * 0.11f, -u * 0.65f)
                path.lineTo(u * 0.07f, -u * 0.76f)
                path.lineTo(u * 0.01f, -u * 0.70f)
                path.lineTo(-u * 0.06f, -u * 0.75f)
                path.lineTo(-u * 0.11f, -u * 0.64f)
                path.close()
            }
            HairStyle.SIDE_BRAID -> {
                path.moveTo(-u * 0.16f, -u * 0.71f)
                path.cubicTo(-u * 0.20f, -u * 0.91f, -u * 0.05f, -u * 0.97f, u * 0.04f, -u * 0.93f)
                path.cubicTo(u * 0.17f, -u * 0.90f, u * 0.18f, -u * 0.77f, u * 0.15f, -u * 0.68f)
                path.lineTo(u * 0.12f, -u * 0.58f)
                path.lineTo(u * 0.08f, -u * 0.72f)
                path.lineTo(u * 0.01f, -u * 0.67f)
                path.lineTo(-u * 0.04f, -u * 0.74f)
                path.lineTo(-u * 0.10f, -u * 0.64f)
                path.close()
            }
            HairStyle.DOUBLE_BUNS -> {
                path.moveTo(-u * 0.15f, -u * 0.70f)
                path.cubicTo(-u * 0.19f, -u * 0.89f, -u * 0.04f, -u * 0.97f, u * 0.04f, -u * 0.94f)
                path.cubicTo(u * 0.17f, -u * 0.91f, u * 0.18f, -u * 0.77f, u * 0.15f, -u * 0.69f)
                path.lineTo(u * 0.10f, -u * 0.62f)
                path.quadTo(u * 0.04f, -u * 0.74f, -u * 0.02f, -u * 0.66f)
                path.quadTo(-u * 0.08f, -u * 0.76f, -u * 0.14f, -u * 0.62f)
                path.close()
            }
            HairStyle.WAVY_SHOULDER, HairStyle.FEATHERED_LAYERS -> {
                path.moveTo(-u * 0.16f, -u * 0.70f)
                path.cubicTo(-u * 0.19f, -u * 0.90f, -u * 0.05f, -u * 0.96f, u * 0.04f, -u * 0.93f)
                path.cubicTo(u * 0.17f, -u * 0.91f, u * 0.18f, -u * 0.78f, u * 0.15f, -u * 0.69f)
                path.lineTo(u * 0.12f, -u * 0.56f)
                path.lineTo(u * 0.06f, -u * 0.72f)
                path.quadTo(u * 0.01f, -u * 0.65f, -u * 0.04f, -u * 0.73f)
                path.lineTo(-u * 0.11f, -u * 0.57f)
                path.close()
            }
            else -> { // SPIKY_HERO, SWEPT_BACK_MENTOR, LONG_WILD_LION
                path.moveTo(-u * 0.165f, -u * 0.69f)
                path.lineTo(-u * 0.21f - wind * 0.4f, -u * 0.77f)
                path.lineTo(-u * 0.15f, -u * 0.82f)
                path.lineTo(-u * 0.13f, -u * 0.94f)
                path.lineTo(-u * 0.03f, -u * 0.87f)
                path.lineTo(u * 0.04f, -u * 0.96f)
                path.lineTo(u * 0.10f, -u * 0.87f)
                path.lineTo(u * 0.19f + wind * 0.3f, -u * 0.91f)
                path.lineTo(u * 0.16f, -u * 0.80f)
                path.lineTo(u * 0.21f + wind * 0.3f, -u * 0.74f)
                path.lineTo(u * 0.155f, -u * 0.66f)
                path.lineTo(u * 0.125f, -u * 0.59f)
                path.lineTo(u * 0.105f, -u * 0.72f)
                path.lineTo(u * 0.068f, -u * 0.655f)
                path.lineTo(u * 0.035f, -u * 0.735f)
                path.lineTo(u * 0.002f, -u * 0.645f)
                path.lineTo(-u * 0.038f, -u * 0.735f)
                path.lineTo(-u * 0.080f, -u * 0.665f)
                path.lineTo(-u * 0.115f, -u * 0.72f)
                path.lineTo(-u * 0.132f, -u * 0.595f)
                path.close()
            }
        }

        fill.color = p.hair
        canvas.drawPath(path, fill)

        // Clipped cel shadow half + signature jagged anime crown highlight + optional tip streaks
        canvas.save()
        canvas.clipPath(path)
        fill.color = p.hairShadow
        canvas.drawRect(-u * 0.25f, -u * 1.08f, -u * 0.03f, -u * 0.40f, fill)

        fill.color = p.hairHighlight
        tmp.reset()
        val hy = if (style == HairStyle.SHORT_CROP_FADE) -u * 0.82f else -u * 0.80f
        tmp.moveTo(-u * 0.12f, hy)
        tmp.lineTo(-u * 0.05f, hy - u * 0.04f)
        tmp.lineTo(0f, hy - u * 0.005f)
        tmp.lineTo(u * 0.06f, hy - u * 0.045f)
        tmp.lineTo(u * 0.13f, hy)
        tmp.lineTo(u * 0.12f, hy + u * 0.025f)
        tmp.lineTo(u * 0.055f, hy - u * 0.015f)
        tmp.lineTo(0f, hy + u * 0.015f)
        tmp.lineTo(-u * 0.05f, hy - u * 0.012f)
        tmp.lineTo(-u * 0.11f, hy + u * 0.025f)
        tmp.close()
        canvas.drawPath(tmp, fill)

        if (p.hairTipAccent != null) {
            fill.color = p.hairTipAccent
            tmp.reset()
            tmp.moveTo(-u * 0.025f, -u * 0.70f)
            tmp.lineTo(u * 0.03f, -u * 0.73f)
            tmp.lineTo(u * 0.004f, -u * 0.635f)
            tmp.close()
            canvas.drawPath(tmp, fill)
            tmp.reset()
            tmp.moveTo(u * 0.045f, -u * 0.71f)
            tmp.lineTo(u * 0.095f, -u * 0.72f)
            tmp.lineTo(u * 0.07f, -u * 0.645f)
            tmp.close()
            canvas.drawPath(tmp, fill)
        }
        canvas.restore()

        canvas.drawPath(path, stroke)
    }

    fun drawBackOutfit(canvas: Canvas, u: Float, style: OutfitStyle, p: ShonenCharacterPalette, inkW: Float, wind: Float) {
        fill.shader = null
        stroke.color = ink
        stroke.strokeWidth = inkW * 0.95f
        when (style) {
            OutfitStyle.MENTOR_CLOAK_PAULDRONS, OutfitStyle.CAPTAIN_COAT, OutfitStyle.EXPLORER_CLOAK -> {
                path.reset()
                path.moveTo(-u * 0.20f, -u * 0.42f)
                path.cubicTo(-u * 0.37f, -u * 0.28f, -u * 0.44f - wind * 1.5f, -u * 0.05f, -u * 0.48f - wind * 2f, u * 0.10f)
                path.lineTo(u * 0.40f + wind * 0.8f, u * 0.10f)
                path.cubicTo(u * 0.38f, -u * 0.12f, u * 0.32f, -u * 0.32f, u * 0.20f, -u * 0.42f)
                path.close()
                fillAndStroke(canvas, path, when (style) {
                    OutfitStyle.CAPTAIN_COAT -> p.accentShadow
                    OutfitStyle.EXPLORER_CLOAK -> p.jacket
                    else -> p.jacketShadow
                })
                if (style == OutfitStyle.EXPLORER_CLOAK) {
                    stroke.color = p.jacketTrim
                    stroke.strokeWidth = inkW * 0.75f
                    canvas.drawLine(-u * 0.33f, -u * 0.12f, -u * 0.12f, u * 0.08f, stroke)
                    canvas.drawLine(u * 0.12f, u * 0.08f, u * 0.35f + wind, -u * 0.12f, stroke)
                }
            }
            OutfitStyle.BATTLE_JACKET_SCARF -> {
                path.reset()
                path.moveTo(-u * 0.06f, -u * 0.45f)
                path.cubicTo(-u * 0.24f, -u * 0.50f - wind, -u * 0.36f, -u * 0.34f + wind, -u * 0.46f - wind * 1.4f, -u * 0.44f - wind)
                path.lineTo(-u * 0.41f - wind, -u * 0.34f + wind * 0.5f)
                path.cubicTo(-u * 0.30f, -u * 0.28f + wind, -u * 0.20f, -u * 0.38f, -u * 0.05f, -u * 0.36f)
                path.close()
                fillAndStroke(canvas, path, p.accent)
            }
            OutfitStyle.CYBER_HOODIE -> {
                // Resting folded hood halo behind shoulders
                path.reset()
                path.moveTo(-u * 0.19f, -u * 0.43f)
                path.quadTo(0f, -u * 0.56f, u * 0.19f, -u * 0.43f)
                path.lineTo(u * 0.15f, -u * 0.34f)
                path.lineTo(-u * 0.15f, -u * 0.34f)
                path.close()
                fillAndStroke(canvas, path, p.jacketShadow)
            }
            else -> Unit
        }
    }

    fun drawTorso(canvas: Canvas, u: Float, sw: Float, style: OutfitStyle, p: ShonenCharacterPalette, inkW: Float, thinInk: Float) {
        fill.shader = null
        stroke.color = ink
        stroke.strokeWidth = inkW

        path.reset()
        path.moveTo(-u * 0.07f, -u * 0.44f)
        path.lineTo(-sw, -u * 0.38f)
        path.lineTo(-sw * 1.12f, u * 0.09f)
        path.lineTo(sw * 1.12f, u * 0.09f)
        path.lineTo(sw, -u * 0.38f)
        path.lineTo(u * 0.07f, -u * 0.44f)
        path.close()
        fill.color = p.jacket
        canvas.drawPath(path, fill)

        // Left-side hard cel shadow + cloth folds
        canvas.save()
        canvas.clipPath(path)
        fill.color = p.jacketShadow
        canvas.drawRect(-sw * 1.3f, -u * 0.48f, -u * 0.02f, u * 0.14f, fill)
        stroke.color = p.jacketTrim
        stroke.strokeWidth = inkW * 0.9f
        canvas.drawLine(u * 0.08f, -u * 0.425f, sw * 0.96f, -u * 0.37f, stroke)
        stroke.color = ink
        stroke.strokeWidth = thinInk
        canvas.drawLine(-sw * 0.65f, -u * 0.25f, -sw * 0.22f, -u * 0.06f, stroke)
        canvas.drawLine(sw * 0.62f, -u * 0.24f, sw * 0.20f, -u * 0.04f, stroke)
        canvas.restore()

        stroke.color = ink
        stroke.strokeWidth = inkW
        canvas.drawPath(path, stroke)

        when (style) {
            OutfitStyle.MARTIAL_GI, OutfitStyle.SHRINE_ROBE, OutfitStyle.CELESTIAL_KIMONO, OutfitStyle.ORACLE_ROBE -> {
                // Classic overlapping V-wrap kimono/gi collar
                tmp.reset()
                tmp.moveTo(-u * 0.095f, -u * 0.435f)
                tmp.lineTo(u * 0.095f, -u * 0.435f)
                tmp.lineTo(0f, -u * 0.18f)
                tmp.close()
                fillAndStroke(canvas, tmp, p.shirt)

                stroke.color = p.jacketTrim
                stroke.strokeWidth = inkW * 1.8f
                canvas.drawLine(-u * 0.09f, -u * 0.43f, u * 0.045f, -u * 0.12f, stroke)
                canvas.drawLine(u * 0.09f, -u * 0.43f, -u * 0.025f, -u * 0.20f, stroke)
                stroke.color = ink
                stroke.strokeWidth = thinInk * 1.2f
                canvas.drawLine(-u * 0.09f, -u * 0.43f, u * 0.045f, -u * 0.12f, stroke)
                // Waist sash
                fill.color = p.accent
                canvas.drawRect(-sw * 0.78f, -u * 0.04f, sw * 0.78f, u * 0.04f, fill)
                canvas.drawRect(-sw * 0.78f, -u * 0.04f, sw * 0.78f, u * 0.04f, stroke)
            }
            OutfitStyle.SHINOBI_VEST -> {
                // Cross-chest tactical straps & central zip line
                stroke.color = ink
                stroke.strokeWidth = inkW * 0.85f
                canvas.drawLine(0f, -u * 0.43f, 0f, u * 0.09f, stroke)
                fill.color = p.jacketTrim
                for (side in floatArrayOf(-1f, 1f)) {
                    rect.set(side * u * 0.095f - u * 0.024f, -u * 0.41f, side * u * 0.095f + u * 0.024f, -u * 0.18f)
                    canvas.drawRoundRect(rect, u * 0.01f, u * 0.01f, fill)
                    canvas.drawRoundRect(rect, u * 0.01f, u * 0.01f, stroke)
                }
            }
            OutfitStyle.ACADEMY_BLAZER -> {
                tmp.reset()
                tmp.moveTo(-u * 0.068f, -u * 0.435f)
                tmp.lineTo(u * 0.068f, -u * 0.435f)
                tmp.lineTo(0f, -u * 0.16f)
                tmp.close()
                fillAndStroke(canvas, tmp, p.shirt)
                // Crisp school necktie
                tmp.reset()
                tmp.moveTo(-u * 0.018f, -u * 0.40f)
                tmp.lineTo(u * 0.018f, -u * 0.40f)
                tmp.lineTo(u * 0.028f, -u * 0.24f)
                tmp.lineTo(0f, -u * 0.17f)
                tmp.lineTo(-u * 0.028f, -u * 0.24f)
                tmp.close()
                fillAndStroke(canvas, tmp, p.accent)
            }
            OutfitStyle.CYBER_HOODIE -> {
                // Glowing neon vertical chest piping & drawstrings
                stroke.color = p.jacketTrim
                stroke.strokeWidth = inkW * 0.95f
                canvas.drawLine(-u * 0.07f, -u * 0.40f, -u * 0.07f, u * 0.08f, stroke)
                canvas.drawLine(u * 0.07f, -u * 0.40f, u * 0.07f, u * 0.08f, stroke)
                canvas.drawLine(-sw * 0.65f, -u * 0.22f, sw * 0.65f, -u * 0.22f, stroke)
            }
            else -> {
                // Inner V-neck shirt + sharp lapels
                tmp.reset()
                tmp.moveTo(-u * 0.068f, -u * 0.435f)
                tmp.lineTo(u * 0.068f, -u * 0.435f)
                tmp.lineTo(u * 0.052f, u * 0.09f)
                tmp.lineTo(-u * 0.052f, u * 0.09f)
                tmp.close()
                fillAndStroke(canvas, tmp, p.shirt)

                for (side in floatArrayOf(-1f, 1f)) {
                    tmp.reset()
                    tmp.moveTo(side * u * 0.068f, -u * 0.435f)
                    tmp.lineTo(side * u * 0.135f, -u * 0.30f)
                    tmp.lineTo(side * u * 0.056f, -u * 0.12f)
                    tmp.lineTo(side * u * 0.050f, u * 0.09f)
                    tmp.lineTo(side * u * 0.088f, u * 0.09f)
                    tmp.lineTo(side * u * 0.095f, -u * 0.11f)
                    tmp.lineTo(side * u * 0.165f, -u * 0.30f)
                    tmp.lineTo(side * u * 0.105f, -u * 0.42f)
                    tmp.close()
                    fill.color = p.jacketTrim
                    canvas.drawPath(tmp, fill)
                    stroke.strokeWidth = thinInk * 1.1f
                    canvas.drawPath(tmp, stroke)
                }
            }
        }

        // Signature chest / shoulder details
        when (style) {
            OutfitStyle.TRENCH_PENDANT -> {
                tmp.reset()
                tmp.moveTo(0f, -u * 0.32f)
                tmp.lineTo(u * 0.024f, -u * 0.275f)
                tmp.lineTo(0f, -u * 0.23f)
                tmp.lineTo(-u * 0.024f, -u * 0.275f)
                tmp.close()
                fillAndStroke(canvas, tmp, p.accent)
            }
            OutfitStyle.MENTOR_CLOAK_PAULDRONS -> {
                for (side in floatArrayOf(-1f, 1f)) {
                    rect.set(side * sw * 0.55f - u * 0.12f, -u * 0.42f, side * sw * 0.55f + u * 0.12f, -u * 0.24f)
                    fill.color = if (side < 0) p.accentShadow else p.accent
                    canvas.drawRoundRect(rect, u * 0.04f, u * 0.04f, fill)
                    stroke.strokeWidth = inkW * 0.9f
                    canvas.drawRoundRect(rect, u * 0.04f, u * 0.04f, stroke)
                }
            }
            OutfitStyle.CAPTAIN_COAT -> {
                // Gold braided commander epaulets
                for (side in floatArrayOf(-1f, 1f)) {
                    rect.set(side * sw * 0.62f - u * 0.10f, -u * 0.42f, side * sw * 0.62f + u * 0.10f, -u * 0.35f)
                    fill.color = p.jacketTrim
                    canvas.drawRoundRect(rect, u * 0.02f, u * 0.02f, fill)
                    stroke.strokeWidth = inkW * 0.8f
                    canvas.drawRoundRect(rect, u * 0.02f, u * 0.02f, stroke)
                }
            }
            OutfitStyle.TECH_ARMOR -> {
                for (side in floatArrayOf(-1f, 1f)) {
                    path.reset()
                    path.moveTo(side * sw * 0.55f, -u * 0.39f)
                    path.lineTo(side * sw * 1.02f, -u * 0.31f)
                    path.lineTo(side * sw * 0.90f, -u * 0.14f)
                    path.lineTo(side * sw * 0.48f, -u * 0.20f)
                    path.close()
                    fillAndStroke(canvas, path, p.accentShadow)
                    stroke.color = p.jacketTrim
                    stroke.strokeWidth = thinInk * 1.2f
                    canvas.drawLine(side * sw * 0.57f, -u * 0.28f, side * sw * 0.89f, -u * 0.24f, stroke)
                    stroke.color = ink
                }
                fill.color = p.aura
                canvas.drawCircle(0f, -u * 0.22f, u * 0.025f, fill)
            }
            OutfitStyle.STREETWEAR -> {
                stroke.color = p.jacketTrim
                stroke.strokeWidth = inkW * 0.9f
                canvas.drawLine(-sw * 0.70f, -u * 0.14f, sw * 0.70f, -u * 0.14f, stroke)
                rect.set(sw * 0.35f, -u * 0.09f, sw * 0.72f, u * 0.045f)
                fill.color = p.accentShadow
                canvas.drawRoundRect(rect, u * 0.012f, u * 0.012f, fill)
                canvas.drawRoundRect(rect, u * 0.012f, u * 0.012f, stroke)
            }
            OutfitStyle.ROYAL_UNIFORM -> {
                for (side in floatArrayOf(-1f, 1f)) {
                    stroke.color = p.jacketTrim
                    stroke.strokeWidth = inkW * 1.25f
                    canvas.drawLine(side * u * 0.05f, -u * 0.40f, side * u * 0.22f, -u * 0.08f, stroke)
                    for (i in 0..2) {
                        fill.color = p.jacketTrim
                        canvas.drawCircle(side * u * (0.10f + i * 0.03f), -u * (0.32f - i * 0.09f), u * 0.009f, fill)
                    }
                }
            }
            OutfitStyle.BATTLE_DRESS -> {
                stroke.color = p.jacketTrim
                stroke.strokeWidth = inkW * 1.15f
                canvas.drawLine(-sw * 0.68f, -u * 0.36f, sw * 0.55f, -u * 0.05f, stroke)
                canvas.drawLine(sw * 0.68f, -u * 0.36f, -sw * 0.55f, -u * 0.05f, stroke)
                fill.color = p.accent
                canvas.drawCircle(0f, -u * 0.205f, u * 0.025f, fill)
            }
            OutfitStyle.CELESTIAL_KIMONO, OutfitStyle.ORACLE_ROBE -> {
                stroke.color = p.jacketTrim
                stroke.strokeWidth = inkW * 0.75f
                for (side in floatArrayOf(-1f, 1f)) {
                    canvas.drawLine(side * u * 0.105f, -u * 0.40f, -side * u * 0.06f, -u * 0.08f, stroke)
                    if (style == OutfitStyle.CELESTIAL_KIMONO) {
                        for (i in 0..2) canvas.drawCircle(side * u * (0.20f + i * 0.045f), -u * (0.30f - i * 0.10f), u * 0.008f, fill.apply { color = p.accent })
                    }
                }
            }
            else -> Unit
        }
    }

    fun drawCollar(canvas: Canvas, u: Float, style: OutfitStyle, p: ShonenCharacterPalette, inkW: Float, thinInk: Float) {
        fill.shader = null
        stroke.color = ink
        stroke.strokeWidth = inkW * 0.95f
        when (style) {
            OutfitStyle.BATTLE_JACKET_SCARF -> {
                rect.set(-u * 0.095f, -u * 0.475f, u * 0.095f, -u * 0.375f)
                fill.color = p.accent
                canvas.drawRoundRect(rect, u * 0.032f, u * 0.032f, fill)
                canvas.drawRoundRect(rect, u * 0.032f, u * 0.032f, stroke)
                stroke.strokeWidth = thinInk
                canvas.drawLine(-u * 0.08f, -u * 0.425f, u * 0.08f, -u * 0.415f, stroke)
                path.reset()
                path.moveTo(-u * 0.02f, -u * 0.385f)
                path.lineTo(u * 0.06f, -u * 0.385f)
                path.lineTo(u * 0.09f, -u * 0.19f)
                path.lineTo(u * 0.01f, -u * 0.22f)
                path.close()
                stroke.strokeWidth = inkW * 0.85f
                fillAndStroke(canvas, path, p.accentShadow)
            }
            OutfitStyle.MARTIAL_GI, OutfitStyle.SHRINE_ROBE -> Unit
            else -> {
                for (side in floatArrayOf(-1f, 1f)) {
                    path.reset()
                    path.moveTo(side * u * 0.052f, -u * 0.43f)
                    path.lineTo(side * u * 0.095f, -u * (if (style == OutfitStyle.CAPTAIN_COAT) 0.54f else 0.515f))
                    path.lineTo(side * u * 0.138f, -u * 0.41f)
                    path.close()
                    fillAndStroke(canvas, path, if (side < 0) p.jacketShadow else p.jacket)
                }
            }
        }
    }

    fun drawFaceAccessory(
        canvas: Canvas,
        u: Float,
        headW: Float,
        chinShift: Float,
        eyeY: Float,
        eyeSpacing: Float,
        accessory: FaceAccessory,
        p: ShonenCharacterPalette,
        inkW: Float,
        thinInk: Float,
        wind: Float
    ) {
        fill.shader = null
        when (accessory) {
            FaceAccessory.NONE -> Unit
            FaceAccessory.CHEEK_SCAR -> {
                stroke.color = Color.parseColor("#B0646A")
                stroke.strokeWidth = thinInk * 1.3f
                canvas.drawLine(-u * 0.075f, -u * 0.625f, -u * 0.035f, -u * 0.588f, stroke)
            }
            FaceAccessory.EYE_SCAR_VERTICAL -> {
                val ex = -eyeSpacing + chinShift
                stroke.color = Color.parseColor("#A8555C")
                stroke.strokeWidth = thinInk * 1.35f
                canvas.drawLine(ex - u * 0.008f, eyeY - u * 0.055f, ex + u * 0.012f, eyeY + u * 0.055f, stroke)
            }
            FaceAccessory.NOSE_BANDAGE -> {
                rect.set(chinShift - u * 0.044f, -u * 0.635f, chinShift + u * 0.048f, -u * 0.612f)
                fill.color = Color.parseColor("#FFF8EE")
                canvas.drawRoundRect(rect, u * 0.008f, u * 0.008f, fill)
                stroke.color = ink
                stroke.strokeWidth = thinInk * 0.9f
                canvas.drawRoundRect(rect, u * 0.008f, u * 0.008f, stroke)
            }
            FaceAccessory.FOREHEAD_HEADBAND -> {
                rect.set(-headW * 1.02f, -u * 0.775f, headW * 1.02f, -u * 0.735f)
                fill.color = p.accent
                canvas.drawRoundRect(rect, u * 0.01f, u * 0.01f, fill)
                stroke.color = ink
                stroke.strokeWidth = thinInk * 1.1f
                canvas.drawRoundRect(rect, u * 0.01f, u * 0.01f, stroke)
                // Metallic emblem plate
                rect.set(chinShift - u * 0.045f, -u * 0.770f, chinShift + u * 0.045f, -u * 0.740f)
                fill.color = Color.parseColor("#CBD5E1")
                canvas.drawRoundRect(rect, u * 0.008f, u * 0.008f, fill)
                canvas.drawRoundRect(rect, u * 0.008f, u * 0.008f, stroke)
                // Fluttering headband ribbon tail
                path.reset()
                path.moveTo(-headW, -u * 0.755f)
                path.quadTo(-headW - u * 0.12f, -u * 0.79f - wind, -headW - u * 0.22f - wind, -u * 0.70f + wind * 0.5f)
                stroke.color = p.accent
                stroke.strokeWidth = inkW * 1.4f
                canvas.drawPath(path, stroke)
            }
            FaceAccessory.EYEPATCH_LEFT -> {
                val ex = -eyeSpacing + chinShift
                stroke.color = ink
                stroke.strokeWidth = thinInk * 1.5f
                canvas.drawLine(-headW, eyeY - u * 0.03f, headW * 0.85f, eyeY - u * 0.09f, stroke)
                fill.color = Color.parseColor("#141722")
                path.reset()
                path.moveTo(ex - u * 0.048f, eyeY - u * 0.022f)
                path.lineTo(ex + u * 0.046f, eyeY - u * 0.022f)
                path.lineTo(ex + u * 0.032f, eyeY + u * 0.034f)
                path.lineTo(ex - u * 0.034f, eyeY + u * 0.034f)
                path.close()
                fillAndStroke(canvas, path, Color.parseColor("#141722"))
            }
            FaceAccessory.SHARP_GLASSES -> {
                stroke.color = ink
                stroke.strokeWidth = thinInk * 1.25f
                val lw = u * 0.048f
                val lh = u * 0.028f
                for (side in floatArrayOf(-1f, 1f)) {
                    val cx = side * eyeSpacing + chinShift
                    rect.set(cx - lw, eyeY - lh, cx + lw, eyeY + lh)
                    fill.color = Color.argb(48, 220, 245, 255)
                    canvas.drawRoundRect(rect, u * 0.008f, u * 0.008f, fill)
                    canvas.drawRoundRect(rect, u * 0.008f, u * 0.008f, stroke)
                    // Anime glasses diagonal gleam
                    stroke.color = Color.argb(190, 255, 255, 255)
                    canvas.drawLine(cx - lw * 0.6f, eyeY + lh * 0.5f, cx - lw * 0.1f, eyeY - lh * 0.5f, stroke)
                    stroke.color = ink
                }
                canvas.drawLine(chinShift - eyeSpacing + lw, eyeY, chinShift + eyeSpacing - lw, eyeY, stroke)
            }
            FaceAccessory.VISOR_SHADES -> {
                path.reset()
                path.moveTo(-headW * 0.92f, eyeY - u * 0.032f)
                path.lineTo(headW * 0.96f, eyeY - u * 0.032f)
                path.lineTo(headW * 0.80f, eyeY + u * 0.028f)
                path.lineTo(chinShift, eyeY + u * 0.012f)
                path.lineTo(-headW * 0.78f, eyeY + u * 0.028f)
                path.close()
                fill.color = Color.argb(215, 15, 23, 42)
                canvas.drawPath(path, fill)
                stroke.color = p.accent
                stroke.strokeWidth = thinInk * 1.4f
                canvas.drawPath(path, stroke)
            }
            FaceAccessory.LOWER_FACE_MASK -> {
                path.reset()
                path.moveTo(-headW * 0.92f, -u * 0.61f)
                path.quadTo(chinShift, -u * 0.635f, headW * 0.92f, -u * 0.61f)
                path.lineTo(headW * 0.84f, -u * 0.57f)
                path.lineTo(chinShift, -u * 0.485f)
                path.lineTo(-headW * 0.84f, -u * 0.57f)
                path.close()
                stroke.color = ink
                stroke.strokeWidth = inkW * 0.85f
                fillAndStroke(canvas, path, Color.parseColor("#181E2E"))
            }
            FaceAccessory.CHEEK_MARKS -> {
                stroke.color = p.accent
                stroke.strokeWidth = thinInk * 1.15f
                for (side in floatArrayOf(-1f, 1f)) {
                    val cx = side * eyeSpacing * 1.25f + chinShift
                    canvas.drawLine(cx - side * u * 0.02f, -u * 0.615f, cx + side * u * 0.015f, -u * 0.618f, stroke)
                    canvas.drawLine(cx - side * u * 0.018f, -u * 0.600f, cx + side * u * 0.018f, -u * 0.602f, stroke)
                }
            }
            FaceAccessory.HORN_CREST -> {
                for (side in floatArrayOf(-1f, 1f)) {
                    path.reset()
                    path.moveTo(side * u * 0.075f, -u * 0.86f)
                    path.lineTo(side * u * 0.145f, -u * 1.00f)
                    path.lineTo(side * u * 0.115f, -u * 0.83f)
                    path.close()
                    stroke.color = ink
                    stroke.strokeWidth = inkW * 0.8f
                    fillAndStroke(canvas, path, p.accent)
                }
            }
            FaceAccessory.EARRINGS_DROP -> {
                for (side in floatArrayOf(-1f, 1f)) {
                    val ex = side * headW * 0.98f
                    rect.set(ex - u * 0.012f, -u * 0.615f, ex + u * 0.012f, -u * 0.545f)
                    fill.color = Color.WHITE
                    canvas.drawRect(rect, fill)
                    fill.color = p.accent
                    canvas.drawCircle(ex, -u * 0.585f, u * 0.008f, fill)
                    stroke.color = ink
                    stroke.strokeWidth = thinInk * 0.85f
                    canvas.drawRect(rect, stroke)
                }
            }
            FaceAccessory.FRECKLES -> {
                fill.color = Color.argb(210, Color.red(p.accentShadow), Color.green(p.accentShadow), Color.blue(p.accentShadow))
                for (side in floatArrayOf(-1f, 1f)) {
                    for (i in 0..2) canvas.drawCircle(side * (eyeSpacing * 1.12f + (i % 2) * u * 0.012f), -u * (0.605f + i * 0.010f), u * 0.0045f, fill)
                }
            }
            FaceAccessory.STAR_MARK, FaceAccessory.MOON_MARK -> {
                val x = headW * 0.70f
                val y = -u * 0.72f
                fill.color = p.jacketTrim
                path.reset()
                if (accessory == FaceAccessory.STAR_MARK) {
                    for (i in 0 until 10) {
                        val angle = -Math.PI / 2.0 + i * Math.PI / 5.0
                        val radius = if (i % 2 == 0) u * 0.026f else u * 0.012f
                        val px = x + kotlin.math.cos(angle).toFloat() * radius
                        val py = y + kotlin.math.sin(angle).toFloat() * radius
                        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    path.close()
                    canvas.drawPath(path, fill)
                    stroke.color = ink
                    stroke.strokeWidth = thinInk * 0.7f
                    canvas.drawPath(path, stroke)
                } else {
                    canvas.drawCircle(x, y, u * 0.024f, fill)
                    fill.color = p.skin
                    canvas.drawCircle(x + u * 0.012f, y - u * 0.008f, u * 0.021f, fill)
                }
            }
            FaceAccessory.MONOCLE -> {
                stroke.color = p.jacketTrim
                stroke.strokeWidth = thinInk * 1.3f
                val cx = eyeSpacing + chinShift
                canvas.drawCircle(cx, eyeY, u * 0.047f, stroke)
                canvas.drawLine(cx + u * 0.035f, eyeY + u * 0.035f, cx + u * 0.065f, eyeY + u * 0.10f, stroke)
                stroke.color = Color.argb(180, 255, 255, 255)
                canvas.drawLine(cx - u * 0.018f, eyeY - u * 0.024f, cx + u * 0.004f, eyeY - u * 0.034f, stroke)
            }
            FaceAccessory.CROWN -> {
                path.reset()
                path.moveTo(-u * 0.12f, -u * 0.85f)
                path.lineTo(-u * 0.12f, -u * 0.94f)
                path.lineTo(-u * 0.055f, -u * 0.90f)
                path.lineTo(0f, -u * 0.97f)
                path.lineTo(u * 0.055f, -u * 0.90f)
                path.lineTo(u * 0.12f, -u * 0.94f)
                path.lineTo(u * 0.12f, -u * 0.85f)
                path.close()
                fillAndStroke(canvas, path, p.jacketTrim)
                fill.color = p.accent
                canvas.drawCircle(0f, -u * 0.91f, u * 0.010f, fill)
            }
            FaceAccessory.FLOWER_CLIP -> {
                val x = headW * 0.88f
                val y = -u * 0.84f
                fill.color = p.accent
                for (i in 0..4) {
                    val a = i * (Math.PI * 2.0 / 5.0)
                    val px = x + kotlin.math.cos(a).toFloat() * u * 0.022f
                    val py = y + kotlin.math.sin(a).toFloat() * u * 0.022f
                    canvas.drawCircle(px, py, u * 0.016f, fill)
                }
                fill.color = p.jacketTrim
                canvas.drawCircle(x, y, u * 0.009f, fill)
                stroke.color = ink
                stroke.strokeWidth = thinInk * 0.7f
                canvas.drawCircle(x, y, u * 0.038f, stroke)
            }
            FaceAccessory.EAR_CUFF -> {
                stroke.color = p.jacketTrim
                stroke.strokeWidth = inkW * 0.9f
                for (side in floatArrayOf(-1f, 1f)) {
                    val ex = side * headW * 0.98f
                    canvas.drawArc(ex - u * 0.025f, -u * 0.68f, ex + u * 0.025f, -u * 0.60f, if (side < 0) 280f else 80f, 210f, false, stroke)
                    fill.color = p.accent
                    canvas.drawCircle(ex + side * u * 0.014f, -u * 0.63f, u * 0.010f, fill)
                }
            }
            FaceAccessory.FACE_PAINT -> {
                stroke.color = p.accent
                stroke.strokeWidth = thinInk * 1.45f
                for (side in floatArrayOf(-1f, 1f)) {
                    val x = side * eyeSpacing * 1.25f + chinShift
                    canvas.drawLine(x, -u * 0.64f, x - side * u * 0.018f, -u * 0.59f, stroke)
                    canvas.drawLine(x - side * u * 0.006f, -u * 0.59f, x + side * u * 0.018f, -u * 0.57f, stroke)
                }
            }
        }
    }

    fun drawClashWeapon(canvas: Canvas, u: Float, sw: Float, weapon: WeaponProp, p: ShonenCharacterPalette, inkW: Float, t: Float) {
        fill.shader = null
        stroke.color = ink
        stroke.strokeWidth = inkW * 0.95f
        val sparkPulse = 0.85f + 0.25f * abs(sin(t * 24f))

        when (weapon) {
            WeaponProp.KATANA, WeaponProp.GREATSWORD, WeaponProp.ENERGY_BLADE -> {
                val bladeW = when (weapon) {
                    WeaponProp.GREATSWORD -> u * 0.068f
                    WeaponProp.ENERGY_BLADE -> u * 0.044f
                    else -> u * 0.032f
                }
                val bladeColor = if (weapon == WeaponProp.ENERGY_BLADE) p.aura else Color.parseColor("#E2E8F0")
                path.reset()
                path.moveTo(-sw * 0.35f, -u * 0.14f)
                path.lineTo(sw + u * 0.28f, -u * 0.56f)
                path.lineTo(sw + u * 0.32f, -u * 0.56f + bladeW)
                path.lineTo(-sw * 0.30f, -u * 0.14f + bladeW)
                path.close()
                fillAndStroke(canvas, path, bladeColor)
                // Bright gleaming steel/energy edge
                stroke.color = Color.WHITE
                stroke.strokeWidth = inkW * 0.65f
                canvas.drawLine(-sw * 0.30f, -u * 0.135f, sw + u * 0.27f, -u * 0.55f, stroke)
            }
            WeaponProp.GAUNTLET -> {
                val gx = sw + u * 0.06f
                val gy = -u * 0.29f
                rect.set(gx - u * 0.09f, gy - u * 0.08f, gx + u * 0.09f, gy + u * 0.08f)
                fill.color = p.accent
                canvas.drawRoundRect(rect, u * 0.035f, u * 0.035f, fill)
                canvas.drawRoundRect(rect, u * 0.035f, u * 0.035f, stroke)
            }
            WeaponProp.SPEAR_STAFF -> {
                stroke.color = Color.parseColor("#3B2416")
                stroke.strokeWidth = inkW * 2.2f
                canvas.drawLine(-sw * 0.9f, -u * 0.05f, sw + u * 0.32f, -u * 0.58f, stroke)
                path.reset()
                path.moveTo(sw + u * 0.24f, -u * 0.55f)
                path.lineTo(sw + u * 0.40f, -u * 0.65f)
                path.lineTo(sw + u * 0.30f, -u * 0.48f)
                path.close()
                stroke.color = ink
                stroke.strokeWidth = inkW * 0.9f
                fillAndStroke(canvas, path, p.accent)
            }
            WeaponProp.TWIN_DAGGER -> {
                for (dy in floatArrayOf(-0.34f, -0.20f)) {
                    path.reset()
                    path.moveTo(sw * 0.4f, u * dy)
                    path.lineTo(sw + u * 0.26f, u * (dy - 0.12f))
                    path.lineTo(sw + u * 0.20f, u * (dy - 0.04f))
                    path.close()
                    fillAndStroke(canvas, path, Color.parseColor("#F1F5F9"))
                }
            }
            WeaponProp.FAN_TALISMAN -> {
                val fx = sw + u * 0.12f
                val fy = -u * 0.34f
                for (i in -1..1) {
                    canvas.save()
                    canvas.translate(fx + i * u * 0.05f, fy - abs(i) * u * 0.04f)
                    canvas.rotate(i * 22f)
                    rect.set(-u * 0.025f, -u * 0.06f, u * 0.025f, u * 0.06f)
                    fill.color = Color.parseColor("#FFF8DC")
                    canvas.drawRect(rect, fill)
                    canvas.drawRect(rect, stroke)
                    canvas.restore()
                }
            }
            WeaponProp.ARC_BOW -> {
                val bx = sw + u * 0.11f
                val by = -u * 0.34f
                stroke.color = p.jacketTrim
                stroke.strokeWidth = inkW * 1.2f
                path.reset()
                path.moveTo(bx, by - u * 0.17f)
                path.quadTo(bx + u * 0.15f, by, bx, by + u * 0.17f)
                canvas.drawPath(path, stroke)
                stroke.color = Color.parseColor("#F1F5F9")
                stroke.strokeWidth = inkW * 0.45f
                canvas.drawLine(bx, by - u * 0.17f, bx + u * 0.02f, by + u * 0.17f, stroke)
                canvas.drawLine(bx - u * 0.03f, by, bx + u * 0.13f, by - u * 0.05f, stroke)
            }
            WeaponProp.CELESTIAL_ORB -> {
                val ox = sw + u * 0.12f
                val oy = -u * 0.32f
                fill.shader = android.graphics.RadialGradient(ox - u * 0.02f, oy - u * 0.02f, u * 0.085f,
                    intArrayOf(Color.WHITE, p.aura, Color.TRANSPARENT), null, android.graphics.Shader.TileMode.CLAMP)
                canvas.drawCircle(ox, oy, u * 0.085f, fill)
                fill.shader = null
                stroke.color = p.jacketTrim
                stroke.strokeWidth = inkW * 0.8f
                canvas.drawCircle(ox, oy, u * 0.068f, stroke)
            }
            WeaponProp.WAR_HAMMER -> {
                stroke.color = Color.parseColor("#805B35")
                stroke.strokeWidth = inkW * 1.8f
                canvas.drawLine(sw * 0.55f, -u * 0.10f, sw + u * 0.16f, -u * 0.48f, stroke)
                rect.set(sw + u * 0.08f, -u * 0.58f, sw + u * 0.25f, -u * 0.40f)
                fill.color = p.jacketTrim
                canvas.drawRoundRect(rect, u * 0.025f, u * 0.025f, fill)
                stroke.color = ink
                stroke.strokeWidth = inkW * 0.9f
                canvas.drawRoundRect(rect, u * 0.025f, u * 0.025f, stroke)
            }
            WeaponProp.CHAIN_SICKLE -> {
                stroke.color = Color.parseColor("#CBD5E1")
                stroke.strokeWidth = inkW * 0.72f
                for (i in 0..4) {
                    val x = sw * 0.45f + i * u * 0.036f
                    val y = -u * (0.18f + i * 0.038f)
                    canvas.drawCircle(x, y, u * 0.012f, stroke)
                }
                stroke.color = p.jacketTrim
                stroke.strokeWidth = inkW * 1.6f
                canvas.drawArc(sw + u * 0.10f, -u * 0.43f, sw + u * 0.27f, -u * 0.23f, 205f, 230f, false, stroke)
            }
            WeaponProp.BOOMERANG -> {
                path.reset()
                path.moveTo(sw * 0.42f, -u * 0.32f)
                path.quadTo(sw + u * 0.08f, -u * 0.55f, sw + u * 0.25f, -u * 0.48f)
                path.lineTo(sw + u * 0.15f, -u * 0.38f)
                path.quadTo(sw + u * 0.02f, -u * 0.40f, sw * 0.46f, -u * 0.20f)
                path.close()
                fillAndStroke(canvas, path, p.aura)
                stroke.color = Color.WHITE
                stroke.strokeWidth = inkW * 0.5f
                canvas.drawLine(sw * 0.48f, -u * 0.30f, sw + u * 0.18f, -u * 0.47f, stroke)
            }
            WeaponProp.RUNIC_WAND -> {
                stroke.color = p.jacketTrim
                stroke.strokeWidth = inkW * 1.25f
                canvas.drawLine(sw * 0.50f, -u * 0.10f, sw + u * 0.13f, -u * 0.52f, stroke)
                fill.color = p.aura
                val cx = sw + u * 0.14f
                val cy = -u * 0.54f
                for (i in 0..3) {
                    val a = i * Math.PI / 2.0
                    canvas.drawCircle(cx + kotlin.math.cos(a).toFloat() * u * 0.024f, cy + kotlin.math.sin(a).toFloat() * u * 0.024f, u * 0.014f, fill)
                }
                fill.color = Color.WHITE
                canvas.drawCircle(cx, cy, u * 0.012f, fill)
            }
        }

        // Crisp 4-point glowing shonen clash impact star!
        val sx = sw + u * 0.18f
        val sy = -u * 0.44f
        val r = u * 0.12f * sparkPulse
        val inner = r * 0.22f
        path.reset()
        path.moveTo(sx, sy - r)
        path.lineTo(sx + inner, sy - inner)
        path.lineTo(sx + r, sy)
        path.lineTo(sx + inner, sy + inner)
        path.lineTo(sx, sy + r)
        path.lineTo(sx - inner, sy + inner)
        path.lineTo(sx - r, sy)
        path.lineTo(sx - inner, sy - inner)
        path.close()
        fill.color = Color.WHITE
        canvas.drawPath(path, fill)
        stroke.color = p.aura
        stroke.strokeWidth = inkW * 0.7f
        canvas.drawPath(path, stroke)
    }

    private fun fillAndStroke(canvas: Canvas, p: Path, color: Int) {
        fill.color = color
        canvas.drawPath(p, fill)
        canvas.drawPath(p, stroke)
    }
}
