package com.shearinnick.dailyquest

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class SkillTest {
    private val monday = LocalDate.of(2026, 12, 21)

    /** Finishes every quest on each of the [days], counted from the first Monday. */
    private fun QuestState.finish(days: IntRange): QuestState = days.fold(this) { state, day ->
        DEFAULT_QUESTS.fold(state) { s, quest -> s.withDone(quest.id, monday.plusDays(day.toLong()), true) }
    }

    private fun plan(move: Skill, learn: Skill, fuel: Skill) = QuestPlan(
        everyDay = mapOf("move" to Goal(skill = move), "learn" to Goal(skill = learn), "fuel" to Goal(skill = fuel)),
    )

    private fun QuestState.skill(skill: Skill, day: Int) = skills(monday.plusDays(day.toLong())).getValue(skill)

    @Test
    fun `five quests wait for the level-up before they become a point`() {
        val nearly = QuestState(summitSteps = 18).finish(0..4)
        assertEquals(SkillScore(points = 0, quests = 5), nearly.skill(Skill.STRENGTH, 4))
        assertEquals(1, nearly.skill(Skill.STRENGTH, 4).ready)
        assertEquals(SkillScore(points = 1, quests = 1), nearly.finish(5..5).skill(Skill.STRENGTH, 5))
    }

    @Test
    fun `two goals on one skill give two points`() {
        val state = QuestState(plan = plan(Skill.WISDOM, Skill.WISDOM, Skill.CHARISMA)).finish(0..4)
        assertEquals(2, state.skill(Skill.WISDOM, 4).points)
        assertEquals(1, state.skill(Skill.CHARISMA, 4).points)
        assertEquals(1, state.skill(Skill.STRENGTH, 4).value)
    }

    @Test
    fun `undoing the summit step takes back the points`() {
        val state = QuestState().finish(0..4).withDone("move", monday.plusDays(4), false)
        assertEquals(SkillScore(points = 0, quests = 4), state.skill(Skill.STRENGTH, 4))
        assertEquals(SkillScore(points = 0, quests = 5), state.skill(Skill.INTELLIGENCE, 4))
    }

    @Test
    fun `quests from a week without a summit carry over`() {
        val state = QuestState().finish(0..2)
        assertEquals(SkillScore(points = 0, quests = 3), state.skill(Skill.STRENGTH, 7))
        assertEquals(SkillScore(points = 1, quests = 3), state.finish(7..11).skill(Skill.STRENGTH, 11))
    }

    @Test
    fun `points from a won week are kept, even weeks later`() {
        val state = QuestState().finish(0..6)
        assertEquals(SkillScore(points = 1, quests = 2), state.skill(Skill.STRENGTH, 6))
        assertEquals(SkillScore(points = 1, quests = 2), state.skill(Skill.STRENGTH, 30))
        assertEquals(SkillScore(points = 1, quests = 3), state.finish(30..30).skill(Skill.STRENGTH, 30))
    }

    @Test
    fun `changing a goal's skill does not move quests already finished`() {
        val state = QuestState().finish(0..0).copy(plan = plan(Skill.CHARISMA, Skill.WISDOM, Skill.WISDOM))
        assertEquals(1, state.skill(Skill.STRENGTH, 0).quests)
        assertEquals(0, state.skill(Skill.CHARISMA, 0).quests)
        assertEquals(0, state.withDone("move", monday, false).skill(Skill.STRENGTH, 0).quests)
    }
}
