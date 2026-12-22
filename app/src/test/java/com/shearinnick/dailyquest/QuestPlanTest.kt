package com.shearinnick.dailyquest

import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class QuestPlanTest {
    private val monday = LocalDate.of(2026, 12, 21)

    private fun titles(plan: QuestPlan, day: LocalDate) = plan.questsFor(day).map { it.title }

    @Test
    fun `built-in goals are used until the user sets their own`() {
        assertEquals(DEFAULT_QUESTS, QuestPlan().questsFor(monday))
    }

    @Test
    fun `a weekday goal applies only to that day`() {
        val plan = QuestPlan(
            everyDay = mapOf("move" to "Stretch"),
            byDay = mapOf(DayOfWeek.MONDAY to mapOf("move" to "Run 2 miles")),
        )
        assertEquals("Run 2 miles", titles(plan, monday).first())
        assertEquals("Stretch", titles(plan, monday.plusDays(1)).first())
    }

    @Test
    fun `a blank weekday goal falls back to the every-day goal`() {
        val plan = QuestPlan(
            everyDay = mapOf("move" to "Stretch"),
            byDay = mapOf(DayOfWeek.MONDAY to mapOf("move" to " ")),
        )
        assertEquals("Stretch", titles(plan, monday).first())
    }

    @Test
    fun `changing a goal keeps its completion`() {
        val log = QuestLog().with("move", monday, true)
        val renamed = QuestPlan(everyDay = mapOf("move" to "Stretch")).questsFor(monday).first()
        assertEquals(true, log.isDone(renamed, monday))
    }
}
