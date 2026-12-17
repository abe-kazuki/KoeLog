package com.abekazuki.koelog.feature.analytics.model

import com.abekazuki.koelog.core.model.KanaRow
import com.abekazuki.koelog.core.model.PracticeSession
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * 練習記録を CSV の文字列にする純粋関数。
 *
 * 表計算ソフトで絞り込みやすいよう、種目記録・間違いを 1 件 1 行にした 14 列の明細形式にする。
 * 子が無いセッションもメモを失わないよう「メモのみ」の 1 行にする。
 * Android や DB に依存させず、ユニットテストだけで仕様を確かめられるようにしている。
 */
object PracticeLogCsv {

    /** Excel が UTF-8 と判断できるよう先頭に付ける */
    private const val BOM = "﻿"

    /** RFC 4180 に合わせて CRLF で区切る */
    private const val LINE_END = "\r\n"

    private const val KIND_DRILL = "種目"
    private const val KIND_MISTAKE = "間違い"
    private const val KIND_MEMO_ONLY = "メモのみ"

    /** 見出しの順がそのまま各行のセルの順になる。ID と作成日時は並び順にだけ使い、列にしない */
    private val HEADER = listOf(
        "日付", "種類", "種目名", "BPM", "母音の明瞭さ", "子音の明瞭さ", "響き", "崩れた音",
        "単語", "正しいアクセント", "間違えたアクセント", "明細のメモ",
        "ウォームアップ・滑舌メモ", "音読・気づきメモ"
    )

    // 端末の言語や地域の設定に左右されない固定の書式にする
    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val fileDateFormatter = DateTimeFormatter.ofPattern("yyyyMMdd")

    /**
     * [sessions] を日付 → 作成日時 → ID の古い順に並べた CSV の全文。空でも見出し行は出す。
     * 入力の並び順には頼らず、受け取った一覧も変えない（並べ替えは新しい一覧で行う）。
     */
    fun build(sessions: List<PracticeSession>): String {
        val sb = StringBuilder()
        sb.append(BOM)
        appendLine(sb, HEADER)
        // sortedWith は安定ソートなので、キーがすべて同じ（保存前の ID 0 など）なら入力の順を保つ
        sessions
            .sortedWith(compareBy({ it.date }, { it.createdAt }, { it.id }))
            .forEach { appendSession(sb, it) }
        return sb.toString()
    }

    /** 書き出したファイルの名前。例: 2026-12-05 → `koelog_20261205.csv` */
    fun fileName(date: LocalDate): String = "koelog_${date.format(fileDateFormatter)}.csv"

    private fun appendSession(sb: StringBuilder, session: PracticeSession) {
        val date = session.date.format(dateFormatter)
        if (session.drillRecords.isEmpty() && session.mistakes.isEmpty()) {
            appendLine(
                sb,
                listOf(date, KIND_MEMO_ONLY, "", "", "", "", "", "", "", "", "", "", session.warmupMemo, session.readingMemo)
            )
            return
        }
        session.drillRecords.sortedBy { it.id }.forEach { drill ->
            appendLine(
                sb,
                listOf(
                    date, KIND_DRILL, drill.exerciseName,
                    number(drill.bpm), number(drill.vowelClarity), number(drill.consonantClarity), number(drill.resonance),
                    weakSounds(drill.weakSounds),
                    "", "", "",
                    drill.memo, session.warmupMemo, session.readingMemo
                )
            )
        }
        session.mistakes.sortedBy { it.id }.forEach { mistake ->
            appendLine(
                sb,
                listOf(
                    date, KIND_MISTAKE, "", "", "", "", "", "",
                    mistake.word, mistake.correctAccent.displayName, mistake.wrongAccent.displayName,
                    mistake.memo, session.warmupMemo, session.readingMemo
                )
            )
        }
    }

    /** 未入力は空、0 は「0」と書いて未入力と区別する */
    private fun number(value: Int?): String = value?.toString() ?: ""

    /** 選んだ順に左右されず同じ記録がいつも同じセルになるよう、五十音の行の順・重複なしにする */
    private fun weakSounds(rows: List<KanaRow>): String =
        KanaRow.entries.filter { it in rows }.joinToString("・") { it.displayName }

    private fun appendLine(sb: StringBuilder, cells: List<String>) {
        cells.forEachIndexed { i, cell ->
            if (i > 0) sb.append(',')
            sb.append(escape(cell))
        }
        sb.append(LINE_END)
    }

    /**
     * RFC 4180: カンマ・ダブルクォート・CR・LF を含むセルだけ囲み、中の " を "" にする。
     * 列がずれないための唯一の加工で、数式に見える値などほかの加工はしない（値をそのまま残す）。
     */
    private fun escape(value: String): String =
        if (value.any { it == ',' || it == '"' || it == '\r' || it == '\n' }) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }
}
