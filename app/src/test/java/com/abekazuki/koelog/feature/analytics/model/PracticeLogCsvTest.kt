package com.abekazuki.koelog.feature.analytics.model

import com.abekazuki.koelog.core.model.AccentType
import com.abekazuki.koelog.core.model.DrillRecord
import com.abekazuki.koelog.core.model.KanaRow
import com.abekazuki.koelog.core.model.Mistake
import com.abekazuki.koelog.core.model.PracticeSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * 14 列・1 件 1 行の明細 CSV のテスト（列と行の形、セッションの並び、エスケープ、ファイル名、境界値）。
 * 計算はテストを先に書く決まりなので、仕様の例をそのまま期待値にしている。
 */
class PracticeLogCsvTest {

    private val bom = "﻿"
    private val crlf = "\r\n"

    private val header = listOf(
        "日付", "種類", "種目名", "BPM", "母音の明瞭さ", "子音の明瞭さ", "響き", "崩れた音",
        "単語", "正しいアクセント", "間違えたアクセント", "明細のメモ",
        "ウォームアップ・滑舌メモ", "音読・気づきメモ"
    ).joinToString(",")

    // createdAt の既定値は now() なので、テストでは固定値を入れて結果をぶれさせない
    private val fixedCreatedAt = LocalDateTime.of(2026, 12, 5, 9, 0)
    private val dec5 = LocalDate.of(2026, 12, 5)

    private fun session(
        id: Long = 1,
        date: LocalDate = dec5,
        warmupMemo: String = "",
        readingMemo: String = "",
        drillRecords: List<DrillRecord> = emptyList(),
        mistakes: List<Mistake> = emptyList(),
        createdAt: LocalDateTime = fixedCreatedAt
    ) = PracticeSession(
        id = id,
        date = date,
        warmupMemo = warmupMemo,
        readingMemo = readingMemo,
        drillRecords = drillRecords,
        mistakes = mistakes,
        createdAt = createdAt
    )

    private fun mistake(
        id: Long = 1,
        word: String = "雨",
        correct: AccentType = AccentType.HEIBAN,
        wrong: AccentType = AccentType.ATAMADAKA,
        memo: String = ""
    ) = Mistake(
        id = id,
        word = word,
        correctAccent = correct,
        wrongAccent = wrong,
        memo = memo,
        createdAt = fixedCreatedAt
    )

    /** 14 セルを数え間違えないよう、期待する行はセルを並べて作る */
    private fun row(vararg cells: String): String {
        assertEquals("期待値の行は 14 セル", 14, cells.size)
        return cells.joinToString(",")
    }

    private fun drillRow(
        date: String = "2026-12-05",
        name: String,
        bpm: String = "",
        vowel: String = "",
        consonant: String = "",
        resonance: String = "",
        weak: String = "",
        memo: String = "",
        warmup: String = "",
        reading: String = ""
    ) = row(date, "種目", name, bpm, vowel, consonant, resonance, weak, "", "", "", memo, warmup, reading)

    private fun mistakeRow(
        date: String = "2026-12-05",
        word: String,
        correct: String = "平板型（0型）",
        wrong: String = "頭高型（1型）",
        memo: String = "",
        warmup: String = "",
        reading: String = ""
    ) = row(date, "間違い", "", "", "", "", "", "", word, correct, wrong, memo, warmup, reading)

    private fun memoOnlyRow(date: String = "2026-12-05", warmup: String = "", reading: String = "") =
        row(date, "メモのみ", "", "", "", "", "", "", "", "", "", "", warmup, reading)

    private fun csvOf(vararg rows: String): String =
        bom + (listOf(header) + rows).joinToString("") { it + crlf }

    /** 囲みや改行を含まない入力のときだけ使う（BOM を外して CRLF で行に分ける） */
    private fun dataLines(csv: String): List<String> =
        csv.removePrefix(bom).removeSuffix(crlf).split(crlf).drop(1)

    // ---- 書式 ----

    @Test
    fun `CSVはBOMで始まる`() {
        val csv = PracticeLogCsv.build(listOf(session()))

        assertTrue(csv.startsWith(bom))
        assertFalse(csv.removePrefix(bom).startsWith(bom))
    }

