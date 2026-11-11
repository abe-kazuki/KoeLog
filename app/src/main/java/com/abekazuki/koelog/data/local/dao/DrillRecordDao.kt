package com.abekazuki.koelog.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.abekazuki.koelog.data.local.entity.DrillRecordEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

data class BpmHistoryRow(val exerciseName: String, val bpm: Int, val date: LocalDate)

data class RatingHistoryRow(
    val date: LocalDate,
    val vowelClarity: Double?,
    val consonantClarity: Double?,
    val resonance: Double?
)

@Dao
interface DrillRecordDao {

    @Insert
    suspend fun insertAll(records: List<DrillRecordEntity>)

    @Query(
        """
        SELECT d.exerciseName AS exerciseName, d.bpm AS bpm, s.date AS date
        FROM drill_records d
        INNER JOIN practice_sessions s ON d.sessionId = s.id
        WHERE d.bpm IS NOT NULL
        ORDER BY s.date ASC
        """
    )
    fun getBpmHistory(): Flow<List<BpmHistoryRow>>

    @Query(
        """
        SELECT s.date AS date,
               AVG(d.vowelClarity) AS vowelClarity,
               AVG(d.consonantClarity) AS consonantClarity,
               AVG(d.resonance) AS resonance
        FROM drill_records d
        INNER JOIN practice_sessions s ON d.sessionId = s.id
        GROUP BY s.date
        ORDER BY s.date ASC
        """
    )
    fun getRatingHistory(): Flow<List<RatingHistoryRow>>

    @Query("SELECT weakSounds FROM drill_records WHERE weakSounds != ''")
    fun getAllWeakSounds(): Flow<List<String>>

    @Query("SELECT DISTINCT exerciseName FROM drill_records ORDER BY exerciseName")
    fun getExerciseNames(): Flow<List<String>>
}
