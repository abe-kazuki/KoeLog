package com.abekazuki.koelog.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.abekazuki.koelog.data.local.entity.BpmRecordEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

data class BpmHistoryRow(val exerciseName: String, val bpm: Int, val date: LocalDate)

@Dao
interface BpmRecordDao {

    @Insert
    suspend fun insertAll(records: List<BpmRecordEntity>)

    @Query(
        """
        SELECT b.exerciseName AS exerciseName, b.bpm AS bpm, s.date AS date
        FROM bpm_records b
        INNER JOIN practice_sessions s ON b.sessionId = s.id
        ORDER BY s.date ASC
        """
    )
    fun getBpmHistory(): Flow<List<BpmHistoryRow>>
}