    @Test
    fun `行の区切りはすべてCRLFで最後の行の後にもCRLFが付く`() {
        val csv = PracticeLogCsv.build(
            listOf(
                session(
                    id = 1,
                    drillRecords = listOf(DrillRecord(id = 1, exerciseName = "外郎売")),
                    mistakes = listOf(mistake(id = 1))
                ),
                session(id = 2, date = LocalDate.of(2026, 12, 6))
            )
        )

        assertTrue(csv.endsWith(crlf))
        val withoutCrlf = csv.replace(crlf, "")
        assertFalse("CRLF 以外の CR が無い", withoutCrlf.contains('\r'))
        assertFalse("CRLF 以外の LF が無い", withoutCrlf.contains('\n'))
        assertEquals(4, csv.split(crlf).size - 1)
    }

    @Test
    fun `見出しは14列の決まった名前と順になる`() {
        val csv = PracticeLogCsv.build(listOf(session()))

        val firstLine = csv.removePrefix(bom).substringBefore(crlf)
        assertEquals(header, firstLine)
        assertEquals(14, firstLine.split(",").size)
    }

    @Test
    fun `0件の一覧はBOMと見出しとCRLFだけになる`() {
        assertEquals(bom + header + crlf, PracticeLogCsv.build(emptyList()))
    }

    // ---- 行 ----

    @Test
    fun `仕様の例どおりに種目2件と間違い1件が3行になる`() {
        val s = session(
            warmupMemo = "口を大きく",
            drillRecords = listOf(
                DrillRecord(id = 1, exerciseName = "外郎売", bpm = 120, vowelClarity = 4, weakSounds = listOf(KanaRow.KA, KanaRow.SA)),
                DrillRecord(id = 2, exerciseName = "早口言葉")
            ),
            mistakes = listOf(mistake(id = 1, memo = "a,b"))
        )

        val expected = bom + header + crlf +
            "2026-12-05,種目,外郎売,120,4,,,カ行・サ行,,,,,口を大きく,\r\n" +
            "2026-12-05,種目,早口言葉,,,,,,,,,,口を大きく,\r\n" +
            "2026-12-05,間違い,,,,,,,雨,平板型（0型）,頭高型（1型）,\"a,b\",口を大きく,\r\n"
        assertEquals(expected, PracticeLogCsv.build(listOf(s)))
    }

    @Test
    fun `種目と間違いの行は種類が順に入りどれも同じ日付とセッションのメモを持つ`() {
        val s = session(
            warmupMemo = "W",
            readingMemo = "R",
            drillRecords = listOf(DrillRecord(id = 1, exerciseName = "外郎売"), DrillRecord(id = 2, exerciseName = "早口言葉")),
            mistakes = listOf(mistake(id = 1))
        )

        val lines = dataLines(PracticeLogCsv.build(listOf(s)))

        assertEquals(3, lines.size)
        assertEquals(listOf("種目", "種目", "間違い"), lines.map { it.split(",")[1] })
        lines.forEach { line ->
            val cells = line.split(",")
            assertEquals("2026-12-05", cells[0])
            assertEquals("W", cells[12])
            assertEquals("R", cells[13])
        }
    }

    @Test
    fun `種目の行は間違いの列が空で間違いの行は種目の列が空になる`() {
        val s = session(
            drillRecords = listOf(
                DrillRecord(
                    id = 1, exerciseName = "外郎売", bpm = 100, vowelClarity = 3, consonantClarity = 2,
                    resonance = 5, weakSounds = listOf(KanaRow.TA), memo = "種目メモ"
                )
            ),
            mistakes = listOf(mistake(id = 1, word = "橋", memo = "間違いメモ"))
        )

        assertEquals(
            csvOf(
                drillRow(name = "外郎売", bpm = "100", vowel = "3", consonant = "2", resonance = "5", weak = "タ行", memo = "種目メモ"),
                mistakeRow(word = "橋", memo = "間違いメモ")
            ),
            PracticeLogCsv.build(listOf(s))
        )
    }

