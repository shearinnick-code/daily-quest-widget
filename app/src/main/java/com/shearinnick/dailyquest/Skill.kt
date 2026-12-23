package com.shearinnick.dailyquest

/** What a goal trains. The names are saved on the phone, so don't rename them. */
enum class Skill(val label: String, val short: String, val hint: String) {
    STRENGTH("Strength", "STR", "exercise, sports, chores"),
    DEXTERITY("Dexterity", "DEX", "stretching, balance, crafts"),
    CONSTITUTION("Constitution", "CON", "water, meals, meds, sleep"),
    INTELLIGENCE("Intelligence", "INT", "reading, studying, work"),
    WISDOM("Wisdom", "WIS", "journaling, rest, reflection"),
    CHARISMA("Charisma", "CHA", "friends, family, networking");

    companion object {
        fun named(name: String?): Skill? = entries.find { it.name == name }
    }
}

/** Finished quests in one skill that are worth a point at the next level. */
const val QUESTS_PER_POINT = 5

/** Progress in one skill: [points] already earned, and [quests] waiting for the next level. */
data class SkillScore(val points: Int = 0, val quests: Int = 0) {
    /** What the character sheet shows. Every skill starts at 1. */
    val value: Int get() = 1 + points

    /** Points that the next level will add. */
    val ready: Int get() = quests / QUESTS_PER_POINT

    fun plusQuests(count: Int) = copy(quests = quests + count)

    /** Turns each full set of quests into a point. Extra quests carry over. */
    fun leveledUp() = SkillScore(points + ready, quests % QUESTS_PER_POINT)
}
