package com.shearinnick.dailyquest

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuestLogTest {
    private val monday = LocalDate.of(2026, 12, 21)
    private val walk = DEFAULT_QUESTS.first()

    @Test
    fun `a quest can be completed and undone`() {
        val done = QuestLog().with(walk.id, monday, true)
        assertTrue(done.isDone(walk, monday))
        assertEquals(1, done.stepsThisWeek(monday))
        assertFalse(done.with(walk.id, monday, false).isDone(walk, monday))
    }

    @Test
    fun `quests are open again the next day but progress stays`() {
        val log = QuestLog().with(walk.id, monday, true)
        val tuesday = monday.plusDays(1)
        assertFalse(log.isDone(walk, tuesday))
        assertEquals(1, log.stepsThisWeek(tuesday))
    }

    @Test
    fun `missed days do not remove progress`() {
        val log = QuestLog().with(walk.id, monday, true)
        assertEquals(1, log.stepsThisWeek(monday.plusDays(6)))
    }

    @Test
    fun `the climb restarts on Monday`() {
        val log = QuestLog().with(walk.id, monday.plusDays(6), true)
        val nextMonday = monday.plusDays(7)
        assertEquals(0, log.stepsThisWeek(nextMonday))
        assertEquals(1, log.with(walk.id, nextMonday, true).entries.size)
    }

    @Test
    fun `five full days reach the summit and it is capped there`() {
        var log = QuestLog()
        for (day in 0L..6L) {
            DEFAULT_QUESTS.forEach { log = log.with(it.id, monday.plusDays(day), true) }
        }
        assertEquals(SUMMIT_STEPS, log.stepsThisWeek(monday.plusDays(4)))
        assertEquals(SUMMIT_STEPS, log.stepsThisWeek(monday.plusDays(6)))
    }
}
