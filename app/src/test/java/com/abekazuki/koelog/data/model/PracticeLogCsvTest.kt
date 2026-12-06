package com.abekazuki.koelog.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * U1 の最小版（見出し「日付」と日付の 1 列）のテスト。
 * U2 で全列・エスケープのテストに置き換える。
 */
class PracticeLogCsvTest {

    private val bom = "﻿"

    @Test
    fun `CSVはBOMで始まる`() {
        val csv = PracticeLogCsv.build(listOf(PracticeSession(date = LocalDate.of(2026, 12, 5))))

        assertTrue(csv.startsWith(bom))
    }

    @Test
    fun `見出し行は「日付」でCRLFで終わる`() {
        val csv = PracticeLogCsv.build(listOf(PracticeSession(date = LocalDate.of(2026, 12, 5))))

        assertTrue(csv.removePrefix(bom).startsWith("日付\r\n"))
    }

    @Test
    fun `空の一覧はBOMと見出しとCRLFだけになる`() {
        assertEquals("${bom}日付\r\n", PracticeLogCsv.build(emptyList()))
    }

    @Test
    fun `セッションの日付がyyyy-MM-ddで日付の古い順に1行ずつ並ぶ`() {
        val sessions = listOf(
            PracticeSession(date = LocalDate.of(2026, 12, 5)),
            PracticeSession(date = LocalDate.of(2026, 1, 9)),
            PracticeSession(date = LocalDate.of(2026, 11, 30))
        )

        assertEquals(
            "${bom}日付\r\n2026-01-09\r\n2026-11-30\r\n2026-12-05\r\n",
            PracticeLogCsv.build(sessions)
        )
    }

    @Test
    fun `ファイル名はkoelog_yyyyMMdd_csvになる`() {
        assertEquals("koelog_20261205.csv", PracticeLogCsv.fileName(LocalDate.of(2026, 12, 5)))
    }
}
