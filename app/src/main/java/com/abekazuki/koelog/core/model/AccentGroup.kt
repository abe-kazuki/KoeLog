package com.abekazuki.koelog.core.model

/**
 * 履歴の絞り込みに使うアクセント型の分類。
 * 中高型は 2〜5 型を個別に選ぶほど細かく分けず、1 つにまとめる。
 * DB のコードは持たせない（コードへの変換は Repository だけが行う）。
 */
enum class AccentGroup(val label: String, val types: Set<AccentType>) {
    HEIBAN("平板型", setOf(AccentType.HEIBAN)),
    ATAMADAKA("頭高型", setOf(AccentType.ATAMADAKA)),
    NAKADAKA(
        "中高型",
        setOf(AccentType.NAKADAKA_2, AccentType.NAKADAKA_3, AccentType.NAKADAKA_4, AccentType.NAKADAKA_5)
    ),
    ODAKA("尾高型", setOf(AccentType.ODAKA))
}
