package com.abekazuki.koelog.core.ui.components

import com.abekazuki.koelog.core.model.VoiceRecord

/** 「息4 声3 音5」形式（息の支え・声量・音程の安定）。1つも評価していなければnull。 */
fun VoiceRecord.ratingsLabel(): String? {
    if (breathSupport == null && volume == null && pitchStability == null) return null
    return "息${breathSupport ?: "-"} 声${volume ?: "-"} 音${pitchStability ?: "-"}"
}

/** 一覧チップ用の1行要約（種目名・秒数・評価）。滑舌の [DrillRecord.summary] と同じ並べ方にする */
fun VoiceRecord.summary(): String = listOfNotNull(
    exerciseName,
    seconds?.let { "${it}秒" },
    ratingsLabel()
).joinToString("  ")
