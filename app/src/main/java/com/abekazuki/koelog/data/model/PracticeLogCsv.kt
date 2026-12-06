package com.abekazuki.koelog.data.model

import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * 練習記録を CSV の文字列にする純粋関数。
 *
 * U1 は入口の形を決める最小版（見出し「日付」と日付の 1 列）。
 * 全列とエスケープは U2 で中身だけを置き換える（形は変えない）。
 */
object PracticeLogCsv {

    /** Excel が UTF-8 と判断できるよう先頭に付ける */
    private const val BOM = "﻿"

    /** RFC 4180 に合わせて CRLF で区切る */
    private const val LINE_END = "\r\n"

    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val fileDateFormatter = DateTimeFormatter.ofPattern("yyyyMMdd")

    /** [sessions] を日付の古い順に並べた CSV の全文。空でも見出し行は出す */
    fun build(sessions: List<PracticeSession>): String = buildString {
        append(BOM)
        append("日付").append(LINE_END)
        sessions.sortedBy { it.date }.forEach { session ->
            append(session.date.format(dateFormatter)).append(LINE_END)
        }
    }

    /** 書き出したファイルの名前。例: 2026-12-05 → `koelog_20261205.csv` */
    fun fileName(date: LocalDate): String = "koelog_${date.format(fileDateFormatter)}.csv"
}
