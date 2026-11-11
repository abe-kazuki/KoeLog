package com.abekazuki.koelog.data.model

data class DrillRecord(
    val id: Long = 0,
    val exerciseName: String,
    val bpm: Int? = null,
    val vowelClarity: Int? = null,
    val consonantClarity: Int? = null,
    val resonance: Int? = null,
    val weakSounds: List<KanaRow> = emptyList(),
    val memo: String = ""
)
