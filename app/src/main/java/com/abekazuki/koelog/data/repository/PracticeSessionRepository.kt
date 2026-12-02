package com.abekazuki.koelog.data.repository

import com.abekazuki.koelog.data.model.AccentType
import com.abekazuki.koelog.data.model.BpmHistoryPoint
import com.abekazuki.koelog.data.model.KanaRow
import com.abekazuki.koelog.data.model.PracticeSession
import com.abekazuki.koelog.data.model.RatingHistoryPoint
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface PracticeSessionRepository {
    fun getAllSessions(): Flow<List<PracticeSession>>
    fun searchSessions(keyword: String): Flow<List<PracticeSession>>
    /** [from]〜[to]（両端を含む）の日付のセッション */
    fun getSessionsBetween(from: LocalDate, to: LocalDate): Flow<List<PracticeSession>>
    fun searchSessionsBetween(keyword: String, from: LocalDate, to: LocalDate): Flow<List<PracticeSession>>
    fun getSessionById(id: Long): Flow<PracticeSession?>
    suspend fun addSession(session: PracticeSession)
    /**
     * [session] の内容で保存済みの記録を更新する。変わったものだけを反映し、ID と作成日時は変えない。
     * 失敗したときは何も変わらない。
     *
     * @throws SessionNotFoundException 記録が無いとき（作り直さない）
     */
    suspend fun updateSession(session: PracticeSession)
    suspend fun deleteSession(session: PracticeSession)
    fun countByCorrectAccent(): Flow<List<Pair<AccentType, Int>>>
    fun topMistakeWords(): Flow<List<Pair<String, Int>>>
    fun getBpmHistory(): Flow<List<BpmHistoryPoint>>
    /** 種目名 → これまでの最高BPM（自己ベスト） */
    fun getBestBpmByExercise(): Flow<Map<String, Int>>
    fun getRatingHistory(): Flow<List<RatingHistoryPoint>>
    fun getWeakSoundCounts(): Flow<List<Pair<KanaRow, Int>>>
    fun getExerciseNames(): Flow<List<String>>
    fun getPracticeDates(): Flow<List<LocalDate>>
}
