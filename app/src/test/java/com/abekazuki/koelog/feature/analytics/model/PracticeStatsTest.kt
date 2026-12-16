package com.abekazuki.koelog.feature.analytics.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class PracticeStatsTest {

    private val today = LocalDate.of(2026, 11, 29)
    private fun daysAgo(n: Long) = today.minusDays(n)

    @Test
    fun `記録なしは全て0`() {
        assertEquals(PracticeStats.EMPTY, PracticeStats.from(emptyList(), today))
    }

    @Test
    fun `今日を含む連続日数を数える`() {
        val stats = PracticeStats.from(listOf(today, daysAgo(1), daysAgo(2)), today)
        assertEquals(3, stats.currentStreak)
    }

    @Test
    fun `今日未練習でも昨日まで続いていれば連続は途切れない`() {
        val stats = PracticeStats.from(listOf(daysAgo(1), daysAgo(2)), today)
        assertEquals(2, stats.currentStreak)
    }

    @Test
    fun `一昨日で止まっていれば連続は0`() {
        val stats = PracticeStats.from(listOf(daysAgo(2), daysAgo(3)), today)
        assertEquals(0, stats.currentStreak)
        assertEquals(2, stats.longestStreak)
    }

    @Test
    fun `同じ日の複数セッションは1日として数える`() {
        val stats = PracticeStats.from(listOf(today, today, daysAgo(1)), today)
        assertEquals(2, stats.currentStreak)
        assertEquals(2, stats.totalDays)
    }

    @Test
    fun `最長記録は過去の連続から求める`() {
        val dates = listOf(daysAgo(20), daysAgo(19), daysAgo(18), daysAgo(17), daysAgo(5), today)
        val stats = PracticeStats.from(dates, today)
        assertEquals(1, stats.currentStreak)
        assertEquals(4, stats.longestStreak)
    }

    @Test
    fun `今月の練習日数は月初からを数え先月分は含めない`() {
        val dates = listOf(
            LocalDate.of(2026, 10, 31),
            LocalDate.of(2026, 11, 1),
            LocalDate.of(2026, 11, 15),
            today
        )
        assertEquals(3, PracticeStats.from(dates, today).daysThisMonth)
    }

    @Test
    fun `未来の日付は集計から除く`() {
        val stats = PracticeStats.from(listOf(today, today.plusDays(1)), today)
        assertEquals(1, stats.currentStreak)
        assertEquals(1, stats.totalDays)
    }

    @Test
    fun `今週の練習日数は月曜からを数え先週分は含めない`() {
        // 2026-11-29 は日曜。今週は 11-23(月)〜11-29(日)
        val dates = listOf(
            LocalDate.of(2026, 11, 22),
            LocalDate.of(2026, 11, 23),
            LocalDate.of(2026, 11, 25),
            LocalDate.of(2026, 11, 25),
            today
        )
        assertEquals(3, PracticeStats.from(dates, today).daysThisWeek)
    }

    @Test
    fun `月曜が基準日なら今週は月曜1日だけを数える`() {
        val monday = LocalDate.of(2026, 11, 30)
        val dates = listOf(today, monday)
        assertEquals(1, PracticeStats.from(dates, monday).daysThisWeek)
    }

    @Test
    fun `今週の先の日付の記録は今週の練習日数に含めない`() {
        // 基準日 11-25(水)。同じ週の 11-27(金) はまだ来ていない
        val wednesday = LocalDate.of(2026, 11, 25)
        val dates = listOf(LocalDate.of(2026, 11, 23), wednesday, LocalDate.of(2026, 11, 27))
        assertEquals(2, PracticeStats.from(dates, wednesday).daysThisWeek)
    }

    @Test
    fun `月をまたぐ週は前月分の日も今週に含める`() {
        // 2026-12-02(水) の週は 11-30(月)〜12-06(日)
        val wednesday = LocalDate.of(2026, 12, 2)
        val stats = PracticeStats.from(listOf(LocalDate.of(2026, 11, 30), wednesday), wednesday)
        assertEquals(2, stats.daysThisWeek)
        assertEquals(1, stats.daysThisMonth)
    }
}
