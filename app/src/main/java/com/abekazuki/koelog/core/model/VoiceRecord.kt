package com.abekazuki.koelog.core.model

/**
 * 発声の種目記録（ロングトーン・腹式呼吸など）。
 * 滑舌の [DrillRecord] とは測るものが違う（BPM ではなく持続秒数、評価の観点も別）ため、別の型にしている。
 */
data class VoiceRecord(
    val id: Long = 0,
    val exerciseName: String,
    /** ロングトーンなどの持続秒数（1〜600） */
    val seconds: Int? = null,
    /** 息の支え（1〜5） */
    val breathSupport: Int? = null,
    /** 声量（1〜5） */
    val volume: Int? = null,
    /** 音程の安定（1〜5） */
    val pitchStability: Int? = null,
    val memo: String = ""
)
