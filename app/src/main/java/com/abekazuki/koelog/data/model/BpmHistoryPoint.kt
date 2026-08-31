package com.abekazuki.koelog.data.model

import java.time.LocalDate

data class BpmHistoryPoint(
    val exerciseName: String,
    val bpm: Int,
    val date: LocalDate
)
