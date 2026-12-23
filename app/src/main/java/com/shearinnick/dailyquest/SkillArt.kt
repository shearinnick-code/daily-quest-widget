package com.shearinnick.dailyquest

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint

/** Pixel art for the quest list and character sheet. Ported from docs/sketches/widget-sketch.html. */
object SkillArt {
    private const val UPSCALE = 6

    private class Icon(val color: String, vararg val rows: String)

    /** '#' is the skill's color, 'w' is white and 'd' is dark brown. */
    private val ICONS = mapOf(
        Skill.STRENGTH to
            Icon("#C8402F", ".....##", "....###", "d..###.", ".d###..", "..d#...", ".d.d...", "d......"),
        Skill.DEXTERITY to
            Icon("#4B8A3C", ".####..", ".####..", ".####..", ".#####.", ".######", "#######", "ddddddd"),
        Skill.CONSTITUTION to
            Icon("#C0506A", ".##.##.", "#######", "#######", "#######", ".#####.", "..###..", "...#..."),
        Skill.INTELLIGENCE to
            Icon("#3F6FB0", "##...##", "###.###", "#ww#ww#", "#ww#ww#", "#ww#ww#", "###d###", "..ddd.."),
        Skill.WISDOM to
            Icon("#8A5FB5", ".......", "..###..", ".#www#.", "#wwdww#", ".#www#.", "..###..", "......."),
        Skill.CHARISMA to
            Icon("#C98A1E", ".#####.", "#######", "#w#w#w#", "#######", ".#####.", "..#....", ".#....."),
    )

    fun icon(skill: Skill): Bitmap {
        val icon = ICONS.getValue(skill)
        return draw(9, 9) { canvas, paint ->
            icon.rows.forEachIndexed { y, row ->
                row.forEachIndexed { x, letter ->
                    if (letter != '.') {
                        paint.color = Color.parseColor(
                            when (letter) {
                                'w' -> "#F8F3DF"
                                'd' -> "#5A3A2A"
                                else -> icon.color
                            },
                        )
                        canvas.drawRect(x + 1f, y + 1f, x + 2f, y + 2f, paint)
                    }
                }
            }
        }
    }

    fun emptyBox(ink: Int): Bitmap = draw(12, 12) { canvas, paint ->
        paint.color = ink
        canvas.drawRect(0f, 0f, 12f, 1f, paint)
        canvas.drawRect(0f, 11f, 12f, 12f, paint)
        canvas.drawRect(0f, 0f, 1f, 12f, paint)
        canvas.drawRect(11f, 0f, 12f, 12f, paint)
    }

    fun checkedBox(fill: Int, tick: Int): Bitmap = draw(12, 12) { canvas, paint ->
        paint.color = fill
        canvas.drawRect(0f, 0f, 12f, 12f, paint)
        paint.color = tick
        // Two pixels tall at each step: down to the corner of the tick, then up.
        listOf(5, 6, 7, 6, 5, 4, 3).forEachIndexed { i, y ->
            canvas.drawRect(i + 2f, y.toFloat(), i + 3f, y + 2f, paint)
        }
    }

    /** One block for each quest a point needs. Finished ones are solid and the rest are outlines. */
    fun blocks(quests: Int, color: Int): Bitmap = draw(QUESTS_PER_POINT * 11 - 1, 8) { canvas, paint ->
        paint.color = color
        for (i in 0 until QUESTS_PER_POINT) {
            val left = i * 11f
            if (i < quests) {
                canvas.drawRect(left, 1f, left + 10, 7f, paint)
            } else {
                canvas.drawRect(left, 1f, left + 10, 2f, paint)
                canvas.drawRect(left, 6f, left + 10, 7f, paint)
                canvas.drawRect(left, 1f, left + 1, 7f, paint)
                canvas.drawRect(left + 9, 1f, left + 10, 7f, paint)
            }
        }
    }

    private fun draw(w: Int, h: Int, paint: (Canvas, Paint) -> Unit): Bitmap {
        val small = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        paint(Canvas(small), Paint().apply { isAntiAlias = false })
        return Bitmap.createScaledBitmap(small, w * UPSCALE, h * UPSCALE, false)
    }
}
