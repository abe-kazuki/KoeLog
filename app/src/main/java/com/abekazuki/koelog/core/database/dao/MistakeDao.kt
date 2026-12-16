package com.abekazuki.koelog.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.abekazuki.koelog.core.database.entity.MistakeEntity
import kotlinx.coroutines.flow.Flow

data class AccentCount(val accentCode: Int, val count: Int)
data class WordCount(val word: String, val count: Int)

@Dao
interface MistakeDao {

    @Insert
    suspend fun insertAll(entities: List<MistakeEntity>)

    /** 作成日時には触れない。ほかのセッションの間違いは更新しない。更新した件数を返す */
    @Query(
        """
        UPDATE mistakes
        SET word = :word, correctAccentCode = :correctAccentCode,
            wrongAccentCode = :wrongAccentCode, memo = :memo
        WHERE id = :id AND sessionId = :sessionId
        """
    )
    suspend fun updateContent(
        sessionId: Long,
        id: Long,
        word: String,
        correctAccentCode: Int,
        wrongAccentCode: Int,
        memo: String
    ): Int

    /** ほかのセッションの間違いは削除しない。削除した件数を返す */
    @Query("DELETE FROM mistakes WHERE sessionId = :sessionId AND id IN (:ids)")
    suspend fun deleteByIds(sessionId: Long, ids: List<Long>): Int

    @Query(
        """
        SELECT correctAccentCode AS accentCode, COUNT(*) AS count
        FROM mistakes
        GROUP BY correctAccentCode
        ORDER BY count DESC
        """
    )
    fun countByCorrectAccent(): Flow<List<AccentCount>>

    @Query(
        """
        SELECT word, COUNT(*) AS count
        FROM mistakes
        GROUP BY word
        ORDER BY count DESC
        LIMIT 20
        """
    )
    fun topMistakeWords(): Flow<List<WordCount>>
}
