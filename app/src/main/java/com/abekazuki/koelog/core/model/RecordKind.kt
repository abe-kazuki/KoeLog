package com.abekazuki.koelog.core.model

/**
 * 履歴の絞り込みに使う記録の種類。
 * 「その種類の記録を含むセッション」を出すために使う（その種類「だけ」のセッションではない）。
 * DB の表との対応は持たせない（フラグへの変換は Repository だけが行う）。
 */
enum class RecordKind(val label: String) {
    DRILL("滑舌"),
    VOICE("発声"),
    MISTAKE("アクセント間違い")
}
