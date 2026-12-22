package com.shearinnick.dailyquest

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.time.DayOfWeek
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.questData by preferencesDataStore(name = "quests")
private val ENTRIES = stringSetPreferencesKey("entries")

/** Everything the app remembers. */
data class QuestState(val log: QuestLog = QuestLog(), val plan: QuestPlan = QuestPlan())

/** Saves goals and completed quests on the phone. Nothing leaves the device. */
class QuestStore(context: Context) {
    private val data = context.applicationContext.questData

    val state: Flow<QuestState> = data.data.map { prefs ->
        QuestState(
            log = QuestLog(prefs[ENTRIES].orEmpty()),
            plan = QuestPlan(
                everyDay = goals(prefs, null),
                byDay = DayOfWeek.entries.associateWith { goals(prefs, it) },
            ),
        )
    }

    suspend fun setDone(questId: String, day: LocalDate, done: Boolean) {
        data.edit { prefs ->
            prefs[ENTRIES] = QuestLog(prefs[ENTRIES].orEmpty()).with(questId, day, done).entries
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

    private fun goals(prefs: Preferences, day: DayOfWeek?): Map<String, String> = buildMap {
        DEFAULT_QUESTS.forEach { quest -> prefs[goalKey(day, quest.id)]?.let { put(quest.id, it) } }
    }

    private fun goalKey(day: DayOfWeek?, questId: String) =
        stringPreferencesKey("goal/${day?.name ?: "EVERY_DAY"}/$questId")
}
