package com.shearinnick.dailyquest

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.questData by preferencesDataStore(name = "quests")
private val ENTRIES = stringSetPreferencesKey("entries")

/** Saves completed quests on the phone. Nothing leaves the device. */
class QuestStore(context: Context) {
    private val data = context.applicationContext.questData

    val log: Flow<QuestLog> = data.data.map { QuestLog(it[ENTRIES].orEmpty()) }

    suspend fun setDone(questId: String, day: LocalDate, done: Boolean) {
        data.edit { prefs ->
            prefs[ENTRIES] = QuestLog(prefs[ENTRIES].orEmpty()).with(questId, day, done).entries
        }
    }
}
