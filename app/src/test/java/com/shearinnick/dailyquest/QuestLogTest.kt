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
        val done = QuestLog().with(walk, monday, true)
        assertTrue(done.isDone(walk, monday))
        assertEquals(1, done.thisWeek(monday).size)
        assertFalse(done.with(walk, monday, false).isDone(walk, monday))
    }

    @Test
    fun `quests are open again the next day but progress stays`() {
        val log = QuestLog().with(walk, monday, true)
        val tuesday = monday.plusDays(1)
        assertFalse(log.isDone(walk, tuesday))
        assertEquals(1, log.thisWeek(tuesday).size)
    }

    @Test
    fun `missed days do not remove progress`() {
        val log = QuestLog().with(walk, monday, true)
        assertEquals(1, log.thisWeek(monday.plusDays(6)).size)
    }

    @Test
    fun `the climb restarts on Monday`() {
        val log = QuestLog().with(walk, monday.plusDays(6), true)
        val nextMonday = monday.plusDays(7)
        assertEquals(0, log.thisWeek(nextMonday).size)
        assertEquals(1, log.with(walk, nextMonday, true).thisWeek(nextMonday).size)
    }

    @Test
    fun `entries survive saving, and older ones get their default skill`() {
        val entry = Entry(monday, "move", Skill.CHARISMA)
        assertEquals(entry, Entry.parse(entry.toString()))
        assertEquals(Entry(monday, "learn", Skill.INTELLIGENCE), Entry.parse("2026-12-21/learn"))
    }
}
