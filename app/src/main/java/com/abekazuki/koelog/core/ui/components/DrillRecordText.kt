package com.abekazuki.koelog.core.ui.components

import com.abekazuki.koelog.core.model.DrillRecord

/** 「母4 子3 響5」形式。1つも評価していなければnull。 */
fun DrillRecord.ratingsLabel(): String? {
    if (vowelClarity == null && consonantClarity == null && resonance == null) return null
    return "母${vowelClarity ?: "-"} 子${consonantClarity ?: "-"} 響${resonance ?: "-"}"
}

/** 「苦手: ナ行・タ行」形式。なければnull。 */
fun DrillRecord.weakSoundsLabel(): String? {
    if (weakSounds.isEmpty()) return null
    return "苦手: " + weakSounds.joinToString("・") { it.displayName.take(2) }
}

/** 一覧チップ用の1行要約（種目名・BPM・評価・苦手な音） */
fun DrillRecord.summary(): String = listOfNotNull(
    exerciseName,
    bpm?.let { "${it}bpm" },
    ratingsLabel(),
    weakSoundsLabel()
).joinToString("  ")
