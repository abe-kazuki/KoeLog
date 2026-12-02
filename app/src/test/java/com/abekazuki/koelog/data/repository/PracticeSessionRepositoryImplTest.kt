package com.abekazuki.koelog.data.repository

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.abekazuki.koelog.data.local.KoeLogDatabase
import com.abekazuki.koelog.data.model.AccentType
import com.abekazuki.koelog.data.model.DrillRecord
import com.abekazuki.koelog.data.model.KanaRow
import com.abekazuki.koelog.data.model.Mistake
import com.abekazuki.koelog.data.model.PracticeSession
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * 本物の Room（メモリ上の DB）で、Repository の動きを確かめる。
 * 試験のたびに本物の DB を作らないよう、Application は KoeLogApplication ではなく素のものを使う。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class PracticeSessionRepositoryImplTest {

    private lateinit var database: KoeLogDatabase
    private lateinit var repository: PracticeSessionRepositoryImpl

    private val createdAt = LocalDateTime.of(2026, 11, 1, 9, 30)

    private val session = PracticeSession(
        date = LocalDate.of(2026, 11, 1),
        warmupMemo = "リップロール",
        readingMemo = "語尾が弱い",
        drillRecords = listOf(
            DrillRecord(
                exerciseName = "アメンボ",
                bpm = 120,
                vowelClarity = 4,
                weakSounds = listOf(KanaRow.entries[0], KanaRow.entries[2]),
                memo = "鼻腔"
            ),
            DrillRecord(exerciseName = "割り箸発声")
        ),
        mistakes = listOf(
            Mistake(
                word = "箸",
                correctAccent = AccentType.ATAMADAKA,
                wrongAccent = AccentType.ODAKA,
                memo = "橋と混同",
                createdAt = createdAt
            )
        ),
        createdAt = createdAt
    )

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            KoeLogDatabase::class.java
        ).build()
        repository = PracticeSessionRepositoryImpl(
            database = database,
            sessionDao = database.practiceSessionDao(),
            drillDao = database.drillRecordDao(),
            mistakeDao = database.mistakeDao()
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    /** 追加して、DB が振った ID の入った記録を返す */
    private suspend fun addAndLoad(session: PracticeSession): PracticeSession {
        val existingIds = repository.getAllSessions().first().map { it.id }.toSet()
        repository.addSession(session)
        return repository.getAllSessions().first().single { it.id !in existingIds }
    }

    private fun rowCount(table: String): Int =
        database.openHelper.readableDatabase.query("SELECT COUNT(*) FROM $table").use {
            it.moveToFirst()
            it.getInt(0)
        }

    @Test
    fun `追加した記録を、種目記録と間違いも含めて読み戻せる`() = runBlocking {
        val saved = addAndLoad(session)

        val withoutIds = saved.copy(
            id = 0,
            drillRecords = saved.drillRecords.map { it.copy(id = 0) },
            mistakes = saved.mistakes.map { it.copy(id = 0) }
        )
        assertEquals(session, withoutIds)
    }

    @Test
    fun `記録を消すと、その種目記録と間違いも消える`() = runBlocking {
        val target = addAndLoad(session)
        val other = addAndLoad(session.copy(warmupMemo = "別の記録"))

        repository.deleteSession(target)

        assertNull(repository.getSessionById(target.id).first())
        assertEquals(other, repository.getSessionById(other.id).first())
        assertEquals(2, rowCount("drill_records"))
        assertEquals(1, rowCount("mistakes"))
    }
}
