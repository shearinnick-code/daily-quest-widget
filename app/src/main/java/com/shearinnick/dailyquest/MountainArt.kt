package com.shearinnick.dailyquest

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** Draws the mountain scene as pixel art. Ported from docs/sketches/widget-sketch.html. */
object MountainArt {
    private const val DP_PER_PIXEL = 3f
    private const val UPSCALE = 6

    /** The climber. Edit the letters to change the sprite; colors are in [SPRITE_COLORS]. */
    private val SPRITE = listOf(
        "...ooo...",
        "..ooooo..",
        ".ooooooo.",
        "..hsssh..",
        "..hkskh..",
        "..yyyyy..",
        "...yyy...",
        ".bjjjjj..",
        ".bjjjjjs.",
        ".bjjjjj..",
        "..ppppp..",
        "..pp.pp..",
        "..nn.nn..",
    )

    /** Hat, hair, skin, eyes, beard, backpack, jacket, pants and boots. */
    private val SPRITE_COLORS = mapOf(
        'o' to "#F07F1E", 'h' to "#F3D57A", 's' to "#C89B68", 'k' to "#2B1A18", 'y' to "#E6C05C",
        'b' to "#8A5427", 'j' to "#71802F", 'p' to "#17171C", 'n' to "#CDA064",
    )

    fun render(widthDp: Float, heightDp: Float, step: Int, night: Boolean): Bitmap {
        val w = (widthDp / DP_PER_PIXEL).roundToInt().coerceIn(32, 80)
        val h = (heightDp / DP_PER_PIXEL).roundToInt().coerceIn(48, 100)
        val small = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Scene(Canvas(small), w, h, night).draw(step.coerceIn(0, SUMMIT_STEPS))
        // Enlarge without smoothing so the pixels stay crisp.
        return Bitmap.createScaledBitmap(small, w * UPSCALE, h * UPSCALE, false)
    }