    @Test
    fun `子が無いセッションはメモのみの1行で日付と2つのメモだけを持つ`() {
        val s = session(warmupMemo = "ウォームアップした", readingMemo = "音読した")

        assertEquals(
            csvOf(memoOnlyRow(warmup = "ウォームアップした", reading = "音読した")),
            PracticeLogCsv.build(listOf(s))
        )
    }

    @Test
    fun `どの行もセルが14でIDと作成日時は出てこない`() {
        val createdAt = LocalDateTime.of(2001, 2, 3, 4, 5, 6)
        val sessions = listOf(
            session(
                id = 987654,
                createdAt = createdAt,
                drillRecords = listOf(DrillRecord(id = 987654, exerciseName = "外郎売", bpm = 90)),
                mistakes = listOf(mistake(id = 987654).copy(createdAt = createdAt))
            ),
            session(id = 987655, date = LocalDate.of(2026, 12, 6), createdAt = createdAt)
        )

        val csv = PracticeLogCsv.build(sessions)

        assertFalse(csv.contains("987654"))
        assertFalse(csv.contains("987655"))
        assertFalse(csv.contains("2001-02-03"))
        assertFalse(csv.contains("04:05:06"))
        val lines = dataLines(csv)
        assertEquals(3, lines.size)
        lines.forEach { assertEquals(14, it.split(",").size) }
    }

    // ---- 並び ----

    @Test
    fun `セッションは日付の古い順にyyyy-MM-ddで並ぶ`() {
        val sessions = listOf(
            session(id = 1, date = LocalDate.of(2026, 12, 5)),
            session(id = 2, date = LocalDate.of(2026, 1, 9)),
            session(id = 3, date = LocalDate.of(2025, 11, 30))
        )

        assertEquals(
            csvOf(memoOnlyRow(date = "2025-11-30"), memoOnlyRow(date = "2026-01-09"), memoOnlyRow(date = "2026-12-05")),
            PracticeLogCsv.build(sessions)
        )
    }

    @Test
    fun `同じ日のセッションは作成日時の古い順に並ぶ`() {
        val sessions = listOf(
            session(id = 1, warmupMemo = "夜", createdAt = LocalDateTime.of(2026, 12, 5, 21, 0)),
            session(id = 2, warmupMemo = "朝", createdAt = LocalDateTime.of(2026, 12, 5, 7, 0))
        )

        assertEquals(
            csvOf(memoOnlyRow(warmup = "朝"), memoOnlyRow(warmup = "夜")),
            PracticeLogCsv.build(sessions)
        )
    }

    @Test
    fun `日付と作成日時が同じならIDの小さい順に並ぶ`() {
        val sessions = listOf(
            session(id = 20, warmupMemo = "後"),
            session(id = 3, warmupMemo = "先")
        )

        assertEquals(
            csvOf(memoOnlyRow(warmup = "先"), memoOnlyRow(warmup = "後")),
            PracticeLogCsv.build(sessions)
        )
    }

    @Test
    fun `並びのキーがすべて同じなら入力の順を保つ`() {
        val sessions = listOf(
            session(id = 0, warmupMemo = "1番目"),
            session(id = 0, warmupMemo = "2番目"),
            session(id = 0, warmupMemo = "3番目")
        )

        assertEquals(
            csvOf(memoOnlyRow(warmup = "1番目"), memoOnlyRow(warmup = "2番目"), memoOnlyRow(warmup = "3番目")),
            PracticeLogCsv.build(sessions)
        )
    }

    @Test
    fun `セッション内の種目記録と間違いはそれぞれIDの小さい順に並ぶ`() {
        val s = session(
            drillRecords = listOf(DrillRecord(id = 9, exerciseName = "後の種目"), DrillRecord(id = 2, exerciseName = "先の種目")),
            mistakes = listOf(mistake(id = 8, word = "後の単語"), mistake(id = 1, word = "先の単語"))
        )

        assertEquals(
            csvOf(
                drillRow(name = "先の種目"),
                drillRow(name = "後の種目"),
                mistakeRow(word = "先の単語"),
                mistakeRow(word = "後の単語")
            ),
            PracticeLogCsv.build(listOf(s))
        )
    }

    // ---- 値 ----

