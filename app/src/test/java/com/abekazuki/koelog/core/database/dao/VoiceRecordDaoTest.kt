package com.abekazuki.koelog.core.database.dao

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.abekazuki.koelog.core.database.KoeLogDatabase
import com.abekazuki.koelog.core.database.entity.PracticeSessionEntity
import com.abekazuki.koelog.core.database.entity.VoiceRecordEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/** 発声の記録の DAO を、本物の Room（メモリ上の DB）で確かめる */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class VoiceRecordDaoTest {

    private lateinit var database: KoeLogDatabase
    private lateinit var dao: VoiceRecordDao

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            KoeLogDatabase::class.java
        ).build()
        dao = database.voiceRecordDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    private suspend fun insertSession(date: LocalDate): Long =
        database.practiceSessionDao().insert(PracticeSessionEntity(date = date, createdAt = 0L))

    private fun voiceRows(): List<List<String?>> =
        database.openHelper.readableDatabase.query("SELECT * FROM voice_records ORDER BY id").use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add((0 until cursor.columnCount).map { cursor.getString(it) })
                }
            }
        }

    @Test
    fun `秒数の推移は秒数のある記録だけを練習日の順に返す`() = runBlocking {
        val later = insertSession(LocalDate.of(2026, 11, 3))
        val earlier = insertSession(LocalDate.of(2026, 11, 1))
        dao.insertAll(
            listOf(
                VoiceRecordEntity(sessionId = later, exerciseName = "ロングトーン", seconds = 25),
                VoiceRecordEntity(sessionId = later, exerciseName = "腹式呼吸", breathSupport = 3),
                VoiceRecordEntity(sessionId = earlier, exerciseName = "ロングトーン", seconds = 18),
                VoiceRecordEntity(sessionId = earlier, exerciseName = "ハミング", seconds = 10)
            )
        )

        assertEquals(
            listOf(
                VoiceSecondsHistoryRow("ロングトーン", 18, LocalDate.of(2026, 11, 1)),
                VoiceSecondsHistoryRow("ハミング", 10, LocalDate.of(2026, 11, 1)),
                VoiceSecondsHistoryRow("ロングトーン", 25, LocalDate.of(2026, 11, 3))
            ),
            dao.getSecondsHistory().first()
        )
    }

    @Test
    fun `記録が無いとき秒数の推移は空`() = runBlocking {
        assertEquals(emptyList<VoiceSecondsHistoryRow>(), dao.getSecondsHistory().first())
    }

    @Test
    fun `ほかのセッションの発声記録は更新も削除もしない`() = runBlocking {
        val mine = insertSession(LocalDate.of(2026, 11, 1))
        val other = insertSession(LocalDate.of(2026, 11, 2))
        dao.insertAll(listOf(VoiceRecordEntity(sessionId = other, exerciseName = "ロングトーン", seconds = 20)))
        val otherId = voiceRows().single()[0]!!.toLong()
        val before = voiceRows()

        assertEquals(0, dao.updateContent(mine, otherId, "x", 1, 1, 1, 1, "x"))
        assertEquals(0, dao.deleteByIds(mine, listOf(otherId)))
        assertEquals(before, voiceRows())
    }

    @Test
    fun `セッションを消すと、その発声記録も消える`() = runBlocking {
        val target = insertSession(LocalDate.of(2026, 11, 1))
        val other = insertSession(LocalDate.of(2026, 11, 2))
        dao.insertAll(
            listOf(
                VoiceRecordEntity(sessionId = target, exerciseName = "ロングトーン", seconds = 20),
                VoiceRecordEntity(sessionId = other, exerciseName = "ハミング", seconds = 12)
            )
        )

        database.practiceSessionDao().delete(
            PracticeSessionEntity(id = target, date = LocalDate.of(2026, 11, 1), createdAt = 0L)
        )

        assertEquals(listOf("ハミング"), voiceRows().map { it[2] })
    }
}
