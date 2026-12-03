package com.abekazuki.koelog.data.repository

import android.app.Application
import android.database.sqlite.SQLiteException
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
import org.junit.Assert.assertTrue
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

    private fun rowCount(table: String): Int = rows("SELECT * FROM $table").size

    /** DB の行をそのまま読む（変換を通さずに比べるため） */
    private fun rows(sql: String): List<List<String?>> =
        database.openHelper.readableDatabase.query(sql).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add((0 until cursor.columnCount).map { cursor.getString(it) })
                }
            }
        }

    /** 3つの表のすべての行 */
    private fun allRows(): List<List<List<String?>>> =
        listOf("practice_sessions", "drill_records", "mistakes").map { rows("SELECT * FROM $it ORDER BY id") }

    private fun execSql(sql: String) = database.openHelper.writableDatabase.execSQL(sql)

    private suspend fun reload(session: PracticeSession): PracticeSession =
        checkNotNull(repository.getSessionById(session.id).first())

    /** 本体・種目記録・間違いのすべてに、追加・更新・削除を含む編集 */
    private fun editEverything(saved: PracticeSession): PracticeSession = saved.copy(
        date = LocalDate.of(2026, 10, 15),
        warmupMemo = "直したメモ",
        readingMemo = "直した気づき",
        drillRecords = listOf(
            saved.drillRecords[1].copy(
                exerciseName = "割り箸",
                bpm = 90,
                vowelClarity = 1,
                consonantClarity = 2,
                resonance = 3,
                weakSounds = listOf(KanaRow.entries[4]),
                memo = "直した種目メモ"
            ),
            DrillRecord(exerciseName = "外郎売", bpm = 140)
        ),
        mistakes = saved.mistakes.map {
            it.copy(
                word = "橋",
                correctAccent = AccentType.ODAKA,
                wrongAccent = AccentType.HEIBAN,
                memo = "直したメモ"
            )
        } + Mistake(
            word = "雨",
            correctAccent = AccentType.ATAMADAKA,
            wrongAccent = AccentType.HEIBAN,
            createdAt = createdAt.plusDays(1)
        )
    )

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

    // --- 更新 ---

    @Test
    fun `更新した内容を、追加と更新と削除も含めて読み戻せる`() = runBlocking {
        val saved = addAndLoad(session)
        val edited = editEverything(saved)

        repository.updateSession(edited)

        val reloaded = reload(saved)
        assertEquals(edited.copy(
            drillRecords = edited.drillRecords.map { it.copy(id = 0) },
            mistakes = edited.mistakes.map { it.copy(id = 0) }
        ), reloaded.copy(
            drillRecords = reloaded.drillRecords.map { it.copy(id = 0) },
            mistakes = reloaded.mistakes.map { it.copy(id = 0) }
        ))
        assertEquals(1, rowCount("practice_sessions"))
        assertEquals(2, rowCount("drill_records"))
        assertEquals(2, rowCount("mistakes"))
    }

    @Test
    fun `メモを空に、BPMと評価を未入力に戻せる`() = runBlocking {
        val saved = addAndLoad(session)
        val cleared = saved.copy(
            warmupMemo = "",
            drillRecords = listOf(
                saved.drillRecords[0].copy(bpm = null, vowelClarity = null, weakSounds = emptyList(), memo = ""),
                saved.drillRecords[1]
            )
        )

        repository.updateSession(cleared)

        assertEquals(cleared, reload(saved))
    }

    @Test
    fun `日付を変えると、履歴の期間と練習した日に反映される`() = runBlocking {
        val saved = addAndLoad(session)
        val newDate = LocalDate.of(2026, 10, 15)

        repository.updateSession(saved.copy(date = newDate))

        assertEquals(emptyList<PracticeSession>(), repository.getSessionsBetween(saved.date, saved.date).first())
        assertEquals(listOf(saved.id), repository.getSessionsBetween(newDate, newDate).first().map { it.id })
        assertEquals(listOf(newDate), repository.getPracticeDates().first())
    }

    @Test
    fun `更新しても、本体と子のIDと作成日時は変わらない`() = runBlocking {
        val saved = addAndLoad(session)
        val sessionKey = rows("SELECT id, createdAt FROM practice_sessions")
        val keptDrillId = saved.drillRecords[1].id
        val mistakeKey = rows("SELECT id, sessionId, createdAt FROM mistakes")

        repository.updateSession(
            // 呼び出し側が作成日時を間違えて渡しても、保存済みのものを使う
            editEverything(saved).let { edited ->
                edited.copy(
                    createdAt = createdAt.plusYears(1),
                    mistakes = edited.mistakes.map { it.copy(createdAt = createdAt.plusYears(1)) }
                )
            }
        )

        assertEquals(sessionKey, rows("SELECT id, createdAt FROM practice_sessions"))
        assertEquals(mistakeKey, rows("SELECT id, sessionId, createdAt FROM mistakes WHERE word = '橋'"))
        assertEquals(
            listOf(listOf(keptDrillId.toString(), "割り箸")),
            rows("SELECT id, exerciseName FROM drill_records WHERE id = $keptDrillId")
        )
    }

    @Test
    fun `変えていない子の行は、読めない値が入っていてもそのまま残る`() = runBlocking {
        val saved = addAndLoad(session)
        val untouchedId = saved.drillRecords[0].id
        execSql("UPDATE drill_records SET weakSounds = 'UNKNOWN_ROW,KA' WHERE id = $untouchedId")
        val untouchedRow = rows("SELECT * FROM drill_records WHERE id = $untouchedId")
        val current = reload(saved)

        repository.updateSession(
            current.copy(
                warmupMemo = "直したメモ",
                drillRecords = listOf(current.drillRecords[0], current.drillRecords[1].copy(memo = "直した"))
            )
        )

        assertEquals(untouchedRow, rows("SELECT * FROM drill_records WHERE id = $untouchedId"))
    }

    @Test
    fun `1件を直しても並び順は変わらず、追加した件は末尾に付く`() = runBlocking {
        val saved = addAndLoad(session)

        repository.updateSession(
            saved.copy(
                drillRecords = listOf(saved.drillRecords[0].copy(memo = "直した"), saved.drillRecords[1]) +
                    DrillRecord(exerciseName = "外郎売")
            )
        )

        assertEquals(
            listOf("アメンボ", "割り箸発声", "外郎売"),
            reload(saved).drillRecords.map { it.exerciseName }
        )
    }

    @Test
    fun `間違いも、1件を直しても並び順は変わらず、追加した件は末尾に付く`() = runBlocking {
        val saved = addAndLoad(session.copy(mistakes = listOf("箸", "雨").map { session.mistakes[0].copy(word = it) }))

        repository.updateSession(
            saved.copy(
                mistakes = listOf(saved.mistakes[0].copy(memo = "直した"), saved.mistakes[1]) +
                    session.mistakes[0].copy(word = "花")
            )
        )

        assertEquals(listOf("箸", "雨", "花"), reload(saved).mistakes.map { it.word })
    }

    @Test
    fun `最後の手順で失敗したら、本体も子も何も変わらない`() = runBlocking {
        val saved = addAndLoad(session)
        val before = allRows()
        // 間違いの追加は最後に行うので、その前の変更がすべて済んだ状態で失敗させる
        execSql(
            "CREATE TRIGGER fail_insert BEFORE INSERT ON mistakes " +
                "BEGIN SELECT RAISE(ABORT, '試験のための失敗'); END"
        )

        val error = runCatching { repository.updateSession(editEverything(saved)) }.exceptionOrNull()

        assertTrue("例外が呼び出し側に伝わること: $error", error is SQLiteException)
        assertEquals(before, allRows())
    }

    @Test
    fun `更新や削除の件数が想定と違えば、本体も子も何も変わらない`() = runBlocking {
        val saved = addAndLoad(session)
        val before = allRows()

        // RAISE(IGNORE) は、エラーにせずにその行の更新や削除だけをしない
        listOf(
            "UPDATE ON practice_sessions",
            "UPDATE ON drill_records",
            "DELETE ON drill_records",
            "UPDATE ON mistakes",
            "DELETE ON mistakes"
        ).forEach { target ->
            execSql("CREATE TRIGGER skip_row BEFORE $target BEGIN SELECT RAISE(IGNORE); END")
            val edited = editEverything(saved)
            val error = runCatching {
                repository.updateSession(
                    if (target == "DELETE ON mistakes") edited.copy(mistakes = emptyList()) else edited
                )
            }.exceptionOrNull()
            execSql("DROP TRIGGER skip_row")

            assertTrue("$target: $error", error is IllegalStateException)
            assertEquals(target, before, allRows())
        }
    }

    @Test
    fun `失敗したあとに、もう一度保存できる`() = runBlocking {
        val saved = addAndLoad(session)
        val edited = editEverything(saved)
        execSql("CREATE TRIGGER fail_insert BEFORE INSERT ON mistakes BEGIN SELECT RAISE(ABORT, '失敗'); END")
        runCatching { repository.updateSession(edited) }
        execSql("DROP TRIGGER fail_insert")

        repository.updateSession(edited)

        assertEquals("直したメモ", reload(saved).warmupMemo)
        assertEquals(2, rowCount("drill_records"))
        assertEquals(2, rowCount("mistakes"))
    }

    @Test
    fun `この記録に無い子を渡すと例外になり、何も変わらない`() = runBlocking {
        val saved = addAndLoad(session)
        val other = addAndLoad(session.copy(warmupMemo = "別の記録"))
        val before = allRows()

        val error = runCatching {
            repository.updateSession(
                saved.copy(
                    warmupMemo = "直したメモ",
                    drillRecords = saved.drillRecords + other.drillRecords[0].copy(memo = "書き換え")
                )
            )
        }.exceptionOrNull()

        assertTrue("$error", error is IllegalArgumentException)
        assertEquals(before, allRows())
    }

    @Test
    fun `子の追加を含まない編集は、2回保存しても同じ`() = runBlocking {
        val saved = addAndLoad(session)
        val edited = saved.copy(
            warmupMemo = "直したメモ",
            drillRecords = listOf(saved.drillRecords[0].copy(bpm = 130)),
            mistakes = emptyList()
        )

        repository.updateSession(edited)
        val once = allRows()
        repository.updateSession(edited)

        assertEquals(once, allRows())
    }

    @Test
    fun `消えた記録を更新すると例外になり、作り直さない`() = runBlocking {
        val saved = addAndLoad(session)
        repository.deleteSession(saved)

        val error = runCatching { repository.updateSession(editEverything(saved)) }.exceptionOrNull()

        assertTrue("$error", error is SessionNotFoundException)
        assertEquals(listOf(0, 0, 0), allRows().map { it.size })
    }

    @Test
    fun `別の記録とその子は変わらない`() = runBlocking {
        val saved = addAndLoad(session)
        val other = addAndLoad(session.copy(warmupMemo = "別の記録"))

        repository.updateSession(editEverything(saved))

        assertEquals(other, reload(other))
    }

    @Test
    fun `DAOの更新と削除は、別の記録の子に効かない`() = runBlocking {
        val saved = addAndLoad(session)
        val other = addAndLoad(session.copy(warmupMemo = "別の記録"))
        val before = allRows()
        val drillId = other.drillRecords[0].id
        val mistakeId = other.mistakes[0].id

        assertEquals(0, database.drillRecordDao().deleteByIds(saved.id, listOf(drillId)))
        assertEquals(0, database.mistakeDao().deleteByIds(saved.id, listOf(mistakeId)))
        assertEquals(
            0,
            database.drillRecordDao().updateContent(saved.id, drillId, "x", null, null, null, null, "", "")
        )
        assertEquals(0, database.mistakeDao().updateContent(saved.id, mistakeId, "x", 0, 1, ""))
        assertEquals(before, allRows())
    }
}
