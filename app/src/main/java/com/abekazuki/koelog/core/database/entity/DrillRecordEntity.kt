package com.abekazuki.koelog.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "drill_records",
    foreignKeys = [
        ForeignKey(
            entity = PracticeSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId")]
)
data class DrillRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val sessionId: Long,
    val exerciseName: String,
    val bpm: Int? = null,
    val vowelClarity: Int? = null,
    val consonantClarity: Int? = null,
    val resonance: Int? = null,
    val weakSounds: String = "", // KanaRow.name のカンマ区切り
    val memo: String = ""
)
