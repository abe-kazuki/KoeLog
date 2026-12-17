package com.abekazuki.koelog.feature.analytics.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

/**
 * 分析画面向けの練習継続の指標。
 * 日数はセッション数ではなく「練習した日」の数で数える（1日に複数セッションあっても1日）。
 * 今週は月曜始まり（履歴画面の期間フィルタと同じ）。
 */
data class PracticeStats(
    val currentStreak: Int,
    val longestStreak: Int,
    val daysThisWeek: Int,
    val daysThisMonth: Int,
    val totalDays: Int
) {
    companion object {
        val EMPTY = PracticeStats(
            currentStreak = 0,
            longestStreak = 0,
            daysThisWeek = 0,
            daysThisMonth = 0,
            totalDays = 0
        )

        /**
         * @param practiceDates 練習した日（重複・順不同可）
         * @param today 基準日。今日まだ練習していなくても、昨日まで続いていれば連続記録は途切れていない扱い。
         *              未来の日付（DatePickerで先の日を選んだ記録）は集計から除く
         */
        fun from(practiceDates: Collection<LocalDate>, today: LocalDate): PracticeStats {
            val days = practiceDates.filter { !it.isAfter(today) }.toSortedSet()
            if (days.isEmpty()) return EMPTY

            var longest = 0
            var run = 0
            var previous: LocalDate? = null
            for (day in days) {
                run = if (previous?.plusDays(1) == day) run + 1 else 1
                longest = maxOf(longest, run)
                previous = day
            }

            var cursor = if (today in days) today else today.minusDays(1)
            var current = 0
            while (cursor in days) {
                current++
                cursor = cursor.minusDays(1)
            }

            val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val thisMonth = YearMonth.from(today)
            return PracticeStats(
                currentStreak = current,
                longestStreak = longest,
                daysThisWeek = days.count { !it.isBefore(monday) },
                daysThisMonth = days.count { YearMonth.from(it) == thisMonth },
                totalDays = days.size
            )
        }
    }
}
