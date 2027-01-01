package app.copymanga.client.ui.history

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDateTime
import java.time.ZoneId

class HistoryTimeLogicTest {

    private val zone = ZoneId.of("Asia/Shanghai")

    private fun ts(y: Int, m: Int, d: Int, h: Int, min: Int): Long =
        LocalDateTime.of(y, m, d, h, min).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun labelsTodayYesterdaySameYearAndCrossYear() {
        val now = ts(2027, 1, 1, 12, 0)
        assertEquals("今天", formatHistoryDayHeader(ts(2027, 1, 1, 0, 1), now, zone))
        assertEquals("昨天", formatHistoryDayHeader(ts(2026, 12, 31, 23, 59), now, zone))
        assertEquals("2026年12月20日", formatHistoryDayHeader(ts(2026, 12, 20, 8, 0), now, zone))

        val summerNow = ts(2027, 7, 10, 9, 0)
        assertEquals("7月8日", formatHistoryDayHeader(ts(2027, 7, 8, 10, 0), summerNow, zone))
    }

    @Test
    fun dayKeyGroupsAcrossMidnightAndFormatsHm() {
        assertEquals(historyDayEpochDay(ts(2027, 1, 1, 0, 0), zone), historyDayEpochDay(ts(2027, 1, 1, 23, 59), zone))
        assertEquals(historyDayEpochDay(ts(2026, 12, 31, 23, 59), zone) + 1L, historyDayEpochDay(ts(2027, 1, 1, 0, 0), zone))
        assertEquals("09:05", formatHistoryTimeHm(ts(2027, 1, 1, 9, 5), zone))
        assertEquals("23:59", formatHistoryTimeHm(ts(2027, 1, 1, 23, 59), zone))
    }
}
