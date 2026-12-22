package com.shearinnick.dailyquest

import java.time.DayOfWeek
import java.time.LocalDate

/**
 * The user's goals. [everyDay] and [byDay] hold only what the user has typed, keyed by quest id.
 *
 * A weekday goal wins over the every-day goal, which wins over the built-in one.
 */
data class QuestPlan(
    val everyDay: Map<String, String> = emptyMap(),
    val byDay: Map<DayOfWeek, Map<String, String>> = emptyMap(),
) {
    fun everyDayTitle(quest: Quest): String = everyDay[quest.id].orEmpty().ifBlank { quest.title }

    fun questsFor(day: LocalDate): List<Quest> = DEFAULT_QUESTS.map { quest ->
        val special = byDay[day.dayOfWeek]?.get(quest.id).orEmpty()
        quest.copy(title = special.ifBlank { everyDayTitle(quest) })
    }
}