    @Test
    fun `アクセントはアプリの表示名で書く`() {
        val s = session(
            mistakes = listOf(
                mistake(id = 1, correct = AccentType.HEIBAN, wrong = AccentType.ATAMADAKA),
                mistake(id = 2, word = "箸", correct = AccentType.ODAKA, wrong = AccentType.NAKADAKA_2)
            )
        )

        assertEquals(
            csvOf(
                mistakeRow(word = "雨", correct = "平板型（0型）", wrong = "頭高型（1型）"),
                mistakeRow(word = "箸", correct = "尾高型", wrong = "中高型（2型）")
            ),
            PracticeLogCsv.build(listOf(s))
        )
    }

    @Test
    fun `崩れた音は表示名を「・」でつなぎ無ければ空になる`() {
        val s = session(
            drillRecords = listOf(
                DrillRecord(id = 1, exerciseName = "外郎売", weakSounds = listOf(KanaRow.KA, KanaRow.SA)),
                DrillRecord(id = 2, exerciseName = "早口言葉", weakSounds = emptyList())
            )
        )

        assertEquals(
            csvOf(drillRow(name = "外郎売", weak = "カ行・サ行"), drillRow(name = "早口言葉", weak = "")),
            PracticeLogCsv.build(listOf(s))
        )
    }

    @Test
    fun `崩れた音は入力が逆順で重複していても五十音の順に1回ずつ書く`() {
        val s = session(
            drillRecords = listOf(
                DrillRecord(id = 1, exerciseName = "外郎売", weakSounds = listOf(KanaRow.SA, KanaRow.KA, KanaRow.SA))
            )
        )

        assertEquals(
            csvOf(drillRow(name = "外郎売", weak = "カ行・サ行")),
            PracticeLogCsv.build(listOf(s))
        )
    }

    @Test
    fun `BPMと3つの評価が未入力なら4セルとも空になる`() {
        val s = session(drillRecords = listOf(DrillRecord(id = 1, exerciseName = "外郎売")))

        val cells = dataLines(PracticeLogCsv.build(listOf(s))).single().split(",")

        assertEquals(listOf("", "", "", ""), cells.subList(3, 7))
    }

    @Test
    fun `BPM120と母音4は数字で書く`() {
        val s = session(
            drillRecords = listOf(
                DrillRecord(id = 1, exerciseName = "外郎売", bpm = 120, vowelClarity = 4, consonantClarity = 1, resonance = 5)
            )
        )

        val cells = dataLines(PracticeLogCsv.build(listOf(s))).single().split(",")

        assertEquals(listOf("120", "4", "1", "5"), cells.subList(3, 7))
    }

    @Test
    fun `BPMが0なら空ではなく0と書く`() {
        val s = session(drillRecords = listOf(DrillRecord(id = 1, exerciseName = "外郎売", bpm = 0)))

        assertEquals(
            csvOf(drillRow(name = "外郎売", bpm = "0")),
            PracticeLogCsv.build(listOf(s))
        )
    }

    // ---- エスケープ ----

    @Test
    fun `カンマを含むメモはダブルクォートで囲む`() {
        val s = session(warmupMemo = "a,b")

        assertEquals(
            csvOf(memoOnlyRow(warmup = "\"a,b\"")),
            PracticeLogCsv.build(listOf(s))
        )
    }

    @Test
    fun `ダブルクォートを含むメモは囲んで中のダブルクォートを重ねる`() {
        val s = session(readingMemo = "彼は\"はい\"と言った")

        assertEquals(
            csvOf(memoOnlyRow(reading = "\"彼は\"\"はい\"\"と言った\"")),
            PracticeLogCsv.build(listOf(s))
        )
    }

    @Test
    fun `LFの改行を含むメモは改行を残したまま囲む`() {
        val s = session(warmupMemo = "1行目\n2行目")

        assertEquals(
            csvOf(memoOnlyRow(warmup = "\"1行目\n2行目\"")),
            PracticeLogCsv.build(listOf(s))
        )
    }

    @Test
    fun `CRLFの改行を含むメモは改行を残したまま囲む`() {
        val s = session(drillRecords = listOf(DrillRecord(id = 1, exerciseName = "外郎売", memo = "1行目\r\n2行目")))

        assertEquals(
            csvOf(drillRow(name = "外郎売", memo = "\"1行目\r\n2行目\"")),
            PracticeLogCsv.build(listOf(s))
        )
    }

