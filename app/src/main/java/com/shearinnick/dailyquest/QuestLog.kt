package com.shearinnick.dailyquest

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** One habit the user can complete once a day, and the skill it trains. */
data class Quest(val id: String, val title: String, val skill: Skill)

val DEFAULT_QUESTS = listOf(
    Quest("move", "Walk 10 minutes", Skill.STRENGTH),
    Quest("learn", "Read 5 pages", Skill.INTELLIGENCE),
    Quest("fuel", "Drink water", Skill.CONSTITUTION),
)

/** One finished quest. It keeps its skill, so changing a goal later doesn't rewrite the past. */
data class Entry(val day: LocalDate, val questId: String, val skill: Skill) {
    val week: LocalDate get() = QuestLog.weekStart(day)

    override fun toString() = "$day/$questId/${skill.name}"

    companion object {
        /** Reads "date/questId/SKILL". Versions before 0.4 saved no skill, so those use the default. */
        fun parse(text: String): Entry {
            val parts = text.split('/')
            val skill = Skill.named(parts.getOrNull(2))
                ?: DEFAULT_QUESTS.find { it.id == parts[1] }?.skill
                ?: Skill.STRENGTH
            return Entry(LocalDate.parse(parts[0]), parts[1], skill)
        }
    }
}

/**
 * The quests completed so far.
 *
 * Nothing needs resetting: a new day or a new week simply has no entries yet.
 */
data class QuestLog(val entries: Set<Entry> = emptySet()) {

    fun isDone(quest: Quest, day: LocalDate): Boolean =
        entries.any { it.day == day && it.questId == quest.id }

    /** Records or removes a completion. */
    fun with(quest: Quest, day: LocalDate, done: Boolean): QuestLog {
        val others = entries.filterNot { it.day == day && it.questId == quest.id }.toSet()
        return QuestLog(if (done) others + Entry(day, quest.id, quest.skill) else others)
    }

    /** Quests completed since Monday. */
    fun thisWeek(day: LocalDate): List<Entry> =
        entries.filter { it.week == weekStart(day) && !it.day.isAfter(day) }

    companion object {
        fun weekStart(day: LocalDate): LocalDate =
            day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }
}
