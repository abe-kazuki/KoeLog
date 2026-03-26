package com.abekazuki.koelog.data.repository

import com.abekazuki.koelog.data.model.AccentType
import com.abekazuki.koelog.data.model.Mistake
import kotlinx.coroutines.flow.Flow

interface MistakeRepository {
    fun getAllMistakes(): Flow<List<Mistake>>
    suspend fun addMistake(mistake: Mistake)
    suspend fun deleteMistake(mistake: Mistake)
    fun countByCorrectAccent(): Flow<List<Pair<AccentType, Int>>>
    fun topMistakeWords(): Flow<List<Pair<String, Int>>>
}
