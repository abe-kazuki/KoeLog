package com.abekazuki.koelog.feature.history.ui

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

/**
 * 履歴画面の期間フィルタ。
 * 週は月曜始まり。範囲は週・月の全体（今日より先の日付も含む）で、両端を含む。
 */
enum class HistoryPeriod(val label: String) {
    ALL("すべて"),
    THIS_WEEK("今週"),
    THIS_MONTH("今月");

    /** [today] を基準にした期間。[ALL] は絞り込まないので null。 */
    fun range(today: LocalDate): ClosedRange<LocalDate>? = when (this) {
        ALL -> null
        THIS_WEEK -> {
            val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            monday..monday.plusDays(6)
        }
        THIS_MONTH -> {
            val month = YearMonth.from(today)
            month.atDay(1)..month.atEndOfMonth()
        }
    }
}
