package com.shearinnick.dailyquest

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuestStateTest {
    private val monday = LocalDate.of(2026, 12, 21)

    private fun QuestState.fullDays(count: Int, from: LocalDate = monday): QuestState {
        var state = this
        for (day in 0L until count) {
            DEFAULT_QUESTS.forEach { state = state.withDone(it.id, from.plusDays(day), true) }
        }
        return state
    }

    @Test
    fun `five full days reach the default summit and steps stop there`() {
        val state = QuestState().fullDays(5)
        assertTrue(state.atSummit(monday.plusDays(4)))
        assertEquals(DEFAULT_SUMMIT_STEPS, state.fullDays(7).steps(monday.plusDays(6)))
    }

    @Test
    fun `a week adds only one level`() {
        assertEquals(1, QuestState().fullDays(4).level)
        assertEquals(2, QuestState().fullDays(5).level)
        assertEquals(2, QuestState().fullDays(7).level)
    }

    @Test
    fun `undoing the last step takes back this week's level`() {
        val state = QuestState().fullDays(5)
        assertEquals(1, state.withDone("move", monday.plusDays(4), false).level)
    }

    @Test
    fun `levels from past weeks are kept`() {
        val nextMonday = monday.plusDays(7)
        val state = QuestState().fullDays(5).withDone("move", nextMonday, true)
        assertEquals(1, state.steps(nextMonday))
        assertEquals(2, state.level)
        assertEquals(2, state.withSummit(21, nextMonday).level)
        assertEquals(3, state.fullDays(5, from = nextMonday).level)
    }

    @Test
    fun `moving the summit rescores this week`() {
        val state = QuestState().fullDays(2)
        val lowered = state.withSummit(6, monday.plusDays(1))
        assertTrue(lowered.atSummit(monday.plusDays(1)))
        assertEquals(2, lowered.level)
        assertEquals(1, lowered.withSummit(7, monday.plusDays(1)).level)
    }

    @Test
    fun `the summit stays between 3 and 21`() {
        assertEquals(3, QuestState().withSummit(0, monday).summitSteps)
        assertEquals(21, QuestState().withSummit(50, monday).summitSteps)
        assertFalse(QuestState().withSummit(0, monday).atSummit(monday))
    }

    @Test
    fun namesAreTidiedToFitTheWidget() {
        assertEquals("Robin Hill", cleanName("  Robin \n Hill "))
        assertEquals("", cleanName("   "))
        assertEquals("Bartholomew the", cleanName("Bartholomew the Bold"))
    }
}
