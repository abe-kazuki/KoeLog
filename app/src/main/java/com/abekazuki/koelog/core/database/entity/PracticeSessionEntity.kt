package com.abekazuki.koelog.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(tableName = "practice_sessions")
data class PracticeSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val date: LocalDate,
    val warmupMemo: String = "",
    val readingMemo: String = "",
    val createdAt: Long // epoch millis
)
