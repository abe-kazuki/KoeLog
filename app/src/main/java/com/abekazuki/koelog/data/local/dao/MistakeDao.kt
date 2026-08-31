package com.abekazuki.koelog.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.abekazuki.koelog.data.local.entity.MistakeEntity
import kotlinx.coroutines.flow.Flow

data class AccentCount(val accentCode: Int, val count: Int)
data class WordCount(val word: String, val count: Int)

@Dao
interface MistakeDao {

    @Insert
    suspend fun insertAll(entities: List<MistakeEntity>)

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
