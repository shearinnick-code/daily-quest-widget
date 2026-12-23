package com.shearinnick.dailyquest

import java.time.DayOfWeek
import java.time.LocalDate

/** What the user chose for one goal. A blank title or missing skill falls back to a wider choice. */
data class Goal(val title: String = "", val skill: Skill? = null)

/**
 * The user's goals. [everyDay] and [byDay] hold only what the user has chosen, keyed by quest id.
 *
 * A weekday goal wins over the every-day goal, which wins over the built-in one.
 */
data class QuestPlan(
    val everyDay: Map<String, Goal> = emptyMap(),
    val byDay: Map<DayOfWeek, Map<String, Goal>> = emptyMap(),
) {
    /** The quest on days without a weekday goal. */
    fun usual(quest: Quest): Quest = quest.changedBy(everyDay[quest.id])

    fun questsFor(day: LocalDate): List<Quest> =
        DEFAULT_QUESTS.map { usual(it).changedBy(byDay[day.dayOfWeek]?.get(it.id)) }

    private fun Quest.changedBy(goal: Goal?): Quest =
        if (goal == null) this else copy(title = goal.title.ifBlank { title }, skill = goal.skill ?: skill)
}
