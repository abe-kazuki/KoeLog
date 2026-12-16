package com.abekazuki.koelog.feature.history.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class HistoryPeriodTest {

    @Test
    fun `すべては絞り込まない`() {
        assertNull(HistoryPeriod.ALL.range(LocalDate.of(2026, 11, 30)))
    }

    @Test
    fun `今週は月曜から日曜まで`() {
        // 2026-11-25 は水曜
        val range = HistoryPeriod.THIS_WEEK.range(LocalDate.of(2026, 11, 25))
        assertEquals(LocalDate.of(2026, 11, 23)..LocalDate.of(2026, 11, 29), range)
    }

    @Test
    fun `月曜当日は今週の始まりになる`() {
        val range = HistoryPeriod.THIS_WEEK.range(LocalDate.of(2026, 11, 30))
        assertEquals(LocalDate.of(2026, 11, 30)..LocalDate.of(2026, 12, 6), range)
    }

    @Test
    fun `日曜は前の月曜から始まる週に入る`() {
        val range = HistoryPeriod.THIS_WEEK.range(LocalDate.of(2026, 11, 29))
        assertEquals(LocalDate.of(2026, 11, 23)..LocalDate.of(2026, 11, 29), range)
    }

    @Test
    fun `今週は月をまたいでも7日間`() {
        // 2026-12-02 は水曜。週の始まりは11月
        val range = HistoryPeriod.THIS_WEEK.range(LocalDate.of(2026, 12, 2))
        assertEquals(LocalDate.of(2026, 11, 30)..LocalDate.of(2026, 12, 6), range)
    }

    @Test
    fun `今月は1日から月末まで`() {
        val range = HistoryPeriod.THIS_MONTH.range(LocalDate.of(2026, 11, 15))
        assertEquals(LocalDate.of(2026, 11, 1)..LocalDate.of(2026, 11, 30), range)
    }

    @Test
    fun `うるう年の2月は29日まで`() {
        val range = HistoryPeriod.THIS_MONTH.range(LocalDate.of(2028, 2, 10))
        assertEquals(LocalDate.of(2028, 2, 1)..LocalDate.of(2028, 2, 29), range)
    }
}
