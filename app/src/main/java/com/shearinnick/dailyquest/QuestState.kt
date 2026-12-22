package com.shearinnick.dailyquest

import java.time.LocalDate

const val DEFAULT_SUMMIT_STEPS = 15

/** The summit can be as near as one full day or as far as every quest in the week. */
val SUMMIT_RANGE = 3..21

/** Everything the app remembers. [weeksWon] holds the Monday of each week that reached the summit. */
data class QuestState(
    val log: QuestLog = QuestLog(),
    val plan: QuestPlan = QuestPlan(),
    val summitSteps: Int = DEFAULT_SUMMIT_STEPS,
    val weeksWon: Set<LocalDate> = emptySet(),
) {
    /** One level for each week won. Everyone starts at level 1. */
    val level: Int get() = 1 + weeksWon.size

    fun steps(day: LocalDate): Int = log.stepsThisWeek(day).coerceAtMost(summitSteps)

    fun atSummit(day: LocalDate): Boolean = steps(day) >= summitSteps

    fun withDone(questId: String, day: LocalDate, done: Boolean): QuestState =
        copy(log = log.with(questId, day, done)).scored(day)

    fun withSummit(steps: Int, day: LocalDate): QuestState =
        copy(summitSteps = steps.coerceIn(SUMMIT_RANGE)).scored(day)

    /** Adds or removes the level for the current week only. Levels from past weeks are never lost. */
    private fun scored(day: LocalDate): QuestState {
        val week = QuestLog.weekStart(day)
        return copy(weeksWon = if (atSummit(day)) weeksWon + week else weeksWon - week)
    }
}
