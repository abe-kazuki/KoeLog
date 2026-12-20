package com.abekazuki.koelog.core.model

import java.time.LocalDate
import java.time.LocalDateTime

data class PracticeSession(
    val id: Long = 0,
    val date: LocalDate,
    val warmupMemo: String = "",
    val readingMemo: String = "",
    val drillRecords: List<DrillRecord> = emptyList(),
    val mistakes: List<Mistake> = emptyList(),
    val createdAt: LocalDateTime = LocalDateTime.now(),
    val voiceRecords: List<VoiceRecord> = emptyList()
)
