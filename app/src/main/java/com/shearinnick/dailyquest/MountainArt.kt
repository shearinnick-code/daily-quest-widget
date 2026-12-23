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

    /** Colors for one time of day. Lists run from top to bottom, or from sunlit to shaded. */
    private class Palette(
        val sky: List<String>,
        val light: String,
        val cloud: String?,
        val hills: String,
        val rock: List<String>,
        val snow: List<String>,
        val grass: List<String>,
        val treeDark: String,
        val treeLight: String,
        val trail: String,
    )

    private val PALETTES = mapOf(
        SkyPhase.SUNRISE to Palette(
            sky = listOf("#4F6FA8", "#9A86B4", "#F0A79A", "#FBD9A0"),
            light = "#FFF0A8", cloud = "#FFD9C4", hills = "#8A86A8",
            rock = listOf("#C49A86", "#9D7A74", "#77606A"),
            snow = listOf("#FFEEDD", "#DCC3CF"),
            grass = listOf("#7A9A48", "#5D7D40"),
            treeDark = "#33633A", treeLight = "#4B8343", trail = "#F0D2A0",
        ),
        SkyPhase.DAY to Palette(
            sky = listOf("#5FB4DC", "#83C9E2", "#AEDDE2", "#D9EDD2"),
            light = "#FFE58A", cloud = "#F8FBEF", hills = "#7FB0B8",
            rock = listOf("#B29A7C", "#927A67", "#725E58"),
            snow = listOf("#FFFDF0", "#CFDFE8"),
            grass = listOf("#6FA83F", "#528A36"),
            treeDark = "#2F6B35", treeLight = "#438A3E", trail = "#E6CF9C",
        ),
        SkyPhase.SUNSET to Palette(
            sky = listOf("#59407C", "#A45382", "#E27A67", "#F6B56C"),
            light = "#FFD267", cloud = "#F3A489", hills = "#8D5480",
            rock = listOf("#BD8078", "#955F6D", "#714B62"),
            snow = listOf("#FFE6CF", "#D3A9B4"),
            grass = listOf("#6F8246", "#56683D"),
            treeDark = "#34533A", treeLight = "#4A6D40", trail = "#E6CF9C",
        ),
        SkyPhase.NIGHT to Palette(
            sky = listOf("#141A3C", "#1E2852", "#2C3A68", "#41507C"),
            light = "#F1ECD2", cloud = null, hills = "#34436C",
            rock = listOf("#66708F", "#515A7C", "#3F4768"),
            snow = listOf("#D5DEF0", "#A5B2D2"),
            grass = listOf("#2F5A4B", "#24483F"),
            treeDark = "#1D4038", treeLight = "#2A5647", trail = "#8F86A0",
        ),
    )

    fun render(widthDp: Float, heightDp: Float, step: Int, summit: Int, phase: SkyPhase): Bitmap {
        val w = (widthDp / DP_PER_PIXEL).roundToInt().coerceIn(32, 80)
        val h = (heightDp / DP_PER_PIXEL).roundToInt().coerceIn(48, 100)
        val small = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Scene(Canvas(small), w, h, summit, phase).draw(step.coerceIn(0, summit))
        // Enlarge without smoothing so the pixels stay crisp.
        return Bitmap.createScaledBitmap(small, w * UPSCALE, h * UPSCALE, false)
    }

    /** The climber up close, with pixels twice the size of the mountain's. */
    fun portrait(widthDp: Float, heightDp: Float, phase: SkyPhase): Bitmap {
        val w = (widthDp / DP_PER_PIXEL / 2).roundToInt().coerceIn(16, 40)
        val h = (heightDp / DP_PER_PIXEL / 2).roundToInt().coerceIn(24, 50)
        val small = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Portrait(Canvas(small), w, h, phase).draw()
        return Bitmap.createScaledBitmap(small, w * UPSCALE * 2, h * UPSCALE * 2, false)
    }

    private class Portrait(canvas: Canvas, w: Int, h: Int, phase: SkyPhase) : Pixels(canvas, w, h, phase) {
        fun draw() {
            sky()
            if (phase == SkyPhase.NIGHT) stars(w / 2)
            val ground = h - 6
            for (x in 0 until w) {
                val height = 9 + (3 * sin(x / 4.0)).roundToInt()
                px(x, ground - height, colors.hills, 1, height)
            }
            px(0, ground, colors.grass[0], w, 6)
            for (i in 0 until w / 2) {
                px((noise(i, 9) * w).toInt(), ground + 1 + (noise(i, 10) * 5).toInt(), colors.grass[1])
            }
            sprite((w - 9) / 2, h - 3 - SPRITE.size)
        }
    }

    private class Scene(
        canvas: Canvas,
        w: Int,
        h: Int,
        private val summit: Int,
        phase: SkyPhase,
    ) : Pixels(canvas, w, h, phase) {
        private val cx = w / 2
        private val top = 13
        private val bottom = h - 7
        private val half = min(w * 0.47f, h * 0.78f)

        fun draw(step: Int) {
            sky()
            lights()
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

        private fun lights() {
            if (phase == SkyPhase.NIGHT) stars(w / 2)
            // The sun rises on the left and sets on the right, half behind the hills.
            val low = phase == SkyPhase.SUNRISE || phase == SkyPhase.SUNSET
            val x = (w * if (phase == SkyPhase.SUNSET) 0.84f else 0.1f).roundToInt()
            val y = if (low) bottom - hillHeight(x + 3) - 5 else 6
            px(x, y, colors.light, 6, 8)
            px(x - 1, y + 1, colors.light, 8, 6)
            colors.cloud?.let { cloud ->
                val left = (w * 0.73f).roundToInt()
                px(left, 10, cloud, 10, 3)
                px(left + 2, 8, cloud, 5, 2)
            }
        }

        private fun hillHeight(x: Int) = 15 + (6 * sin(x / 9.0) + 4 * sin(x / 4.0 + 1)).roundToInt()

        private fun hills() {
            for (x in 0 until w) px(x, bottom - hillHeight(x), colors.hills, 1, hillHeight(x))
        }

        private fun halfWidth(y: Float) = max(1f, (y - top) / (bottom - top) * half)

        private fun mountain() {
            val rock = colors.rock
            val snow = colors.snow
            val grass = colors.grass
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
            val dark = colors.treeDark
            val light = colors.treeLight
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
            val climbed = step.toFloat() / summit
            for (i in 0..150) {
                val t = i / 150f
                val (x, y) = trailAt(t)
                px(x, y, if (t <= climbed) "#FFD75E" else colors.trail)
            }
            for (s in 0..summit) {
                val (x, y) = trailAt(s.toFloat() / summit)
                px(x, y - 1, if (s <= step) "#FFD75E" else "#5A3A2A", 2, 2)
            }
            // Camps sit a third and two thirds of the way up.
            for (s in listOf(summit / 3f, summit * 2 / 3f).map { it.roundToInt() }) {
                val (x, y) = trailAt(s.toFloat() / summit)
                val left = if (x < cx) x + 5 else x - 8
                px(left + 2, y - 4, "#E9A23B")
                px(left + 1, y - 3, "#E9A23B", 3, 1)
                px(left, y - 2, "#CF7A2C", 5, 2)
                px(left + 2, y - 2, "#4A2C1A", 1, 2)
            }
        }

        private fun climber(step: Int) {
            val (x, y) = trailAt(step.toFloat() / summit)
            sprite(x - 4, y - SPRITE.size)
        }
    }

    /** The parts shared by both pictures. */
    private abstract class Pixels(
        private val canvas: Canvas,
        protected val w: Int,
        protected val h: Int,
        protected val phase: SkyPhase,
    ) {
        private val paint = Paint().apply { isAntiAlias = false }
        protected val colors = PALETTES.getValue(phase)

        protected fun px(x: Int, y: Int, color: String, width: Int = 1, height: Int = 1) {
            paint.color = Color.parseColor(color)
            canvas.drawRect(
                x.toFloat(), y.toFloat(), (x + width).toFloat(), (y + height).toFloat(), paint,
            )
        }

        protected fun noise(x: Int, y: Int): Float {
            val n = sin(x * 127.1 + y * 311.7) * 43758.5453
            return (n - floor(n)).toFloat()
        }

        protected fun sky() {
            val bands = colors.sky
            for (y in 0 until h) {
                val v = y * 4f / h
                val band = v.toInt().coerceAtMost(3)
                px(0, y, bands[band], w)
                if (v - band > 0.72f && band < 3) {
                    for (x in (y % 2) until w step 2) px(x, y, bands[band + 1])
                }
            }
        }

        protected fun stars(count: Int) {
            for (i in 0 until count) {
                val x = (noise(i, 1) * w).toInt()
                val y = (noise(i, 2) * h * 0.55f).toInt()
                px(x, y, if (i % 3 == 0) "#F5EDC8" else "#A9B3D6")
            }
        }

        protected fun sprite(left: Int, head: Int) {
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
