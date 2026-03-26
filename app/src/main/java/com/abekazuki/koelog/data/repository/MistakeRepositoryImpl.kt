package com.abekazuki.koelog.data.repository

import com.abekazuki.koelog.data.local.dao.MistakeDao
import com.abekazuki.koelog.data.local.entity.MistakeEntity
import com.abekazuki.koelog.data.model.AccentType
import com.abekazuki.koelog.data.model.Mistake
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class MistakeRepositoryImpl(
    private val dao: MistakeDao
) : MistakeRepository {

    override fun getAllMistakes(): Flow<List<Mistake>> =
        dao.getAllMistakes().map { entities ->
            entities.map { it.toDomain() }
        }

    override suspend fun addMistake(mistake: Mistake) {
        dao.insert(mistake.toEntity())
    }

    override suspend fun deleteMistake(mistake: Mistake) {
        dao.delete(mistake.toEntity())
    }

    override fun countByCorrectAccent(): Flow<List<Pair<AccentType, Int>>> =
        dao.countByCorrectAccent().map { counts ->
            counts.map { AccentType.fromCode(it.accentCode) to it.count }
        }

    override fun topMistakeWords(): Flow<List<Pair<String, Int>>> =
        dao.topMistakeWords().map { words ->
            words.map { it.word to it.count }
        }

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

    private fun Mistake.toEntity(): MistakeEntity = MistakeEntity(
        id = id,
        word = word,
        correctAccentCode = correctAccent.code,
        wrongAccentCode = wrongAccent.code,
        memo = memo,
        createdAt = createdAt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    )
}
