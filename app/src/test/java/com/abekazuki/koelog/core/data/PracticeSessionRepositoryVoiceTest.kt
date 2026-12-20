package com.abekazuki.koelog.core.data

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.abekazuki.koelog.core.database.KoeLogDatabase
import com.abekazuki.koelog.core.model.DrillRecord
import com.abekazuki.koelog.core.model.PracticeSession
import com.abekazuki.koelog.core.model.VoiceRecord
import com.abekazuki.koelog.core.model.VoiceSecondsHistoryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalDateTime

/** 本物の Room（メモリ上の DB）で、発声の記録の保存・更新・削除と秒数の推移を確かめる */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class PracticeSessionRepositoryVoiceTest {

    private lateinit var database: KoeLogDatabase
    private lateinit var repository: PracticeSessionRepositoryImpl

    private val createdAt = LocalDateTime.of(2026, 11, 1, 9, 30)

    private val longTone = VoiceRecord(
        exerciseName = "ロングトーン",
        seconds = 25,
        breathSupport = 4,
        volume = 3,
        pitchStability = 2,
        memo = "後半で揺れた"
    )
    private val breathing = VoiceRecord(exerciseName = "腹式呼吸")

    private fun session(
        date: LocalDate = LocalDate.of(2026, 11, 1),
        voiceRecords: List<VoiceRecord> = listOf(longTone, breathing)
    ) = PracticeSession(
        date = date,
        drillRecords = listOf(DrillRecord(exerciseName = "アメンボ", bpm = 120)),
        voiceRecords = voiceRecords,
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
            mistakeDao = database.mistakeDao(),
            voiceDao = database.voiceRecordDao()
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    private suspend fun addAndLoad(session: PracticeSession): PracticeSession {
        val existingIds = repository.getAllSessions().first().map { it.id }.toSet()
        repository.addSession(session)
        return repository.getAllSessions().first().single { it.id !in existingIds }
    }

    private suspend fun reload(session: PracticeSession): PracticeSession =
        checkNotNull(repository.getSessionById(session.id).first())

    /** voice_records の行を id 順に、変換を通さずに読む */
    private fun voiceRows(): List<List<String?>> =
        database.openHelper.readableDatabase.query("SELECT * FROM voice_records ORDER BY id").use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add((0 until cursor.columnCount).map { cursor.getString(it) })
                }
            }
        }

    @Test
    fun `発声の記録を保存すると全項目が追加した順で読み戻せる`() = runBlocking {
        val saved = addAndLoad(session())

        assertEquals(2, saved.voiceRecords.size)
        assertTrue(saved.voiceRecords.all { it.id != 0L })
        assertEquals(listOf(longTone, breathing), saved.voiceRecords.map { it.copy(id = 0) })
        // 滑舌の種目記録は今までどおり別に保存される
        assertEquals(listOf("アメンボ"), saved.drillRecords.map { it.exerciseName })
    }

    @Test
    fun `発声の記録が無い記録は空のリストで読み戻せる`() = runBlocking {
        val saved = addAndLoad(session(voiceRecords = emptyList()))

        assertEquals(emptyList<VoiceRecord>(), saved.voiceRecords)
        assertEquals(0, voiceRows().size)
    }

    @Test
    fun `発声の記録の追加・更新・削除を一度に反映できる`() = runBlocking {
        val saved = addAndLoad(session())
        val (savedLongTone, savedBreathing) = saved.voiceRecords

        val edited = saved.copy(
            voiceRecords = listOf(
                savedLongTone.copy(seconds = 30, memo = "最後まで保てた"),
                VoiceRecord(exerciseName = "ハミング", volume = 5)
            )
        )
        repository.updateSession(edited)

        val reloaded = reload(saved)
        assertEquals(
            listOf(
                savedLongTone.copy(seconds = 30, memo = "最後まで保てた"),
                VoiceRecord(exerciseName = "ハミング", volume = 5)
            ),
            reloaded.voiceRecords.mapIndexed { i, r -> if (i == 0) r else r.copy(id = 0) }
        )
        // 変えていない記録の ID は保たれ、消した記録は残らない
        assertEquals(savedLongTone.id, reloaded.voiceRecords[0].id)
        assertTrue(reloaded.voiceRecords.none { it.id == savedBreathing.id })
    }

    @Test
    fun `発声の記録を変えずに保存しても行は書き換わらない`() = runBlocking {
        val saved = addAndLoad(session())
        val before = voiceRows()

        repository.updateSession(saved.copy(warmupMemo = "メモだけ直す"))

        assertEquals(before, voiceRows())
        assertEquals(saved.voiceRecords, reload(saved).voiceRecords)
    }

    @Test
    fun `発声の記録の更新はほかのセッションの発声の記録に触らない`() = runBlocking {
        val first = addAndLoad(session())
        val second = addAndLoad(session(date = LocalDate.of(2026, 11, 2)))

        repository.updateSession(first.copy(voiceRecords = emptyList()))

        assertEquals(emptyList<VoiceRecord>(), reload(first).voiceRecords)
        assertEquals(second.voiceRecords, reload(second).voiceRecords)
    }

    @Test
    fun `ほかのセッションの発声の記録を含めて更新すると失敗し何も変わらない`() = runBlocking {
        val first = addAndLoad(session())
        val second = addAndLoad(session(date = LocalDate.of(2026, 11, 2)))
        val before = voiceRows()

        val result = runCatching {
            repository.updateSession(first.copy(voiceRecords = first.voiceRecords + second.voiceRecords[0]))
        }

        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
        assertEquals(before, voiceRows())
    }

    @Test
    fun `セッションを削除すると発声の記録も消える`() = runBlocking {
        val first = addAndLoad(session())
        val second = addAndLoad(session(date = LocalDate.of(2026, 11, 2)))

        repository.deleteSession(first)

        val remainingSessionIds = voiceRows().map { it[1]?.toLong() }.toSet()
        assertEquals(setOf(second.id), remainingSessionIds)
        assertEquals(2, voiceRows().size)
    }

    @Test
    fun `秒数の推移は秒数のある記録だけを練習日の順に返す`() = runBlocking {
        addAndLoad(
            session(
                date = LocalDate.of(2026, 11, 3),
                voiceRecords = listOf(
                    VoiceRecord(exerciseName = "ロングトーン", seconds = 30),
                    VoiceRecord(exerciseName = "ハミング", seconds = 12)
                )
            )
        )
        addAndLoad(
            session(
                date = LocalDate.of(2026, 11, 1),
                voiceRecords = listOf(
                    VoiceRecord(exerciseName = "ロングトーン", seconds = 20),
                    VoiceRecord(exerciseName = "腹式呼吸", breathSupport = 3)
                )
            )
        )

        assertEquals(
            listOf(
                VoiceSecondsHistoryPoint("ロングトーン", 20, LocalDate.of(2026, 11, 1)),
                VoiceSecondsHistoryPoint("ロングトーン", 30, LocalDate.of(2026, 11, 3)),
                VoiceSecondsHistoryPoint("ハミング", 12, LocalDate.of(2026, 11, 3))
            ),
            repository.getVoiceSecondsHistory().first()
        )
    }

    @Test
    fun `秒数の推移は記録が無ければ空`() = runBlocking {
        addAndLoad(session(voiceRecords = listOf(breathing)))

        assertEquals(emptyList<VoiceSecondsHistoryPoint>(), repository.getVoiceSecondsHistory().first())
    }
}
