package com.neondialer.app.logic

/**
 * Pure T9 search supporting both Latin letters (A-Z) and Arabic/Persian/Urdu/Pashto
 * script mappings, plus Arabic-Indic/Persian digit normalization.
 */
object T9Search {

    private val latinMap = charArrayOf(
        // a, b, c
        '2', '2', '2',
        // d, e, f
        '3', '3', '3',
        // g, h, i
        '4', '4', '4',
        // j, k, l
        '5', '5', '5',
        // m, n, o
        '6', '6', '6',
        // p, q, r, s
        '7', '7', '7', '7',
        // t, u, v
        '8', '8', '8',
        // w, x, y, z
        '9', '9', '9', '9'
    )

    /**
     * Maps a single character to its keypad digit ('2'..'9' for letters, '0'..'9' for digits),
     * or null for diacritics/punctuation/spaces.
     */
    fun charToDigit(raw: Char): Char? {
        // Ignore Arabic/Persian diacritics (harakat & tatweel)
        if (raw in '\u064B'..'\u065F' || raw == '\u0670' || raw == '\u0640') return null

        return when (raw) {
            in '0'..'9' -> raw
            in '\u0660'..'\u0669' -> ('0'.code + (raw.code - '\u0660'.code)).toChar()
            in '\u06F0'..'\u06F9' -> ('0'.code + (raw.code - '\u06F0'.code)).toChar()
            in 'a'..'z' -> latinMap[raw - 'a']
            in 'A'..'Z' -> latinMap[raw - 'A']
            // Extended Latin accented characters
            'à', 'á', 'â', 'ã', 'ä', 'å', 'ç', 'À', 'Á', 'Â', 'Ã', 'Ä', 'Å', 'Ç' -> '2'
            'è', 'é', 'ê', 'ë', 'È', 'É', 'Ê', 'Ë' -> '3'
            'ì', 'í', 'î', 'ï', 'Ì', 'Í', 'Î', 'Ï' -> '4'
            'ñ', 'ò', 'ó', 'ô', 'õ', 'ö', 'Ñ', 'Ò', 'Ó', 'Ô', 'Õ', 'Ö' -> '6'
            'ß' -> '7'
            'ù', 'ú', 'û', 'ü', 'Ù', 'Ú', 'Û', 'Ü' -> '8'
            'ý', 'ÿ', 'Ý' -> '9'
            // Arabic & Persian standard dialpad grouping:
            // Key 2: ا آ أ إ ء ب پ ت ث ة ټ
            'ا', 'آ', 'أ', 'إ', 'ء', 'ٱ', 'ب', 'پ', 'ت', 'ث', 'ة', 'ټ', 'ٹ' -> '2'
            // Key 3: ج چ ح خ ځ څ د ذ ڈ ډ
            'ج', 'چ', 'ح', 'خ', 'ځ', 'څ', 'د', 'ذ', 'ڈ', 'ډ' -> '3'
            // Key 4: ر ز ژ ړ ڑ س ش ښ
            'ر', 'ز', 'ژ', 'ړ', 'ڑ', 'س', 'ش', 'ښ' -> '4'
            // Key 5: ص ض ط ظ
            'ص', 'ض', 'ط', 'ظ' -> '5'
            // Key 6: ع غ ف ق
            'ع', 'غ', 'ف', 'ق' -> '6'
            // Key 7: ک ك گ ل
            'ک', 'ك', 'گ', 'ل' -> '7'
            // Key 8: م ن ں ڼ ه ھ ۀ و ؤ
            'م', 'ن', 'ں', 'ڼ', 'ه', 'ھ', 'ۀ', 'و', 'ؤ' -> '8'
            // Key 9: ی ي ئ ى ۍ ې ے
            'ی', 'ي', 'ئ', 'ى', 'ۍ', 'ې', 'ے' -> '9'
            else -> null
        }
    }

    /** Converts a name (Latin or Arabic/Persian) into its continuous T9 digit string. */
    fun toT9Digits(text: String): String {
        if (text.isEmpty()) return ""
        val sb = StringBuilder(text.length)
        for (ch in text) {
            charToDigit(ch)?.let { sb.append(it) }
        }
        return sb.toString()
    }

    /**
     * Converts text into T9 digits per whitespace-separated word so word-prefix
     * searches (e.g. searching "62" for "Ali Mohammad") match accurately.
     */
    fun toWordT9Digits(text: String): List<String> {
        if (text.isBlank()) return emptyList()
        return text.trim()
            .split(Regex("[\\s\\-_./]+"))
            .mapNotNull { word ->
                val digits = toT9Digits(word)
                digits.ifEmpty { null }
            }
    }

