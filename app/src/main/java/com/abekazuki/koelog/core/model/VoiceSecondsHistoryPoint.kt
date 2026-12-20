package com.abekazuki.koelog.core.model

import java.time.LocalDate

/** 発声の記録で、秒数を入れたもの1件分（秒数の推移のグラフ用） */
data class VoiceSecondsHistoryPoint(
    val exerciseName: String,
    val seconds: Int,
    val date: LocalDate
)
