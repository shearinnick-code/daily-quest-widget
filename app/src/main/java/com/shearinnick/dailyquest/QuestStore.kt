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
private val NAME = stringPreferencesKey("climber_name")
private val WEEKS_WON = stringSetPreferencesKey("weeks_won")

/** Saves goals and completed quests on the phone. The app sends nothing itself, but Android's own backup may include them. */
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

    /** Saves the climber's name. An empty name goes back to the default. */
    suspend fun setName(typed: String) {
        val name = cleanName(typed)
        data.edit { prefs -> if (name.isEmpty()) prefs.remove(NAME) else prefs[NAME] = name }
    }

    /** Saves goals for one weekday, or for every day when [day] is null. Empty choices are cleared. */
    suspend fun setGoals(day: DayOfWeek?, goals: Map<String, Goal>) {
        data.edit { prefs ->
            goals.forEach { (questId, goal) ->
                val title = goal.title.trim()
                if (title.isEmpty()) prefs.remove(goalKey(day, questId)) else prefs[goalKey(day, questId)] = title
                val skill = goal.skill
                if (skill == null) prefs.remove(skillKey(day, questId)) else prefs[skillKey(day, questId)] = skill.name
            }
        }
    }

    private fun read(prefs: Preferences) = QuestState(
        log = QuestLog(prefs[ENTRIES].orEmpty().map { Entry.parse(it) }.toSet()),
        plan = QuestPlan(
            everyDay = goals(prefs, null),
            byDay = DayOfWeek.entries.associateWith { goals(prefs, it) },
        ),
        summitSteps = prefs[SUMMIT] ?: DEFAULT_SUMMIT_STEPS,
        weeksWon = prefs[WEEKS_WON].orEmpty().map(LocalDate::parse).toSet(),
        pastSkills = Skill.entries.associateWith { skill ->
            SkillScore(prefs[pointsKey(skill)] ?: 0, prefs[questsKey(skill)] ?: 0)
        },
        name = prefs[NAME].orEmpty(),
    )

    /** Saves the climb. Goals and the name are saved separately by [setGoals] and [setName]. */
    private fun write(prefs: MutablePreferences, state: QuestState) {
        prefs[ENTRIES] = state.log.entries.map { it.toString() }.toSet()
        prefs[SUMMIT] = state.summitSteps
        prefs[WEEKS_WON] = state.weeksWon.map { it.toString() }.toSet()
        state.pastSkills.forEach { (skill, score) ->
            prefs[pointsKey(skill)] = score.points
            prefs[questsKey(skill)] = score.quests
        }
    }

    private fun goals(prefs: Preferences, day: DayOfWeek?): Map<String, Goal> =
        DEFAULT_QUESTS.associate { quest ->
            quest.id to Goal(
                title = prefs[goalKey(day, quest.id)].orEmpty(),
                skill = Skill.named(prefs[skillKey(day, quest.id)]),
            )
        }

    private fun goalKey(day: DayOfWeek?, questId: String) =
        stringPreferencesKey("goal/${day?.name ?: "EVERY_DAY"}/$questId")

    private fun skillKey(day: DayOfWeek?, questId: String) =
        stringPreferencesKey("skill/${day?.name ?: "EVERY_DAY"}/$questId")

    private fun pointsKey(skill: Skill) = intPreferencesKey("points/${skill.name}")

    private fun questsKey(skill: Skill) = intPreferencesKey("quests/${skill.name}")
}
