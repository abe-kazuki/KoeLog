package com.abekazuki.koelog.screenshot

import com.abekazuki.koelog.core.data.PracticeSessionRepository
import com.abekazuki.koelog.core.model.AccentType
import com.abekazuki.koelog.core.model.BpmHistoryPoint
import com.abekazuki.koelog.core.model.KanaRow
import com.abekazuki.koelog.core.model.PracticeSession
import com.abekazuki.koelog.core.model.RatingHistoryPoint
import com.abekazuki.koelog.core.model.RecordKind
import com.abekazuki.koelog.core.model.SessionFilter
import com.abekazuki.koelog.core.model.VoiceSecondsHistoryPoint
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import java.time.LocalDate

/**
 * スクショの差分テスト用の Repository。持っているセッションから、各画面が読む値を素朴に計算して返す。
 * DAO の細かい挙動（絞り込み・並び順の細部）までは真似しない。画面の見た目を固定するためのもの。
 * Repository にメソッドを足したら、ここにも足す。
 */
class ScreenshotFakeRepository(
    private val sessions: List<PracticeSession> = emptyList()
) : PracticeSessionRepository {

    private val newestFirst get() = sessions.sortedWith(compareByDescending<PracticeSession> { it.date }.thenByDescending { it.id })
    private val oldestFirst get() = sessions.sortedWith(compareBy<PracticeSession> { it.date }.thenBy { it.id })

    override fun getAllSessions(): Flow<List<PracticeSession>> = flowOf(newestFirst)
    /** 記録の種類だけはメモリ上で絞る（種類チップを選んだ画面を撮るため）。ほかの条件は無視する */
    override fun getFilteredSessions(filter: SessionFilter): Flow<List<PracticeSession>> = flowOf(
        newestFirst.filter { session ->
            when (filter.recordKind) {
                null -> true
                RecordKind.DRILL -> session.drillRecords.isNotEmpty()
                RecordKind.VOICE -> session.voiceRecords.isNotEmpty()
                RecordKind.MISTAKE -> session.mistakes.isNotEmpty()
            }
        }
    )
    override fun getSessionById(id: Long): Flow<PracticeSession?> = flowOf(sessions.firstOrNull { it.id == id })
    override suspend fun addSession(session: PracticeSession) = Unit
    override suspend fun updateSession(session: PracticeSession) = Unit
    override suspend fun deleteSession(session: PracticeSession) = Unit

    override fun countByCorrectAccent(): Flow<List<Pair<AccentType, Int>>> = flowOf(
        sessions.flatMap { it.mistakes }.groupingBy { it.correctAccent }.eachCount()
            .toList().sortedByDescending { it.second }
    )

    override fun topMistakeWords(): Flow<List<Pair<String, Int>>> = flowOf(
        sessions.flatMap { it.mistakes }.groupingBy { it.word }.eachCount()
            .toList().sortedByDescending { it.second }
    )

    override fun getBpmHistory(): Flow<List<BpmHistoryPoint>> = flowOf(
        oldestFirst.flatMap { s -> s.drillRecords.mapNotNull { d -> d.bpm?.let { BpmHistoryPoint(d.exerciseName, it, s.date) } } }
    )

    override fun getBestBpmByExercise(): Flow<Map<String, Int>> = flowOf(
        sessions.flatMap { it.drillRecords }.filter { it.bpm != null }
            .groupBy { it.exerciseName }.mapValues { (_, list) -> list.maxOf { it.bpm!! } }
    )

    override fun getRatingHistory(): Flow<List<RatingHistoryPoint>> = flowOf(
        oldestFirst.filter { it.drillRecords.isNotEmpty() }.map { s ->
            fun avg(values: List<Int?>) = values.filterNotNull().takeIf { it.isNotEmpty() }?.average()
            RatingHistoryPoint(
                date = s.date,
                vowelClarity = avg(s.drillRecords.map { it.vowelClarity }),
                consonantClarity = avg(s.drillRecords.map { it.consonantClarity }),
                resonance = avg(s.drillRecords.map { it.resonance })
            )
        }
    )

    override fun getWeakSoundCounts(): Flow<List<Pair<KanaRow, Int>>> = flowOf(
        sessions.flatMap { it.drillRecords }.flatMap { it.weakSounds }.groupingBy { it }.eachCount()
            .toList().sortedByDescending { it.second }
    )

    override fun getExerciseNames(): Flow<List<String>> = flowOf(
        sessions.flatMap { it.drillRecords }.map { it.exerciseName }.distinct()
    )

    override fun getPracticeDates(): Flow<List<LocalDate>> = flowOf(
        sessions.map { it.date }.distinct().sortedDescending()
    )

    override fun getVoiceSecondsHistory(): Flow<List<VoiceSecondsHistoryPoint>> = flowOf(
        oldestFirst.flatMap { s -> s.voiceRecords.mapNotNull { v -> v.seconds?.let { VoiceSecondsHistoryPoint(v.exerciseName, it, s.date) } } }
    )
}
