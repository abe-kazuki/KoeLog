package com.abekazuki.koelog.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "mistakes")
data class MistakeEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val word: String,
    val correctAccentCode: Int,
    val wrongAccentCode: Int,
    val memo: String = "",
    val createdAt: Long // epoch millis
)