    private class Scene(
        private val canvas: Canvas,
        private val w: Int,
        private val h: Int,
        private val night: Boolean,
    ) {
        private val paint = Paint().apply { isAntiAlias = false }
        private val cx = w / 2
        private val top = 13
        private val bottom = h - 7
        private val half = min(w * 0.47f, h * 0.78f)

        fun draw(step: Int) {
            sky()
            hills()
            mountain()
            listOf(0.05f, 0.16f, 0.86f, 0.96f).forEachIndexed { i, f ->
                tree((w * f).roundToInt(), bottom + 2 + (i % 2) * 2)
            }
            trail(step)
            px(cx + 6, top - 9, "#5A3A2A", 1, 19)
            px(cx + 7, top - 9, "#C8402F", 5, 2)
            px(cx + 7, top - 7, "#C8402F", 3, 1)
            climber(step)
        }

        private fun px(x: Int, y: Int, color: String, width: Int = 1, height: Int = 1) {
            paint.color = Color.parseColor(color)
            canvas.drawRect(
                x.toFloat(), y.toFloat(), (x + width).toFloat(), (y + height).toFloat(), paint,
            )
        }

        private fun noise(x: Int, y: Int): Float {
            val n = sin(x * 127.1 + y * 311.7) * 43758.5453
            return (n - floor(n)).toFloat()
        }

        private fun sky() {
            val bands = if (night) {
                listOf("#141A3C", "#1E2852", "#2C3A68", "#41507C")
            } else {
                listOf("#5FB4DC", "#83C9E2", "#AEDDE2", "#D9EDD2")
            }
            for (y in 0 until h) {
                val v = y * 4f / h
                val band = v.toInt().coerceAtMost(3)
                px(0, y, bands[band], w)
                if (v - band > 0.72f && band < 3) {
                    for (x in (y % 2) until w step 2) px(x, y, bands[band + 1])
                }
            }
            if (night) {
                for (i in 0 until w / 4) {
                    px((noise(i, 1) * w).toInt(), (noise(i, 2) * h * 0.5f).toInt(), "#F5EDC8")
                }
            }
            val light = if (night) "#F1ECD2" else "#FFE58A"
            val x = (w * 0.14f).roundToInt()
            px(x, 6, light, 6, 8)
            px(x - 1, 7, light, 8, 6)
            if (!night) {
                val cloud = (w * 0.73f).roundToInt()
                px(cloud, 10, "#F8FBEF", 10, 3)
                px(cloud + 2, 8, "#F8FBEF", 5, 2)
            }
        }

        private fun hills() {
            for (x in 0 until w) {
                val height = 15 + (6 * sin(x / 9.0) + 4 * sin(x / 4.0 + 1)).roundToInt()
                px(x, bottom - height, if (night) "#34436C" else "#7FB0B8", 1, height)
            }
        }

        private fun halfWidth(y: Float) = max(1f, (y - top) / (bottom - top) * half)

        private fun mountain() {
            val rock = if (night) {
                listOf("#66708F", "#515A7C", "#3F4768")
            } else {
                listOf("#B29A7C", "#927A67", "#725E58")
            }
            val snow = if (night) listOf("#D5DEF0", "#A5B2D2") else listOf("#FFFDF0", "#CFDFE8")
            val grass = if (night) listOf("#2F5A4B", "#24483F") else listOf("#6FA83F", "#528A36")
            for (y in top until bottom) {
                val edge = (halfWidth(y.toFloat()) + (noise(y, 7) - 0.5f) * 2.4f).roundToInt()
                val p = (y - top).toFloat() / (bottom - top)
                for (x in cx - edge..cx + edge) {
                    val side = if (x < cx + (sin(y / 3.0) * 2).roundToInt()) 0 else 1
                    val rough = noise(x / 2, y / 2) > 0.82f
                    val color = when {
                        p > 0.74f + noise(x, 5) * 0.12f -> grass[side]
                        p < 0.24f + noise(x, 3) * 0.1f -> snow[side]
                        else -> rock[if (rough) side + 1 else side]
                    }
                    px(x, y, color)
                }
            }
            px(0, bottom, grass[0], w, h - bottom)
            for (i in 0 until (w * 0.6f).toInt()) {
                px((noise(i, 9) * w).toInt(), bottom + 1 + (noise(i, 10) * 6).toInt(), grass[1])
            }
        }

        private fun tree(x: Int, y: Int) {
            val dark = if (night) "#1D4038" else "#2F6B35"
            val light = if (night) "#2A5647" else "#438A3E"
            px(x, y - 8, light)
            px(x - 1, y - 7, light, 3, 2)
            px(x - 2, y - 5, dark, 5, 2)
            px(x - 3, y - 3, dark, 7, 2)
            px(x - 2, y - 5, light, 2, 1)
            px(x, y - 1, "#6B4025", 1, 2)
        }

        /** Where the trail is after climbing [t] of the way up, from 0 to 1. */
        private fun trailAt(t: Float): Pair<Int, Int> {
            val y = bottom - t * (bottom - top)
            val phase = (t * 1.75f + 0.25f) % 1f
            val swing = 2 * abs(2 * phase - 1) - 1
            return (cx + swing * halfWidth(y) * 0.58f).roundToInt() to y.roundToInt()
        }

        private fun trail(step: Int) {
            val climbed = step.toFloat() / SUMMIT_STEPS
            for (i in 0..150) {
                val t = i / 150f
                val (x, y) = trailAt(t)
                px(x, y, if (t <= climbed) "#FFD75E" else if (night) "#8F86A0" else "#E6CF9C")
            }
            for (s in 0..SUMMIT_STEPS) {
                val (x, y) = trailAt(s.toFloat() / SUMMIT_STEPS)
                px(x, y - 1, if (s <= step) "#FFD75E" else "#5A3A2A", 2, 2)
            }
            for (s in listOf(5, 10)) {
                val (x, y) = trailAt(s.toFloat() / SUMMIT_STEPS)
                val left = if (x < cx) x + 5 else x - 8
                px(left + 2, y - 4, "#E9A23B")
                px(left + 1, y - 3, "#E9A23B", 3, 1)
                px(left, y - 2, "#CF7A2C", 5, 2)
                px(left + 2, y - 2, "#4A2C1A", 1, 2)
            }
        }

        private fun climber(step: Int) {
            val (x, y) = trailAt(step.toFloat() / SUMMIT_STEPS)
            val left = x - 4
            val head = y - SPRITE.size
            // A dark outline first, then the sprite on top.
            forEachSpritePixel { col, row, _ ->
                px(left + col - 1, head + row, "#2B1A18", 3, 1)
                px(left + col, head + row - 1, "#2B1A18", 1, 3)
            }
            forEachSpritePixel { col, row, letter ->
                px(left + col, head + row, SPRITE_COLORS.getValue(letter))
            }
        }

        private inline fun forEachSpritePixel(block: (Int, Int, Char) -> Unit) {
            SPRITE.forEachIndexed { row, line ->
                line.forEachIndexed { col, letter -> if (letter != '.') block(col, row, letter) }
            }
        }
    }
}
