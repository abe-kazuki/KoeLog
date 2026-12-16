package com.abekazuki.koelog.data.repository

import androidx.room.withTransaction
import com.abekazuki.koelog.core.database.KoeLogDatabase
import com.abekazuki.koelog.core.database.dao.DrillRecordDao
import com.abekazuki.koelog.core.database.dao.MistakeDao
import com.abekazuki.koelog.core.database.dao.PracticeSessionDao
import com.abekazuki.koelog.core.database.entity.DrillRecordEntity
import com.abekazuki.koelog.core.database.entity.MistakeEntity
import com.abekazuki.koelog.core.database.entity.PracticeSessionEntity
import com.abekazuki.koelog.core.database.relation.PracticeSessionWithDetails
import com.abekazuki.koelog.data.model.AccentType
import com.abekazuki.koelog.data.model.BpmHistoryPoint
import com.abekazuki.koelog.data.model.DrillRecord
import com.abekazuki.koelog.data.model.ItemChanges
import com.abekazuki.koelog.data.model.KanaRow
import com.abekazuki.koelog.data.model.LikeEscape
import com.abekazuki.koelog.data.model.Mistake
import com.abekazuki.koelog.data.model.PracticeSession
import com.abekazuki.koelog.data.model.RatingHistoryPoint
import com.abekazuki.koelog.data.model.SessionChanges
import com.abekazuki.koelog.data.model.SessionFilter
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

    override fun getFilteredSessions(filter: SessionFilter): Flow<List<PracticeSession>> =
        sessionDao.getFilteredWithDetails(
            keyword = if (filter.hasKeyword) LikeEscape.escape(filter.keyword) else null,
            filterByAccent = filter.accentGroup != null,
            // 型コードへの変換はここだけで行い、UI と ViewModel は AccentGroup だけを扱う
            accentCodes = filter.accentGroup?.types?.map { it.code }.orEmpty(),
            from = filter.from,
            to = filter.to
        ).map { list -> list.map { it.toDomain() } }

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

    override suspend fun updateSession(session: PracticeSession) {
        database.withTransaction {
            val before = sessionDao.findByIdWithDetails(session.id)?.toDomain()
                ?: throw SessionNotFoundException(session.id)
            val changes = SessionChanges.between(before, session)

            val updated = sessionDao.updateContent(
                id = session.id,
                date = session.date,
                warmupMemo = session.warmupMemo,
                readingMemo = session.readingMemo
            )
            check(updated == 1) { "記録を更新できなかった: ${session.id}" }
            applyDrillRecordChanges(session.id, changes.drillRecords)
            applyMistakeChanges(session.id, changes.mistakes)
        }
    }

    private suspend fun applyDrillRecordChanges(sessionId: Long, changes: ItemChanges<DrillRecord>) {
        if (changes.toDeleteIds.isNotEmpty()) {
            val deleted = drillDao.deleteByIds(sessionId, changes.toDeleteIds)
            check(deleted == changes.toDeleteIds.size) { "種目記録を削除できなかった: ${changes.toDeleteIds}" }
        }
        changes.toUpdate.map { it.toEntity(sessionId) }.forEach { entity ->
            val updated = drillDao.updateContent(
                sessionId = sessionId,
                id = entity.id,
                exerciseName = entity.exerciseName,
                bpm = entity.bpm,
                vowelClarity = entity.vowelClarity,
                consonantClarity = entity.consonantClarity,
                resonance = entity.resonance,
                weakSounds = entity.weakSounds,
                memo = entity.memo
            )
            check(updated == 1) { "種目記録を更新できなかった: ${entity.id}" }
        }
        if (changes.toInsert.isNotEmpty()) {
            drillDao.insertAll(changes.toInsert.map { it.toEntity(sessionId) })
        }
    }

    private suspend fun applyMistakeChanges(sessionId: Long, changes: ItemChanges<Mistake>) {
        if (changes.toDeleteIds.isNotEmpty()) {
            val deleted = mistakeDao.deleteByIds(sessionId, changes.toDeleteIds)
            check(deleted == changes.toDeleteIds.size) { "間違いを削除できなかった: ${changes.toDeleteIds}" }
        }
        changes.toUpdate.map { it.toEntity(sessionId) }.forEach { entity ->
            val updated = mistakeDao.updateContent(
                sessionId = sessionId,
                id = entity.id,
                word = entity.word,
                correctAccentCode = entity.correctAccentCode,
                wrongAccentCode = entity.wrongAccentCode,
                memo = entity.memo
            )
            check(updated == 1) { "間違いを更新できなかった: ${entity.id}" }
        }
        if (changes.toInsert.isNotEmpty()) {
            mistakeDao.insertAll(changes.toInsert.map { it.toEntity(sessionId) })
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
        // @Relation の取得順は保証されないので、追加した順（ID順）に並べる
        drillRecords = drillRecords.sortedBy { it.id }.map { it.toDomain() },
        mistakes = mistakes.sortedBy { it.id }.map { it.toDomain() },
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
