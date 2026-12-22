package com.shearinnick.dailyquest

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.time.DayOfWeek
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.questData by preferencesDataStore(name = "quests")
private val ENTRIES = stringSetPreferencesKey("entries")
private val SUMMIT = intPreferencesKey("summit_steps")
private val WEEKS_WON = stringSetPreferencesKey("weeks_won")

/** Saves goals and completed quests on the phone. Nothing leaves the device. */
class QuestStore(context: Context) {
    private val data = context.applicationContext.questData

    val state: Flow<QuestState> = data.data.map { read(it) }

    suspend fun setDone(questId: String, day: LocalDate, done: Boolean) {
        data.edit { prefs -> write(prefs, read(prefs).withDone(questId, day, done)) }
    }

    /** Moves the summit [by] this many steps, up or down. */
    suspend fun moveSummit(by: Int, day: LocalDate) {
        data.edit { prefs ->
            val state = read(prefs)
            write(prefs, state.withSummit(state.summitSteps + by, day))
        }
    }

    /** Saves goals for one weekday, or for every day when [day] is null. Blank goals are cleared. */
    suspend fun setGoals(day: DayOfWeek?, goals: Map<String, String>) {
        data.edit { prefs ->
            goals.forEach { (questId, title) ->
                val clean = title.trim()
                if (clean.isEmpty()) prefs.remove(goalKey(day, questId)) else prefs[goalKey(day, questId)] = clean
            }
        }
    }

    private fun read(prefs: Preferences) = QuestState(
        log = QuestLog(prefs[ENTRIES].orEmpty()),
        plan = QuestPlan(
            everyDay = goals(prefs, null),
            byDay = DayOfWeek.entries.associateWith { goals(prefs, it) },
        ),
        summitSteps = prefs[SUMMIT] ?: DEFAULT_SUMMIT_STEPS,
        weeksWon = prefs[WEEKS_WON].orEmpty().map(LocalDate::parse).toSet(),
    )

    /** Saves the climb. Goals are saved separately by [setGoals]. */
    private fun write(prefs: MutablePreferences, state: QuestState) {
        prefs[ENTRIES] = state.log.entries
        prefs[SUMMIT] = state.summitSteps
        prefs[WEEKS_WON] = state.weeksWon.map { it.toString() }.toSet()
    }

    private fun goals(prefs: Preferences, day: DayOfWeek?): Map<String, String> = buildMap {
        DEFAULT_QUESTS.forEach { quest -> prefs[goalKey(day, quest.id)]?.let { put(quest.id, it) } }
    }

    private fun goalKey(day: DayOfWeek?, questId: String) =
        stringPreferencesKey("goal/${day?.name ?: "EVERY_DAY"}/$questId")
}
