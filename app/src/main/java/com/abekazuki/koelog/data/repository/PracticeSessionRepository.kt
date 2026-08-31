package com.abekazuki.koelog.data.repository

import com.abekazuki.koelog.data.model.AccentType
import com.abekazuki.koelog.data.model.BpmHistoryPoint
import com.abekazuki.koelog.data.model.PracticeSession
import kotlinx.coroutines.flow.Flow

interface PracticeSessionRepository {
    fun getAllSessions(): Flow<List<PracticeSession>>
    fun searchSessions(keyword: String): Flow<List<PracticeSession>>
    fun getSessionById(id: Long): Flow<PracticeSession?>
    suspend fun addSession(session: PracticeSession)
    suspend fun deleteSession(session: PracticeSession)
    fun countByCorrectAccent(): Flow<List<Pair<AccentType, Int>>>
    fun topMistakeWords(): Flow<List<Pair<String, Int>>>
    fun getBpmHistory(): Flow<List<BpmHistoryPoint>>
}
