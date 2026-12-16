package com.abekazuki.koelog.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.abekazuki.koelog.core.database.entity.DrillRecordEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

data class BpmHistoryRow(val exerciseName: String, val bpm: Int, val date: LocalDate)

data class BestBpmRow(val exerciseName: String, val bestBpm: Int)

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

    /** ほかのセッションの種目記録は更新しない。更新した件数を返す */
    @Query(
        """
        UPDATE drill_records
        SET exerciseName = :exerciseName, bpm = :bpm, vowelClarity = :vowelClarity,
            consonantClarity = :consonantClarity, resonance = :resonance,
            weakSounds = :weakSounds, memo = :memo
        WHERE id = :id AND sessionId = :sessionId
        """
    )
    suspend fun updateContent(
        sessionId: Long,
        id: Long,
        exerciseName: String,
        bpm: Int?,
        vowelClarity: Int?,
        consonantClarity: Int?,
        resonance: Int?,
        weakSounds: String,
        memo: String
    ): Int

    /** ほかのセッションの種目記録は削除しない。削除した件数を返す */
    @Query("DELETE FROM drill_records WHERE sessionId = :sessionId AND id IN (:ids)")
    suspend fun deleteByIds(sessionId: Long, ids: List<Long>): Int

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

    /** 種目ごとのこれまでの最高BPM（自己ベスト）。BPMを記録していない種目は含まない */
    @Query(
        """
        SELECT exerciseName AS exerciseName, MAX(bpm) AS bestBpm
        FROM drill_records
        WHERE bpm IS NOT NULL
        GROUP BY exerciseName
        """
    )
    fun getBestBpmByExercise(): Flow<List<BestBpmRow>>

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
