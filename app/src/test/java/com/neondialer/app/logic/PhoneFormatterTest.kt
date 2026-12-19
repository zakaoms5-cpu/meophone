package com.neondialer.app.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneFormatterTest {

    @Test
    fun normalizeDigits_convertsArabicAndPersianDigits() {
        assertEquals("09123456789", PhoneFormatter.normalizeDigits("۰۹۱۲۳۴۵۶۷۸۹"))
        assertEquals("0612345678", PhoneFormatter.normalizeDigits("٠٦١٢٣٤٥٦٧٨"))
    }

    @Test
    fun areEquivalent_matchesInternationalAndLocalForms() {
        assertTrue(PhoneFormatter.areEquivalent("+212 6 12 34 56 78", "0612345678"))
        assertTrue(PhoneFormatter.areEquivalent("00212612345678", "06 12 34 56 78"))
        assertTrue(PhoneFormatter.areEquivalent("+98 912 345 6789", "09123456789"))
        assertTrue(PhoneFormatter.areEquivalent("+1 (415) 555-0199", "4155550199"))
        assertFalse(PhoneFormatter.areEquivalent("+212612345678", "+212699999999"))
    }

    @Test
    fun formatDisplay_formatsCommonRegionsAndPreservesDtmf() {
        assertEquals("+1 (415) 555-0199", PhoneFormatter.formatDisplay("+14155550199"))
        assertEquals("+212 6 12 34 56 78", PhoneFormatter.formatDisplay("+212612345678"))
        assertEquals("+98 912 345 6789", PhoneFormatter.formatDisplay("+989123456789"))
        assertEquals("*#06#", PhoneFormatter.formatDisplay("*#06#"))
    }

    @Test
    fun digitsForInternationalUrl_stripsPlusAndLeadingDoubleZero() {
        assertEquals("212612345678", PhoneFormatter.digitsForInternationalUrl("+212 6 12 34 56 78"))
        assertEquals("989123456789", PhoneFormatter.digitsForInternationalUrl("0098-912-345-6789"))
    }
}
