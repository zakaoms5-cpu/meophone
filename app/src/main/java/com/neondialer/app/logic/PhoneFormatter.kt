package com.neondialer.app.logic

/**
 * Pure phone number digit normalization, formatting, and equivalence matching.
 * Handles international forms (+212, +98, +1, +44, +49, +33, +91, +86, +81, +82, +92, +93)
 * and local trunk-prefix equivalents (06..., 09..., 00...).
 */
object PhoneFormatter {

    private val countryPrefixes = listOf(
        "212" to 9, // Morocco
        "971" to 9, // UAE
        "966" to 9, // Saudi Arabia
        "964" to 10, // Iraq
        "962" to 9, // Jordan
        "961" to 8, // Lebanon
        "93" to 9,  // Afghanistan
        "92" to 10, // Pakistan
        "98" to 10, // Iran
        "91" to 10, // India
        "90" to 10, // Turkey
        "86" to 11, // China
        "82" to 10, // South Korea
        "81" to 10, // Japan
        "49" to 10, // Germany
        "44" to 10, // UK
        "33" to 9,  // France
        "34" to 9,  // Spain
        "39" to 10, // Italy
        "20" to 10, // Egypt
        "7" to 10,  // Russia / Kazakhstan
        "1" to 10   // North America
    )

    /** Converts Arabic-Indic (٠-٩) and Persian (۰-۹) digits to ASCII (0-9). */
    fun normalizeDigits(input: String): String {
        if (input.isEmpty()) return input
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '\u0660'..'\u0669' -> sb.append(('0'.code + (ch.code - '\u0660'.code)).toChar())
                in '\u06F0'..'\u06F9' -> sb.append(('0'.code + (ch.code - '\u06F0'.code)).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    /** Strips everything except ASCII digits, leading '+', and DTMF symbols (*, #, ,, ;). */
    fun sanitizeDialable(input: String): String {
        val ascii = normalizeDigits(input)
        val sb = StringBuilder(ascii.length)
        for (i in ascii.indices) {
            val c = ascii[i]
            when {
                c in '0'..'9' -> sb.append(c)
                c == '+' && sb.isEmpty() -> sb.append(c)
                c == '*' || c == '#' || c == ',' || c == ';' -> sb.append(c)
            }
        }
        return sb.toString()
    }

    /** Digits-only string suitable for wa.me URLs (converts leading 00 to bare country code). */
    fun digitsForInternationalUrl(input: String): String {
        val ascii = normalizeDigits(input)
        val digits = buildString {
            for (c in ascii) {
                if (c in '0'..'9') append(c)
            }
        }
        return if (digits.startsWith("00")) digits.drop(2) else digits
    }

    /**
     * Canonical comparison key so equivalent forms match across call logs,
     * contacts, and recordings (e.g., "+212 6 12 34 56 78", "00212612345678",
     * and "0612345678" all resolve to the same national significant digits).
     */
    fun matchKey(raw: String): String {
        val ascii = normalizeDigits(raw)
        if (ascii.contains('*') || ascii.contains('#')) {
            return sanitizeDialable(ascii)
        }
        var digits = buildString(ascii.length) {
            for (c in ascii) {
                if (c in '0'..'9') append(c)
            }
        }
        if (digits.isEmpty()) return ""
        // Convert IDD prefix "00" to international bare digits
        if (digits.startsWith("00") && digits.length > 4) {
            digits = digits.drop(2)
        }
        // Strip matching known country prefix if remainder looks like a national number
        for ((cc, minNationalLen) in countryPrefixes) {
            if (digits.startsWith(cc) && digits.length - cc.length >= minNationalLen - 1) {
                val remainder = digits.drop(cc.length).trimStart('0')
                if (remainder.length >= 7) {
                    return remainder
                }
            }
        }
        // Strip leading local trunk zero(s)
        val stripped = digits.trimStart('0')
        return if (stripped.length >= 6) stripped else digits
    }

    /** Returns true if two raw phone strings represent the same phone number. */
    fun areEquivalent(a: String, b: String): Boolean {
        if (a.isBlank() || b.isBlank()) return false
        val keyA = matchKey(a)
        val keyB = matchKey(b)
        if (keyA.isEmpty() || keyB.isEmpty()) return false
        if (keyA == keyB) return true
        // Fallback: compare trailing 9 significant digits for long numbers with unknown CC
        if (keyA.length >= 9 && keyB.length >= 9) {
            return keyA.takeLast(9) == keyB.takeLast(9)
        }
        return false
    }

    /** Formats a phone number cleanly for display without mutating short codes or DTMF strings. */
    fun formatDisplay(raw: String): String {
        val cleaned = sanitizeDialable(raw)
        if (cleaned.isEmpty()) return raw.trim()
        if (cleaned.contains('*') || cleaned.contains('#') || cleaned.contains(',') || cleaned.contains(';')) {
            return cleaned
        }
        val hasPlus = cleaned.startsWith("+")
        val digits = if (hasPlus) cleaned.drop(1) else cleaned
        if (digits.length <= 4) return cleaned

        // North America (+1)
        if ((hasPlus && digits.startsWith("1") && digits.length == 11) ||
            (!hasPlus && digits.length == 10 && digits[0] in '2'..'9')
        ) {
            return if (hasPlus) {
                val n = digits.drop(1)
                "+1 (${n.substring(0, 3)}) ${n.substring(3, 6)}-${n.substring(6)}"
            } else {
                "(${digits.substring(0, 3)}) ${digits.substring(3, 6)}-${digits.substring(6)}"
            }
        }

        // Morocco (+212)
        if (hasPlus && digits.startsWith("212") && digits.length == 12) {
            val n = digits.drop(3)
            return "+212 ${n.substring(0, 1)} ${n.substring(1, 3)} ${n.substring(3, 5)} ${n.substring(5, 7)} ${n.substring(7)}"
        }
        if (!hasPlus && digits.startsWith("0") && digits.length == 10) {
            return "${digits.substring(0, 2)} ${digits.substring(2, 4)} ${digits.substring(4, 6)} ${digits.substring(6, 8)} ${digits.substring(8)}"
        }

        // Iran (+98)
        if (hasPlus && digits.startsWith("98") && digits.length == 12) {
            val n = digits.drop(2)
            return "+98 ${n.substring(0, 3)} ${n.substring(3, 6)} ${n.substring(6)}"
        }
        if (!hasPlus && digits.startsWith("09") && digits.length == 11) {
            return "${digits.substring(0, 4)} ${digits.substring(4, 7)} ${digits.substring(7)}"
        }

        // Known international prefix formatting
        if (hasPlus) {
            for ((cc, _) in countryPrefixes) {
                if (digits.startsWith(cc) && digits.length > cc.length + 4) {
                    val rest = digits.drop(cc.length)
                    return "+$cc ${groupDigits(rest)}"
                }
            }
            return "+${groupDigits(digits)}"
        }

        return groupDigits(digits)
    }

    private fun groupDigits(digits: String): String {
        return when {
            digits.length <= 6 -> digits
            digits.length == 7 -> "${digits.substring(0, 3)} ${digits.substring(3)}"
            digits.length == 8 -> "${digits.substring(0, 4)} ${digits.substring(4)}"
            digits.length == 9 -> "${digits.substring(0, 3)} ${digits.substring(3, 6)} ${digits.substring(6)}"
            digits.length == 10 -> "${digits.substring(0, 3)} ${digits.substring(3, 6)} ${digits.substring(6)}"
            digits.length == 11 -> "${digits.substring(0, 3)} ${digits.substring(3, 7)} ${digits.substring(7)}"
            else -> digits.chunked(3).joinToString(" ")
        }
    }
}
