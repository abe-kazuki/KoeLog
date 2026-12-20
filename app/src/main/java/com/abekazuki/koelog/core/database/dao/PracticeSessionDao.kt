package com.abekazuki.koelog.core.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.abekazuki.koelog.core.database.entity.PracticeSessionEntity
import com.abekazuki.koelog.core.database.relation.PracticeSessionWithDetails
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface PracticeSessionDao {

    @Insert
    suspend fun insert(session: PracticeSessionEntity): Long

    /** 作成日時には触れない。更新した件数を返す */
    @Query(
        """
        UPDATE practice_sessions
        SET date = :date, warmupMemo = :warmupMemo, readingMemo = :readingMemo
        WHERE id = :id
        """
    )
    suspend fun updateContent(id: Long, date: LocalDate, warmupMemo: String, readingMemo: String): Int

    @Delete
    suspend fun delete(session: PracticeSessionEntity)

    @Transaction
    @Query("SELECT * FROM practice_sessions ORDER BY date DESC, createdAt DESC")
    fun getAllWithDetails(): Flow<List<PracticeSessionWithDetails>>

    /**
     * 履歴の絞り込み。条件はすべて AND で、null（[filterByAccent] は false）の条件は絞り込まない。
     *
     * - [keyword] はエスケープ済みの検索語（`LikeEscape.escape()`）。`ESCAPE '\'` と組で、`%` `_` を文字として扱う
     * - 単語とアクセント型は `EXISTS` で判定し、間違いが複数当たっても同じセッションを 2 回返さない
     * - [accentCodes] は正しいアクセント型（`correctAccentCode`）のコード
     * - [requireDrill] / [requireVoice] / [requireMistake] が true なら、その表の記録を 1 件以上持つセッションに絞る。
     *   種類ごとのフラグにしておくと、将来複数の種類を選べるようにしてもクエリを変えずに済む
     */
    @Transaction
    @Query(
        """
        SELECT * FROM practice_sessions
        WHERE (
            :keyword IS NULL
            OR warmupMemo LIKE '%' || :keyword || '%' ESCAPE '\'
            OR readingMemo LIKE '%' || :keyword || '%' ESCAPE '\'
            OR EXISTS (
                SELECT 1 FROM mistakes
                WHERE mistakes.sessionId = practice_sessions.id
                  AND mistakes.word LIKE '%' || :keyword || '%' ESCAPE '\'
            )
        )
          AND (
            :filterByAccent = 0
            OR EXISTS (
                SELECT 1 FROM mistakes
                WHERE mistakes.sessionId = practice_sessions.id
                  AND mistakes.correctAccentCode IN (:accentCodes)
            )
        )
          AND (:from IS NULL OR date >= :from)
          AND (:to IS NULL OR date <= :to)
          AND (:requireDrill = 0 OR EXISTS (SELECT 1 FROM drill_records WHERE drill_records.sessionId = practice_sessions.id))
          AND (:requireVoice = 0 OR EXISTS (SELECT 1 FROM voice_records WHERE voice_records.sessionId = practice_sessions.id))
          AND (:requireMistake = 0 OR EXISTS (SELECT 1 FROM mistakes WHERE mistakes.sessionId = practice_sessions.id))
        ORDER BY date DESC, createdAt DESC
        """
    )
    fun getFilteredWithDetails(
        keyword: String?,
        filterByAccent: Boolean,
        accentCodes: List<Int>,
        from: LocalDate?,
        to: LocalDate?,
        requireDrill: Boolean,
        requireVoice: Boolean,
        requireMistake: Boolean
    ): Flow<List<PracticeSessionWithDetails>>

    @Transaction
    @Query("SELECT * FROM practice_sessions WHERE id = :id")
    fun getByIdWithDetails(id: Long): Flow<PracticeSessionWithDetails?>

    @Transaction
    @Query("SELECT * FROM practice_sessions WHERE id = :id")
    suspend fun findByIdWithDetails(id: Long): PracticeSessionWithDetails?

    @Query("SELECT DISTINCT date FROM practice_sessions")
    fun getPracticeDates(): Flow<List<LocalDate>>
}
