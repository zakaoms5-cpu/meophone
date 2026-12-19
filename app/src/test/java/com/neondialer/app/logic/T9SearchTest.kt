package com.neondialer.app.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class T9SearchTest {

    @Test
    fun toT9Digits_mapsLatinNamesCorrectly() {
        assertEquals("254", T9Search.toT9Digits("Ali"))
        assertEquals("5646", T9Search.toT9Digits("John"))
    }

    @Test
    fun toT9Digits_mapsArabicAndPersianLetters() {
        // علی -> ع(6) ل(7) ی(9)
        assertEquals("679", T9Search.toT9Digits("علی"))
        // احمد -> ا(2) ح(3) م(8) د(3)
        assertEquals("2383", T9Search.toT9Digits("أحمد"))
    }

    @Test
    fun matchContact_matchesByT9NumberAndNormalizedDigits() {
        assertTrue(T9Search.matchContact("Sara Moradi", "+989123456789", "7272").matched)
        assertTrue(T9Search.matchContact("محمد", "+989123456789", "۰۹۱۲").matched)
        assertTrue(T9Search.matchContact("Ali Reza", "09123456789", "27").matched) // initials AR
        assertFalse(T9Search.matchContact("Bob", "0612345678", "9999").matched)
    }

    @Test
    fun normalizeText_unifiesArabicPersianVariants() {
        assertEquals(T9Search.normalizeText("ياسمين"), T9Search.normalizeText("یاسمین"))
        assertEquals(T9Search.normalizeText("كريم"), T9Search.normalizeText("کریم"))
    }
}
