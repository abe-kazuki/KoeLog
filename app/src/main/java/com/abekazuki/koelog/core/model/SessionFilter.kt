package com.abekazuki.koelog.core.model

import java.time.LocalDate

/**
 * 履歴の絞り込み条件。指定したものはすべて AND で組み合わせる。
 * 条件ごとに取得メソッドを分けると、条件が増えるたびに組み合わせの数だけメソッドが増えるため、1 つにまとめる。
 *
 * @property keyword メモとアクセント間違いの単語への部分一致。空白だけなら絞り込まない
 * @property accentGroup 正しいアクセント型がこの分類に入る間違いを持つセッションに絞る。null なら絞り込まない
 * @property from この日以降（含む）。null なら下限なし
 * @property to この日以前（含む）。null なら上限なし
 * @property recordKind その種類の記録を 1 件以上持つセッションに絞る。null なら絞り込まない
 */
data class SessionFilter(
    val keyword: String = "",
    val accentGroup: AccentGroup? = null,
    val from: LocalDate? = null,
    val to: LocalDate? = null,
    val recordKind: RecordKind? = null
) {
    /** 検索語で絞り込むか。前後の空白は削らずにそのまま検索するので、空白だけかどうかだけを見る */
    val hasKeyword: Boolean get() = keyword.isNotBlank()
}
