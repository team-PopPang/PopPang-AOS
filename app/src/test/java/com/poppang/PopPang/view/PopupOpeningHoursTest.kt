package com.poppang.PopPang.view

import java.time.LocalDateTime
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PopupOpeningHoursTest {
    @Test
    fun overnightHoursContinueAfterTheLastOperatingDayUntilClosingTime() {
        fun open(time: String) = isPopupOpenAt("2026-12-04", "2026-12-05", "19:00", "01:30", LocalDateTime.parse(time))
        assertFalse(open("2026-12-04T00:30"))
        assertTrue(open("2026-12-05T19:00"))
        assertTrue(open("2026-12-06T01:29"))
        assertFalse(open("2026-12-06T01:30"))
    }

    @Test
    fun onlyKnownOperatingHoursShowAnOpenBadge() {
        val noon = LocalDateTime.parse("2026-12-05T12:00")
        fun open(from: String, until: String) = isPopupOpenAt("2026-12-04", "2026-12-05", from, until, noon)
        assertTrue(open("10:00:00", "20:00:00"))
        assertTrue(open("00:00", "24:00"))
        assertFalse(open("00:00", "00:00"))
        assertFalse(open("미정", "20:00"))
    }
}
