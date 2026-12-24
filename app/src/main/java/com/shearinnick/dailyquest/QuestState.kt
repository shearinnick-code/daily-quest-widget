package com.shearinnick.dailyquest

import java.time.LocalDate

const val DEFAULT_SUMMIT_STEPS = 15

/** The summit can be as near as one full day or as far as every quest in the week. */
val SUMMIT_RANGE = 3..21

/** The longest name that fits beside the level on the widget. */
const val MAX_NAME_LENGTH = 16

/** Tidies a typed name so it fits on one line. */
fun cleanName(typed: String): String =
    typed.trim().replace(Regex("\\s+"), " ").take(MAX_NAME_LENGTH).trim()

/**
 * Everything the app remembers.
 *
 * [weeksWon] holds the Monday of each week that reached the summit. [pastSkills] holds skill
 * progress from finished weeks. This week's part is worked out from [log], so it can be undone.
 * [name] is empty until the user types one.
 */
data class QuestState(
    val log: QuestLog = QuestLog(),
    val plan: QuestPlan = QuestPlan(),
    val summitSteps: Int = DEFAULT_SUMMIT_STEPS,
    val weeksWon: Set<LocalDate> = emptySet(),
    val pastSkills: Map<Skill, SkillScore> = emptyMap(),
    val name: String = "",
) {
    /** One level for each week won. Everyone starts at level 1. */
    val level: Int get() = 1 + weeksWon.size

    fun steps(day: LocalDate): Int = log.thisWeek(day).size.coerceAtMost(summitSteps)

    fun atSummit(day: LocalDate): Boolean = steps(day) >= summitSteps

    /** Every skill, including this week's quests and the points from this week's level. */
    fun skills(day: LocalDate): Map<Skill, SkillScore> =
        addWeek(settled(day).pastSkills, log.thisWeek(day), won = atSummit(day))

    fun withDone(questId: String, day: LocalDate, done: Boolean): QuestState {
        val quest = plan.questsFor(day).find { it.id == questId } ?: return this
        val current = settled(day)
        return current.copy(log = current.log.with(quest, day, done)).scored(day)
    }

    fun withSummit(steps: Int, day: LocalDate): QuestState =
        settled(day).copy(summitSteps = steps.coerceIn(SUMMIT_RANGE)).scored(day)

    /** Moves finished weeks out of the log and into [pastSkills]. */
    private fun settled(day: LocalDate): QuestState {
        val (past, open) = log.entries.partition { it.week.isBefore(QuestLog.weekStart(day)) }
        var skills = pastSkills
        for ((week, entries) in past.groupBy { it.week }.toSortedMap()) {
            skills = addWeek(skills, entries, won = week in weeksWon)
        }
        return copy(log = QuestLog(open.toSet()), pastSkills = skills)
    }

    private fun addWeek(before: Map<Skill, SkillScore>, entries: List<Entry>, won: Boolean) =
        Skill.entries.associateWith { skill ->
            val score = (before[skill] ?: SkillScore()).plusQuests(entries.count { it.skill == skill })
            if (won) score.leveledUp() else score
        }

    /** Adds or removes the level for the current week only. Levels from past weeks are never lost. */
    private fun scored(day: LocalDate): QuestState {
        val week = QuestLog.weekStart(day)
        return copy(weeksWon = if (atSummit(day)) weeksWon + week else weeksWon - week)
    }
}
