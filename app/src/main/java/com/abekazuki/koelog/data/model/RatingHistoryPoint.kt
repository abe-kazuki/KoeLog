package com.abekazuki.koelog.data.model

import java.time.LocalDate

data class RatingHistoryPoint(
    val date: LocalDate,
    val vowelClarity: Double?,
    val consonantClarity: Double?,
    val resonance: Double?
)