    @Test
    fun `CRだけの改行を含むメモは改行を残したまま囲む`() {
        val s = session(mistakes = listOf(mistake(id = 1, memo = "1行目\r2行目")))

        assertEquals(
            csvOf(mistakeRow(word = "雨", memo = "\"1行目\r2行目\"")),
            PracticeLogCsv.build(listOf(s))
        )
    }

    @Test
    fun `読点を含むメモは囲まない`() {
        val s = session(warmupMemo = "速く、正確に")

        assertEquals(
            csvOf(memoOnlyRow(warmup = "速く、正確に")),
            PracticeLogCsv.build(listOf(s))
        )
    }

    @Test
    fun `種目名と単語のカンマも囲む`() {
        val s = session(
            drillRecords = listOf(DrillRecord(id = 1, exerciseName = "外郎売,前半")),
            mistakes = listOf(mistake(id = 1, word = "雨,飴"))
        )

        assertEquals(
            csvOf(drillRow(name = "\"外郎売,前半\""), mistakeRow(word = "\"雨,飴\"")),
            PracticeLogCsv.build(listOf(s))
        )
    }

    @Test
    fun `数式に見えるメモは加工せずそのまま書く`() {
        val s = session(warmupMemo = "=SUM(A1)")

        assertEquals(
            csvOf(memoOnlyRow(warmup = "=SUM(A1)")),
            PracticeLogCsv.build(listOf(s))
        )
    }

    // ---- 守り ----

    @Test
    fun `呼んだあとも入力の一覧と子の一覧は順まで変わらない`() {
        val sessions = arrayListOf(
            session(
                id = 5,
                date = LocalDate.of(2026, 12, 6),
                drillRecords = arrayListOf(DrillRecord(id = 3, exerciseName = "c"), DrillRecord(id = 1, exerciseName = "a")),
                mistakes = arrayListOf(mistake(id = 2, word = "y"), mistake(id = 1, word = "x"))
            ),
            session(id = 4, date = LocalDate.of(2026, 12, 1)),
            session(id = 2, date = LocalDate.of(2026, 12, 6), createdAt = LocalDateTime.of(2026, 12, 6, 6, 0))
        )
        val before = sessions.toList()
        val beforeDrills = sessions.map { it.drillRecords.toList() }
        val beforeMistakes = sessions.map { it.mistakes.toList() }

        PracticeLogCsv.build(sessions)

        assertEquals(before, sessions)
        assertEquals(beforeDrills, sessions.map { it.drillRecords })
        assertEquals(beforeMistakes, sessions.map { it.mistakes })
    }

    @Test
    fun `空文字のメモや空の種目名でも例外にならず空のセルになる`() {
        val s = session(
            warmupMemo = "",
            readingMemo = "",
            drillRecords = listOf(DrillRecord(id = 1, exerciseName = "", memo = "")),
            mistakes = listOf(mistake(id = 1, word = "", memo = ""))
        )

        assertEquals(
            csvOf(drillRow(name = ""), mistakeRow(word = "")),
            PracticeLogCsv.build(listOf(s))
        )
    }

    @Test
    fun `3000行になる入力でも行数が合う`() {
        val start = LocalDate.of(2020, 1, 1)
        val sessions = (0 until 1000).map { i ->
            session(
                id = i.toLong() + 1,
                date = start.plusDays(i.toLong()),
                drillRecords = (1..3).map { j -> DrillRecord(id = j.toLong(), exerciseName = "種目$j", bpm = 100 + j) }
            )
        }

        val lines = dataLines(PracticeLogCsv.build(sessions))

        assertEquals(3000, lines.size)
        assertTrue(lines.first().startsWith("2020-01-01,種目,種目1,101,"))
        assertTrue(lines.last().startsWith("${start.plusDays(999)},種目,種目3,103,"))
    }

    @Test
    fun `ファイル名はkoelog_yyyyMMdd_csvになる`() {
        assertEquals("koelog_20261205.csv", PracticeLogCsv.fileName(LocalDate.of(2026, 12, 5)))
    }
}
