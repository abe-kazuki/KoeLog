package com.abekazuki.koelog.data.model

import java.time.LocalDate
import java.time.LocalDateTime

data class PracticeSession(
    val id: Long = 0,
    val date: LocalDate,
    val warmupMemo: String = "",
    val readingMemo: String = "",
    val bpmRecords: List<BpmRecord> = emptyList(),
    val mistakes: List<Mistake> = emptyList(),
    val createdAt: LocalDateTime = LocalDateTime.now()
)
