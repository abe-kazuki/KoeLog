package com.abekazuki.koelog.data.model

import java.time.LocalDateTime

data class Mistake(
    val id: Long = 0,
    val word: String,
    val correctAccent: AccentType,
    val wrongAccent: AccentType,
    val memo: String = "",
    val createdAt: LocalDateTime = LocalDateTime.now()
)
