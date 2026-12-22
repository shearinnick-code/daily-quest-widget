package com.shearinnick.dailyquest

import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class SkyPhaseTest {
    @Test
    fun `the sky follows the clock`() {
        val expected = mapOf(
            "00:00" to SkyPhase.NIGHT, "05:59" to SkyPhase.NIGHT,
            "06:00" to SkyPhase.SUNRISE, "08:59" to SkyPhase.SUNRISE,
            "09:00" to SkyPhase.DAY, "12:00" to SkyPhase.DAY, "16:59" to SkyPhase.DAY,
            "17:00" to SkyPhase.SUNSET, "19:59" to SkyPhase.SUNSET,
            "20:00" to SkyPhase.NIGHT, "23:59" to SkyPhase.NIGHT,
        )
        expected.forEach { (time, phase) -> assertEquals(time, phase, SkyPhase.at(LocalTime.parse(time))) }
    }
}
