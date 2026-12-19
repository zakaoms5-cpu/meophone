package com.neondialer.app.logic

import com.neondialer.app.data.SwipeAction
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class CallDirection {
    INCOMING,
    OUTGOING,
    MISSED,
    REJECTED,
    BLOCKED,
    VOICEMAIL
}

enum class CallFilter {
    ALL,
    MISSED
}

data class CallRecord(
    val id: Long,
    val number: String,
    val displayName: String?,
    val photoUri: String?,
    val direction: CallDirection,
    val timestampMillis: Long,
    val durationSeconds: Long,
    val simLabel: String? = null,
    val recordingPath: String? = null
) {
    val normalizedKey: String get() = PhoneFormatter.matchKey(number)
}

data class GroupedCallItem(
    val primary: CallRecord,
    val mergedCount: Int,
    val mergedIds: List<Long>
)

data class CallDayGroup(
    val date: LocalDate,
    val header: String,
    val items: List<GroupedCallItem>
)

enum class SwipeOutcomeKind {
    NONE,
    DIAL_NUMBER,
    OPEN_SMS,
    OPEN_WHATSAPP,
    DELETE_CALL,
    BLOCK_NUMBER
}

data class SwipeResolution(
    val kind: SwipeOutcomeKind,
    val number: String,
    val ids: List<Long>
)

object CallGrouping {

    /**
     * Filters, searches, collapses consecutive same-number calls of the same category,
     * and groups recents by calendar day in a single linear pass over descending-sorted logs.
     */
    fun groupByDay(
        records: List<CallRecord>,
        filter: CallFilter = CallFilter.ALL,
        query: String = "",
        useJalali: Boolean = false,
        todayLabel: String = "Today",
        yesterdayLabel: String = "Yesterday",
        zoneId: ZoneId = ZoneId.systemDefault(),
        nowDate: LocalDate = LocalDate.now(zoneId)
    ): List<CallDayGroup> {
        if (records.isEmpty()) return emptyList()

        val groups = ArrayList<CallDayGroup>()
        var currentDate: LocalDate? = null
        var currentItems = ArrayList<GroupedCallItem>()

        fun flushDay() {
            val d = currentDate ?: return
            if (currentItems.isNotEmpty()) {
                val label = dayHeaderFor(d, nowDate, useJalali, todayLabel, yesterdayLabel)
                groups.add(CallDayGroup(date = d, header = label, items = currentItems))
                currentItems = ArrayList()
            }
        }

        val trimmedQuery = query.trim()

        for (record in records) {
            if (!matchesFilter(record, filter)) continue
            if (trimmedQuery.isNotEmpty() && !matchesSearch(record, trimmedQuery)) continue

            val recordDate = Instant.ofEpochMilli(record.timestampMillis)
                .atZone(zoneId)
                .toLocalDate()

            if (recordDate != currentDate) {
                flushDay()
                currentDate = recordDate
            }

            val last = currentItems.lastOrNull()
            if (last != null && canCollapse(last.primary, record)) {
                currentItems[currentItems.lastIndex] = last.copy(
                    mergedCount = last.mergedCount + 1,
                    mergedIds = last.mergedIds + record.id
                )
            } else {
                currentItems.add(
                    GroupedCallItem(
                        primary = record,
                        mergedCount = 1,
                        mergedIds = listOf(record.id)
                    )
                )
            }
        }
        flushDay()
        return groups
    }

    fun matchesFilter(record: CallRecord, filter: CallFilter): Boolean = when (filter) {
        CallFilter.ALL -> true
        CallFilter.MISSED -> record.direction == CallDirection.MISSED ||
            record.direction == CallDirection.REJECTED
    }

    fun matchesSearch(record: CallRecord, query: String): Boolean {
        val name = record.displayName.orEmpty()
        return T9Search.matchContact(name, record.number, query).matched
    }

    private fun canCollapse(a: CallRecord, b: CallRecord): Boolean {
        if (!PhoneFormatter.areEquivalent(a.number, b.number)) return false
        return isMissedLike(a.direction) == isMissedLike(b.direction)
    }

    private fun isMissedLike(direction: CallDirection): Boolean =
        direction == CallDirection.MISSED || direction == CallDirection.REJECTED

    fun dayHeaderFor(
        date: LocalDate,
        today: LocalDate,
        useJalali: Boolean,
        todayLabel: String,
        yesterdayLabel: String
    ): String = when (date) {
        today -> todayLabel
        today.minusDays(1) -> yesterdayLabel
        else -> {
            if (useJalali) {
                JalaliCalendar.formatLong(
                    JalaliCalendar.toJalali(date.year, date.monthValue, date.dayOfMonth),
                    persianScript = true
                )
            } else {
                val pattern = if (date.year == today.year) "EEEE, MMM d" else "MMM d, yyyy"
                date.format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()))
            }
        }
    }

    fun formatDuration(seconds: Long): String {
        if (seconds <= 0L) return "0:00"
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return if (h > 0) {
            String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.US, "%d:%02d", m, s)
        }
    }

    fun resolveSwipe(action: SwipeAction, item: GroupedCallItem): SwipeResolution = when (action) {
        SwipeAction.NONE -> SwipeResolution(SwipeOutcomeKind.NONE, item.primary.number, emptyList())
        SwipeAction.CALL -> SwipeResolution(SwipeOutcomeKind.DIAL_NUMBER, item.primary.number, item.mergedIds)
        SwipeAction.MESSAGE -> SwipeResolution(SwipeOutcomeKind.OPEN_SMS, item.primary.number, item.mergedIds)
        SwipeAction.WHATSAPP -> SwipeResolution(SwipeOutcomeKind.OPEN_WHATSAPP, item.primary.number, item.mergedIds)
        SwipeAction.DELETE -> SwipeResolution(SwipeOutcomeKind.DELETE_CALL, item.primary.number, item.mergedIds)
        SwipeAction.BLOCK -> SwipeResolution(SwipeOutcomeKind.BLOCK_NUMBER, item.primary.number, item.mergedIds)
    }
}
