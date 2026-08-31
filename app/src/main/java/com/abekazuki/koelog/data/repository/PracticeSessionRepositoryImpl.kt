package com.abekazuki.koelog.data.repository

import androidx.room.withTransaction
import com.abekazuki.koelog.data.local.KoeLogDatabase
import com.abekazuki.koelog.data.local.dao.BpmRecordDao
import com.abekazuki.koelog.data.local.dao.MistakeDao
import com.abekazuki.koelog.data.local.dao.PracticeSessionDao
import com.abekazuki.koelog.data.local.entity.BpmRecordEntity
import com.abekazuki.koelog.data.local.entity.MistakeEntity
import com.abekazuki.koelog.data.local.entity.PracticeSessionEntity
import com.abekazuki.koelog.data.local.relation.PracticeSessionWithDetails
import com.abekazuki.koelog.data.model.AccentType
import com.abekazuki.koelog.data.model.BpmHistoryPoint
import com.abekazuki.koelog.data.model.BpmRecord
import com.abekazuki.koelog.data.model.Mistake
import com.abekazuki.koelog.data.model.PracticeSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class PracticeSessionRepositoryImpl(
    private val database: KoeLogDatabase,
    private val sessionDao: PracticeSessionDao,
    private val bpmDao: BpmRecordDao,
    private val mistakeDao: MistakeDao
) : PracticeSessionRepository {

    override fun getAllSessions(): Flow<List<PracticeSession>> =
        sessionDao.getAllWithDetails().map { list -> list.map { it.toDomain() } }

    override fun searchSessions(keyword: String): Flow<List<PracticeSession>> =
        sessionDao.search(keyword).map { list -> list.map { it.toDomain() } }

    override fun getSessionById(id: Long): Flow<PracticeSession?> =
        sessionDao.getByIdWithDetails(id).map { it?.toDomain() }

    override suspend fun addSession(session: PracticeSession) {
        database.withTransaction {
            val sessionId = sessionDao.insert(session.toEntity())
            if (session.bpmRecords.isNotEmpty()) {
                bpmDao.insertAll(session.bpmRecords.map { it.toEntity(sessionId) })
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
        bpmDao.getBpmHistory().map { rows ->
            rows.map { BpmHistoryPoint(exerciseName = it.exerciseName, bpm = it.bpm, date = it.date) }
        }

    private fun PracticeSessionWithDetails.toDomain(): PracticeSession = PracticeSession(
        id = session.id,
        date = session.date,
        warmupMemo = session.warmupMemo,
        readingMemo = session.readingMemo,
        bpmRecords = bpmRecords.map { it.toDomain() },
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

    private fun BpmRecordEntity.toDomain(): BpmRecord = BpmRecord(
        id = id,
        exerciseName = exerciseName,
        bpm = bpm
    )

    private fun BpmRecord.toEntity(sessionId: Long): BpmRecordEntity = BpmRecordEntity(
        id = id,
        sessionId = sessionId,
        exerciseName = exerciseName,
        bpm = bpm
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
