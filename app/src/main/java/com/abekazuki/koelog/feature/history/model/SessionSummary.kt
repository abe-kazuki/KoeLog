package com.abekazuki.koelog.feature.history.model

import com.abekazuki.koelog.core.model.PracticeSession

/**
 * 履歴詳細画面の上部に出す、1セッション分の練習量のまとめ。
 * 数えるのは開いているセッションだけ（同じ日付の別セッションは合算しない）。
 */
data class SessionSummary(
    /** 種目記録の件数。同じ種目を2回記録したら2と数える（種目名の重複は除かない） */
    val drillCount: Int,
    /** アクセント間違いの件数 */
    val mistakeCount: Int,
    /** 発声の記録の件数。滑舌の種目数（[drillCount]）とは別に数える */
    val voiceCount: Int = 0
) {
    companion object {
        fun from(session: PracticeSession): SessionSummary = SessionSummary(
            drillCount = session.drillRecords.size,
            mistakeCount = session.mistakes.size,
            voiceCount = session.voiceRecords.size
        )
    }
}