    /** Normalizes Arabic/Persian text variants for direct text search. */
    fun normalizeText(input: String): String {
        val ascii = PhoneFormatter.normalizeDigits(input).lowercase()
        val sb = StringBuilder(ascii.length)
        for (ch in ascii) {
            when (ch) {
                in '\u064B'..'\u065F', '\u0670', '\u0640' -> Unit
                'ي', 'ئ', 'ى' -> sb.append('ی')
                'ك' -> sb.append('ک')
                'آ', 'أ', 'إ', 'ٱ' -> sb.append('ا')
                'ة', 'ۀ' -> sb.append('ه')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    data class T9Match(
        val matched: Boolean,
        val score: Int,
        val numberMatch: Boolean = false
    )

    /** Scores whether a contact matches a keypad T9 or plain-text query. */
    fun matchContact(name: String, number: String, rawQuery: String): T9Match {
        val query = PhoneFormatter.normalizeDigits(rawQuery).trim()
        if (query.isEmpty()) return T9Match(matched = false, score = 0)

        val queryDigits = query.filter { it in '0'..'9' || it == '*' || it == '#' || it == '+' }
        val isNumericQuery = queryDigits.isNotEmpty() && queryDigits.length == query.replace(" ", "").length

        if (isNumericQuery) {
            val cleanQuery = queryDigits.filter { it in '0'..'9' }
            val cleanNumber = PhoneFormatter.normalizeDigits(number).filter { it in '0'..'9' }
            val strippedQuery = cleanQuery.trimStart('0')
            val canonicalNumber = PhoneFormatter.matchKey(number)
            if (cleanQuery.isNotEmpty() &&
                (cleanNumber.contains(cleanQuery) ||
                    (strippedQuery.length >= 3 && canonicalNumber.startsWith(strippedQuery)))
            ) {
                val score = when {
                    cleanNumber.startsWith(cleanQuery) -> 100
                    strippedQuery.isNotEmpty() && canonicalNumber.startsWith(strippedQuery) -> 95
                    else -> 80
                }
                return T9Match(matched = true, score = score, numberMatch = true)
            }

            if (cleanQuery.isNotEmpty()) {
                val fullT9 = toT9Digits(name)
                if (fullT9.startsWith(cleanQuery)) {
                    return T9Match(matched = true, score = 92)
                }
                val words = toWordT9Digits(name)
                if (words.any { it.startsWith(cleanQuery) }) {
                    return T9Match(matched = true, score = 86)
                }
                // Initials match (e.g., "26" -> "Ali Moradi")
                val initials = words.mapNotNull { it.firstOrNull() }.joinToString("")
                if (initials.length >= cleanQuery.length && initials.startsWith(cleanQuery)) {
                    return T9Match(matched = true, score = 78)
                }
                if (fullT9.contains(cleanQuery)) {
                    return T9Match(matched = true, score = 60)
                }
            }
            return T9Match(matched = false, score = 0)
        } else {
            val normQuery = normalizeText(query)
            val normName = normalizeText(name)
            val normNumber = PhoneFormatter.normalizeDigits(number).replace(" ", "")
            return when {
                normName.startsWith(normQuery) -> T9Match(true, 100)
                normName.contains(normQuery) -> T9Match(true, 85)
                normNumber.contains(normQuery.replace(" ", "")) -> T9Match(true, 75, numberMatch = true)
                else -> T9Match(false, 0)
            }
        }
    }

    /** Returns the standard keypad sub-labels for a digit (Latin + Arabic/Persian). */
    fun subLabelForDigit(digit: String, includePersianArabic: Boolean): String = when (digit) {
        "1" -> ""
        "2" -> if (includePersianArabic) "ABC  ابپتث" else "ABC"
        "3" -> if (includePersianArabic) "DEF  جچحخدذ" else "DEF"
        "4" -> if (includePersianArabic) "GHI  رزژسش" else "GHI"
        "5" -> if (includePersianArabic) "JKL  صضطظ" else "JKL"
        "6" -> if (includePersianArabic) "MNO  عغفق" else "MNO"
        "7" -> if (includePersianArabic) "PQRS  کگل" else "PQRS"
        "8" -> if (includePersianArabic) "TUV  منهو" else "TUV"
        "9" -> if (includePersianArabic) "WXYZ  ی" else "WXYZ"
        "0" -> "+"
        else -> ""
    }
}
