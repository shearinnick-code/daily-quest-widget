package com.shearinnick.dailyquest

import java.time.LocalTime

/** The time of day shown behind the mountain. Fixed hours, so the app never needs a location. */
enum class SkyPhase(private val startHour: Int) {
    SUNRISE(6),
    DAY(9),
    SUNSET(17),
    NIGHT(20);

    companion object {
        /** Before the first phase starts, it is still last night. */
        fun at(time: LocalTime): SkyPhase = entries.lastOrNull { time.hour >= it.startHour } ?: NIGHT
    }
}
