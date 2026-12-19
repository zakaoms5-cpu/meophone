package com.neondialer.app.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class JalaliCalendarTest {

    @Test
    fun toJalali_matchesKnownNowruzDates() {
        // March 21, 2024 == 1403/01/02? No, 2024 is Gregorian leap -> Nowruz is March 20, 2024 == 1403/01/01
        val j2024 = JalaliCalendar.toJalali(2024, 3, 20)
        assertEquals(JalaliCalendar.JalaliDate(1403, 1, 1), j2024)

        val j2025 = JalaliCalendar.toJalali(2025, 3, 21)
        assertEquals(JalaliCalendar.JalaliDate(1404, 1, 1), j2025)
    }

    @Test
    fun roundTrip_gregorianToJalaliAndBack() {
        val sampleDates = listOf(
            LocalDate.of(2020, 2, 29),
            LocalDate.of(2024, 3, 20),
            LocalDate.of(2026, 12, 18),
            LocalDate.of(2030, 1, 1)
        )
        for (g in sampleDates) {
            val j = JalaliCalendar.toJalali(g.year, g.monthValue, g.dayOfMonth)
            val back = JalaliCalendar.toGregorian(j.year, j.month, j.day)
            assertEquals(g, back)
        }
    }

    @Test
    fun isJalaliLeap_identifiesKnownLeapYear() {
        assertTrue(JalaliCalendar.isJalaliLeap(1403))
    }

    @Test
    fun formatLong_rendersPersianDigitsAndMonthName() {
        val formatted = JalaliCalendar.formatLong(JalaliCalendar.JalaliDate(1404, 1, 1), persianScript = true)
        assertTrue(formatted.contains("فروردین"))
        assertTrue(formatted.contains("۱۴۰۴"))
    }
}
