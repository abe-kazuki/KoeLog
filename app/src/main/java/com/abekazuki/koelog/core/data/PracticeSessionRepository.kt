package com.abekazuki.koelog.core.data

import com.abekazuki.koelog.core.model.AccentType
import com.abekazuki.koelog.core.model.BpmHistoryPoint
import com.abekazuki.koelog.core.model.KanaRow
import com.abekazuki.koelog.core.model.PracticeSession
import com.abekazuki.koelog.core.model.RatingHistoryPoint
import com.abekazuki.koelog.core.model.SessionFilter
import com.abekazuki.koelog.core.model.VoiceSecondsHistoryPoint
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface PracticeSessionRepository {
    fun getAllSessions(): Flow<List<PracticeSession>>
    /** [filter] の条件をすべて満たすセッション。日付の新しい順、同じ日なら作成日時の新しい順 */
    fun getFilteredSessions(filter: SessionFilter): Flow<List<PracticeSession>>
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
    /** 秒数を入れた発声の記録。練習日の古い順、同じ日の中は追加した順 */
    fun getVoiceSecondsHistory(): Flow<List<VoiceSecondsHistoryPoint>>
}
