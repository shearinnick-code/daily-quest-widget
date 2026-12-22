package com.shearinnick.dailyquest

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** One habit the user can complete once a day. */
data class Quest(val id: String, val title: String)

val DEFAULT_QUESTS = listOf(
    Quest("move", "Walk 10 minutes"),
    Quest("learn", "Read 5 pages"),
    Quest("fuel", "Drink water"),
)

/** Steps needed to reach the top, out of 21 possible quests a week. */
const val SUMMIT_STEPS = 15

/**
 * The quests completed so far. Each entry is "date/questId".
 *
 * Nothing needs resetting: a new day or a new week simply has no entries yet.
 */
data class QuestLog(val entries: Set<String> = emptySet()) {

    fun isDone(quest: Quest, day: LocalDate): Boolean = key(day, quest.id) in entries

    /** Records or removes a completion, and drops entries from before the current week. */
    fun with(questId: String, day: LocalDate, done: Boolean): QuestLog {
        val monday = weekStart(day)
        val current = entries.filterTo(mutableSetOf()) { entry ->
            !LocalDate.parse(entry.substringBefore('/')).isBefore(monday)
        }
        if (done) current += key(day, questId) else current -= key(day, questId)
        return QuestLog(current)
    }

    /** Quests completed since Monday, capped at the summit. */
    fun stepsThisWeek(day: LocalDate): Int {
        val monday = weekStart(day)
        val count = entries.count { entry ->
            val date = LocalDate.parse(entry.substringBefore('/'))
            !date.isBefore(monday) && !date.isAfter(day)
        }
        return count.coerceAtMost(SUMMIT_STEPS)
    }

    companion object {
        fun weekStart(day: LocalDate): LocalDate =
            day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

        private fun key(day: LocalDate, questId: String) = "$day/$questId"
    }
}
