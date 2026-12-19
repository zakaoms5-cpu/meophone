package com.neondialer.app.recording

import com.neondialer.app.logic.CallRecord
import com.neondialer.app.logic.PhoneFormatter
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.abs

data class RecordingEntry(
    val id: String,
    val uriString: String,
    val fileName: String,
    val number: String,
    val displayName: String,
    val startedAtMillis: Long,
    val durationSeconds: Long,
    val sourceUsed: Int
)

/**
 * Pure matching logic linking call log rows to recordings via normalized phone number
 * and timestamp window, plus legacy filename pattern parsing:
 * `NeonDialer_<name-or-number>_<yyyyMMdd_HHmmss>.m4a`
 */
object RecordingMatch {
    private const val DEFAULT_WINDOW_MILLIS = 10L * 60L * 1000L // 10 minutes
    private val legacyRegex = Regex("^NeonDialer_(.+)_(\\d{8}_\\d{6})\\.m4a$", RegexOption.IGNORE_CASE)

    fun findMatchForCall(
        call: CallRecord,
        recordings: List<RecordingEntry>,
        windowMillis: Long = DEFAULT_WINDOW_MILLIS
    ): RecordingEntry? {
        if (recordings.isEmpty()) return null

        // 1. Strict match: equivalent normalized number + timestamp within window
        val byNumberAndTime = recordings
            .filter { entry ->
                val sameNum = PhoneFormatter.areEquivalent(entry.number, call.number)
                val sameName = !call.displayName.isNullOrBlank() &&
                    entry.displayName.equals(call.displayName, ignoreCase = true)
                (sameNum || sameName) && abs(entry.startedAtMillis - call.timestampMillis) <= windowMillis
            }
            .minByOrNull { abs(it.startedAtMillis - call.timestampMillis) }
        if (byNumberAndTime != null) return byNumberAndTime

        // 2. Legacy filename match fallback
        return recordings
            .mapNotNull { entry ->
                val parsed = parseLegacyFileName(entry.fileName) ?: return@mapNotNull null
                val (labelOrNum, ts) = parsed
                val labelMatches = PhoneFormatter.areEquivalent(labelOrNum, call.number) ||
                    (!call.displayName.isNullOrBlank() &&
                        labelOrNum.replace('_', ' ').equals(call.displayName, ignoreCase = true))
                if (labelMatches && abs(ts - call.timestampMillis) <= windowMillis) {
                    entry to abs(ts - call.timestampMillis)
                } else null
            }
            .minByOrNull { it.second }
            ?.first
    }

    fun parseLegacyFileName(fileName: String): Pair<String, Long>? {
        val match = legacyRegex.matchEntire(fileName.trim()) ?: return null
        val label = match.groupValues[1]
        val dateText = match.groupValues[2]
        val millis = runCatching {
            SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).parse(dateText)?.time
        }.getOrNull() ?: return null
        return label to millis
    }
}
