package com.abekazuki.koelog.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.abekazuki.koelog.core.database.entity.VoiceRecordEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

data class VoiceSecondsHistoryRow(val exerciseName: String, val seconds: Int, val date: LocalDate)

@Dao
interface VoiceRecordDao {

    @Insert
    suspend fun insertAll(records: List<VoiceRecordEntity>)

    /** ほかのセッションの発声記録は更新しない。更新した件数を返す */
    @Query(
        """
        UPDATE voice_records
        SET exerciseName = :exerciseName, seconds = :seconds, breathSupport = :breathSupport,
            volume = :volume, pitchStability = :pitchStability, memo = :memo
        WHERE id = :id AND sessionId = :sessionId
        """
    )
    suspend fun updateContent(
        sessionId: Long,
        id: Long,
        exerciseName: String,
        seconds: Int?,
        breathSupport: Int?,
        volume: Int?,
        pitchStability: Int?,
        memo: String
    ): Int

    /** ほかのセッションの発声記録は削除しない。削除した件数を返す */
    @Query("DELETE FROM voice_records WHERE sessionId = :sessionId AND id IN (:ids)")
    suspend fun deleteByIds(sessionId: Long, ids: List<Long>): Int

    /** 秒数を記録した発声の記録を、練習日の順に返す（同じ日の中は追加した順） */
    @Query(
        """
        SELECT v.exerciseName AS exerciseName, v.seconds AS seconds, s.date AS date
        FROM voice_records v
        INNER JOIN practice_sessions s ON v.sessionId = s.id
        WHERE v.seconds IS NOT NULL
        ORDER BY s.date ASC, v.id ASC
        """
    )
    fun getSecondsHistory(): Flow<List<VoiceSecondsHistoryRow>>
}
