package com.abekazuki.koelog.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.abekazuki.koelog.data.local.entity.PracticeSessionEntity
import com.abekazuki.koelog.data.local.relation.PracticeSessionWithDetails
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface PracticeSessionDao {

    @Insert
    suspend fun insert(session: PracticeSessionEntity): Long

    @Delete
    suspend fun delete(session: PracticeSessionEntity)

    @Transaction
    @Query("SELECT * FROM practice_sessions ORDER BY date DESC, createdAt DESC")
    fun getAllWithDetails(): Flow<List<PracticeSessionWithDetails>>

    @Transaction
    @Query(
        """
        SELECT * FROM practice_sessions
        WHERE warmupMemo LIKE '%' || :keyword || '%' OR readingMemo LIKE '%' || :keyword || '%'
        ORDER BY date DESC, createdAt DESC
        """
    )
    fun search(keyword: String): Flow<List<PracticeSessionWithDetails>>

    @Transaction
    @Query(
        """
        SELECT * FROM practice_sessions
        WHERE date BETWEEN :from AND :to
        ORDER BY date DESC, createdAt DESC
        """
    )
    fun getBetweenWithDetails(from: LocalDate, to: LocalDate): Flow<List<PracticeSessionWithDetails>>

    @Transaction
    @Query(
        """
        SELECT * FROM practice_sessions
        WHERE (warmupMemo LIKE '%' || :keyword || '%' OR readingMemo LIKE '%' || :keyword || '%')
          AND date BETWEEN :from AND :to
        ORDER BY date DESC, createdAt DESC
        """
    )
    fun searchBetween(keyword: String, from: LocalDate, to: LocalDate): Flow<List<PracticeSessionWithDetails>>

    @Transaction
    @Query("SELECT * FROM practice_sessions WHERE id = :id")
    fun getByIdWithDetails(id: Long): Flow<PracticeSessionWithDetails?>

    @Query("SELECT DISTINCT date FROM practice_sessions")
    fun getPracticeDates(): Flow<List<LocalDate>>
}
