package com.abekazuki.koelog.data.repository

import androidx.room.withTransaction
import com.abekazuki.koelog.data.local.KoeLogDatabase
import com.abekazuki.koelog.data.local.dao.DrillRecordDao
import com.abekazuki.koelog.data.local.dao.MistakeDao
import com.abekazuki.koelog.data.local.dao.PracticeSessionDao
import com.abekazuki.koelog.data.local.entity.DrillRecordEntity
import com.abekazuki.koelog.data.local.entity.MistakeEntity
import com.abekazuki.koelog.data.local.entity.PracticeSessionEntity
import com.abekazuki.koelog.data.local.relation.PracticeSessionWithDetails
import com.abekazuki.koelog.data.model.AccentType
import com.abekazuki.koelog.data.model.BpmHistoryPoint
import com.abekazuki.koelog.data.model.DrillRecord
import com.abekazuki.koelog.data.model.KanaRow
import com.abekazuki.koelog.data.model.Mistake
import com.abekazuki.koelog.data.model.PracticeSession
import com.abekazuki.koelog.data.model.RatingHistoryPoint
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class PracticeSessionRepositoryImpl(
    private val database: KoeLogDatabase,
    private val sessionDao: PracticeSessionDao,
    private val drillDao: DrillRecordDao,
    private val mistakeDao: MistakeDao
) : PracticeSessionRepository {

    override fun getAllSessions(): Flow<List<PracticeSession>> =
        sessionDao.getAllWithDetails().map { list -> list.map { it.toDomain() } }

    override fun searchSessions(keyword: String): Flow<List<PracticeSession>> =
        sessionDao.search(keyword).map { list -> list.map { it.toDomain() } }

    override fun getSessionsBetween(from: LocalDate, to: LocalDate): Flow<List<PracticeSession>> =
        sessionDao.getBetweenWithDetails(from, to).map { list -> list.map { it.toDomain() } }

    override fun searchSessionsBetween(
        keyword: String,
        from: LocalDate,
        to: LocalDate
    ): Flow<List<PracticeSession>> =
        sessionDao.searchBetween(keyword, from, to).map { list -> list.map { it.toDomain() } }

    override fun getSessionById(id: Long): Flow<PracticeSession?> =
        sessionDao.getByIdWithDetails(id).map { it?.toDomain() }

    override suspend fun addSession(session: PracticeSession) {
        database.withTransaction {
            val sessionId = sessionDao.insert(session.toEntity())
            if (session.drillRecords.isNotEmpty()) {
                drillDao.insertAll(session.drillRecords.map { it.toEntity(sessionId) })
            }
            if (session.mistakes.isNotEmpty()) {
                mistakeDao.insertAll(session.mistakes.map { it.toEntity(sessionId) })
            }
        }
    }

    override suspend fun deleteSession(session: PracticeSession) {
        sessionDao.delete(session.toEntity())
    }

    override fun countByCorrectAccent(): Flow<List<Pair<AccentType, Int>>> =
        mistakeDao.countByCorrectAccent().map { counts ->
            counts.map { AccentType.fromCode(it.accentCode) to it.count }
        }

    override fun topMistakeWords(): Flow<List<Pair<String, Int>>> =
        mistakeDao.topMistakeWords().map { words ->
            words.map { it.word to it.count }
        }

    override fun getBpmHistory(): Flow<List<BpmHistoryPoint>> =
        drillDao.getBpmHistory().map { rows ->
            rows.map { BpmHistoryPoint(exerciseName = it.exerciseName, bpm = it.bpm, date = it.date) }
        }

    override fun getBestBpmByExercise(): Flow<Map<String, Int>> =
        drillDao.getBestBpmByExercise().map { rows ->
            rows.associate { it.exerciseName to it.bestBpm }
        }

    override fun getRatingHistory(): Flow<List<RatingHistoryPoint>> =
        drillDao.getRatingHistory().map { rows ->
            rows.map {
                RatingHistoryPoint(
                    date = it.date,
                    vowelClarity = it.vowelClarity,
                    consonantClarity = it.consonantClarity,
                    resonance = it.resonance
                )
            }
        }

    override fun getWeakSoundCounts(): Flow<List<Pair<KanaRow, Int>>> =
        drillDao.getAllWeakSounds().map { rows ->
            rows.flatMap { it.toKanaRows() }
                .groupingBy { it }
                .eachCount()
                .toList()
                .sortedByDescending { it.second }
        }

    override fun getExerciseNames(): Flow<List<String>> = drillDao.getExerciseNames()

    override fun getPracticeDates(): Flow<List<LocalDate>> = sessionDao.getPracticeDates()

    private fun PracticeSessionWithDetails.toDomain(): PracticeSession = PracticeSession(
        id = session.id,
        date = session.date,
        warmupMemo = session.warmupMemo,
        readingMemo = session.readingMemo,
        drillRecords = drillRecords.map { it.toDomain() },
        mistakes = mistakes.map { it.toDomain() },
        createdAt = LocalDateTime.ofInstant(
            Instant.ofEpochMilli(session.createdAt),
            ZoneId.systemDefault()
        )
    )

    private fun PracticeSession.toEntity(): PracticeSessionEntity = PracticeSessionEntity(
        id = id,
        date = date,
        warmupMemo = warmupMemo,
        readingMemo = readingMemo,
        createdAt = createdAt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    )

    private fun String.toKanaRows(): List<KanaRow> =
        split(",").mapNotNull { KanaRow.fromName(it) }

    private fun DrillRecordEntity.toDomain(): DrillRecord = DrillRecord(
        id = id,
        exerciseName = exerciseName,
        bpm = bpm,
        vowelClarity = vowelClarity,
        consonantClarity = consonantClarity,
        resonance = resonance,
        weakSounds = weakSounds.toKanaRows(),
        memo = memo
    )

    private fun DrillRecord.toEntity(sessionId: Long): DrillRecordEntity = DrillRecordEntity(
        id = id,
        sessionId = sessionId,
        exerciseName = exerciseName,
        bpm = bpm,
        vowelClarity = vowelClarity,
        consonantClarity = consonantClarity,
        resonance = resonance,
        weakSounds = weakSounds.joinToString(",") { it.name },
        memo = memo
    )

    private fun MistakeEntity.toDomain(): Mistake = Mistake(
        id = id,
        word = word,
        correctAccent = AccentType.fromCode(correctAccentCode),
        wrongAccent = AccentType.fromCode(wrongAccentCode),
        memo = memo,
        createdAt = LocalDateTime.ofInstant(
            Instant.ofEpochMilli(createdAt),
            ZoneId.systemDefault()
        )
    )

    private fun Mistake.toEntity(sessionId: Long): MistakeEntity = MistakeEntity(
        id = id,
        sessionId = sessionId,
        word = word,
        correctAccentCode = correctAccent.code,
        wrongAccentCode = wrongAccent.code,
        memo = memo,
        createdAt = createdAt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    )
}
