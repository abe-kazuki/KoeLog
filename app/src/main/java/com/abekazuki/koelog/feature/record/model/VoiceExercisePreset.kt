package com.abekazuki.koelog.feature.record.model

/**
 * 発声の種目のプリセット。
 * 滑舌の [defaultExercisePresets] にも「ロングトーン」などがあるが、既存の候補の見え方を変えないよう、そちらは触らず別に持つ。
 */
val voiceExercisePresets = listOf(
    ExercisePreset(name = "ロングトーン"),
    ExercisePreset(name = "腹式呼吸"),
    ExercisePreset(name = "リップロール"),
    ExercisePreset(name = "ハミング")
)
