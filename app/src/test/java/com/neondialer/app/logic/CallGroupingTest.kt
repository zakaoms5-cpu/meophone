package com.neondialer.app.logic

import com.neondialer.app.data.SwipeAction
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class CallGroupingTest {

    private val zone = ZoneId.of("UTC")
    private val today = LocalDate.of(2026, 5, 10)

    private fun at(date: LocalDate, hour: Int): Long =
        date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun groupByDay_collapsesConsecutiveCallsAndSeparatesDays() {
        val records = listOf(
            CallRecord(1, "+212612345678", "Amine", null, CallDirection.MISSED, at(today, 14), 0),
            CallRecord(2, "0612345678", "Amine", null, CallDirection.MISSED, at(today, 13), 0),
            CallRecord(3, "0699999999", "Sara", null, CallDirection.OUTGOING, at(today.minusDays(1), 11), 42)
        )

        val groups = CallGrouping.groupByDay(records, zoneId = zone, nowDate = today)
        assertEquals(2, groups.size)
        assertEquals("Today", groups[0].header)
        assertEquals(1, groups[0].items.size)
        assertEquals(2, groups[0].items[0].mergedCount)
        assertEquals("Yesterday", groups[1].header)
    }

    @Test
    fun groupByDay_filtersMissedAndSearchesByNameOrNumber() {
        val records = listOf(
            CallRecord(1, "09123456789", "Ali", null, CallDirection.MISSED, at(today, 12), 0),
            CallRecord(2, "09121112222", "Reza", null, CallDirection.OUTGOING, at(today, 11), 10)
        )
        val missed = CallGrouping.groupByDay(records, filter = CallFilter.MISSED, zoneId = zone, nowDate = today)
        assertEquals(1, missed.first().items.size)
        assertEquals(1L, missed.first().items.first().primary.id)

        val searched = CallGrouping.groupByDay(records, query = "Reza", zoneId = zone, nowDate = today)
        assertEquals(1, searched.first().items.size)
        assertEquals(2L, searched.first().items.first().primary.id)
    }

    @Test
    fun resolveSwipe_mapsActionsCorrectly() {
        val item = GroupedCallItem(
            primary = CallRecord(10, "0612345678", "Test", null, CallDirection.INCOMING, at(today, 10), 5),
            mergedCount = 1,
            mergedIds = listOf(10L)
        )
        assertEquals(SwipeOutcomeKind.DIAL_NUMBER, CallGrouping.resolveSwipe(SwipeAction.CALL, item).kind)
        assertEquals(SwipeOutcomeKind.OPEN_WHATSAPP, CallGrouping.resolveSwipe(SwipeAction.WHATSAPP, item).kind)
        assertEquals(SwipeOutcomeKind.DELETE_CALL, CallGrouping.resolveSwipe(SwipeAction.DELETE, item).kind)
        assertEquals(SwipeOutcomeKind.BLOCK_NUMBER, CallGrouping.resolveSwipe(SwipeAction.BLOCK, item).kind)
    }
}
