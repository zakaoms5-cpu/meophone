package com.neondialer.app.logic

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Pure Gregorian <-> Jalali (Solar Hijri / Persian) calendar conversion.
 * Used exclusively when Persian / Jalali calendar display is active.
 */
object JalaliCalendar {

    data class JalaliDate(val year: Int, val month: Int, val day: Int)

    private val persianMonths = arrayOf(
        "",
        "فروردین",
        "اردیبهشت",
        "خرداد",
        "تیر",
        "مرداد",
        "شهریور",
        "مهر",
        "آبان",
        "آذر",
        "دی",
        "بهمن",
        "اسفند"
    )

    private val latinMonths = arrayOf(
        "",
        "Farvardin",
        "Ordibehesht",
        "Khordad",
        "Tir",
        "Mordad",
        "Shahrivar",
        "Mehr",
        "Aban",
        "Azar",
        "Dey",
        "Bahman",
        "Esfand"
    )

    private val gDaysInMonth = intArrayOf(31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
    private val jDaysInMonth = intArrayOf(31, 31, 31, 31, 31, 31, 30, 30, 30, 30, 30, 29)

    fun isGregorianLeap(year: Int): Boolean =
        (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

    fun isJalaliLeap(year: Int): Boolean {
        val breaks = intArrayOf(
            -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181,
            1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178
        )
        var jp = breaks[0]
        var jump = 0
        for (i in 1 until breaks.size) {
            val jm = breaks[i]
            jump = jm - jp
            if (year < jm) break
            jp = jm
        }
        var n = year - jp
        if (jump - n < 6) n = n - jump + ((jump + 4) / 33) * 33
        var leap = (((n + 1) % 33) - 1) % 4
        if (leap == -1) leap = 4
        return leap == 0
    }

    /** Converts a Gregorian date (month 1..12, day 1..31) to a Jalali date. */
    fun toJalali(gYear: Int, gMonth: Int, gDay: Int): JalaliDate {
        val gy = gYear - 1600
        val gm = gMonth - 1
        val gd = gDay - 1

        var gDayNo = 365 * gy + (gy + 3) / 4 - (gy + 99) / 100 + (gy + 399) / 400
        for (i in 0 until gm) gDayNo += gDaysInMonth[i]
        if (gm > 1 && isGregorianLeap(gYear)) gDayNo++
        gDayNo += gd

        var jDayNo = gDayNo - 79
        val jNp = jDayNo / 12053
        jDayNo %= 12053

        var jy = 979 + 33 * jNp + 4 * (jDayNo / 1461)
        jDayNo %= 1461

        if (jDayNo >= 366) {
            jy += (jDayNo - 1) / 365
            jDayNo = (jDayNo - 1) % 365
        }

        var i = 0
        while (i < 11 && jDayNo >= jDaysInMonth[i]) {
            jDayNo -= jDaysInMonth[i]
            i++
        }
        return JalaliDate(year = jy, month = i + 1, day = jDayNo + 1)
    }

    /** Converts a Jalali date (month 1..12, day 1..31) back to a Gregorian LocalDate. */
    fun toGregorian(jYear: Int, jMonth: Int, jDay: Int): LocalDate {
        val jy = jYear - 979
        val jm = jMonth - 1
        val jd = jDay - 1

        var jDayNo = 365 * jy + (jy / 33) * 8 + (jy % 33 + 3) / 4
        for (i in 0 until jm) jDayNo += jDaysInMonth[i]
        jDayNo += jd

        var gDayNo = jDayNo + 79
        var gy = 1600 + 400 * (gDayNo / 146097)
        gDayNo %= 146097

        var leap = true
        if (gDayNo >= 36525) {
            gDayNo--
            gy += 100 * (gDayNo / 36524)
            gDayNo %= 36524
            if (gDayNo >= 365) gDayNo++ else leap = false
        }

        gy += 4 * (gDayNo / 1461)
        gDayNo %= 1461
        if (gDayNo >= 366) {
            leap = false
            gDayNo--
            gy += gDayNo / 365
            gDayNo %= 365
        }

        var i = 0
        while (true) {
            val dim = gDaysInMonth[i] + if (i == 1 && leap) 1 else 0
            if (gDayNo < dim) break
            gDayNo -= dim
            i++
        }
        return LocalDate.of(gy, i + 1, gDayNo + 1)
    }

    fun fromEpochMillis(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): JalaliDate {
        val date = Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate()
        return toJalali(date.year, date.monthValue, date.dayOfMonth)
    }

    fun formatLong(date: JalaliDate, persianScript: Boolean = true): String {
        val month = (if (persianScript) persianMonths else latinMonths).getOrElse(date.month) { "" }
        return if (persianScript) {
            toPersianDigits("${date.day} $month ${date.year}")
        } else {
            "${date.day} $month ${date.year}"
        }
    }

    fun formatShort(date: JalaliDate, persianScript: Boolean = true): String {
        val formatted = String.format(Locale.US, "%04d/%02d/%02d", date.year, date.month, date.day)
        return if (persianScript) toPersianDigits(formatted) else formatted
    }

    fun formatGregorianFallback(date: LocalDate): String =
        date.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()))

    fun toPersianDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(('\u06F0'.code + (ch - '0')).toChar())
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }
}
