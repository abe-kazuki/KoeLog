package com.abekazuki.koelog.core.data

import android.app.Application
import android.database.sqlite.SQLiteException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.abekazuki.koelog.core.database.KoeLogDatabase
import com.abekazuki.koelog.core.model.AccentGroup
import com.abekazuki.koelog.core.model.AccentType
import com.abekazuki.koelog.core.model.DrillRecord
import com.abekazuki.koelog.core.model.KanaRow
import com.abekazuki.koelog.core.model.Mistake
import com.abekazuki.koelog.core.model.PracticeSession
import com.abekazuki.koelog.core.model.RecordKind
import com.abekazuki.koelog.core.model.SessionFilter
import com.abekazuki.koelog.core.model.VoiceRecord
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

    private suspend fun filteredIds(filter: SessionFilter): List<Long> =
        repository.getFilteredSessions(filter).first().map { it.id }

    /** 絞り込みの試験用の記録。[words] は単語と正しいアクセント型（間違えた型は [wrongAccent]） */
    private fun searchTarget(
        date: LocalDate = LocalDate.of(2026, 11, 1),
        warmupMemo: String = "",
        readingMemo: String = "",
        words: List<Pair<String, AccentType>> = emptyList(),
        wrongAccent: AccentType = AccentType.NAKADAKA_4
    ) = PracticeSession(
        date = date,
        warmupMemo = warmupMemo,
        readingMemo = readingMemo,
        mistakes = words.map { (word, correct) ->
            Mistake(word = word, correctAccent = correct, wrongAccent = wrongAccent, createdAt = createdAt)
        },
        createdAt = createdAt
    )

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

        assertEquals(emptyList<Long>(), filteredIds(SessionFilter(from = saved.date, to = saved.date)))
        assertEquals(listOf(saved.id), filteredIds(SessionFilter(from = newDate, to = newDate)))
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

    // --- 履歴の絞り込み ---

    @Test
    fun `検索語がアクセント間違いの単語に部分一致するとセッションが見つかる`() = runBlocking {
        val rain = addAndLoad(searchTarget(warmupMemo = "リップロール", words = listOf("雨" to AccentType.ATAMADAKA)))
        val amenbo = addAndLoad(searchTarget(words = listOf("あめんぼあかいな" to AccentType.HEIBAN)))
        addAndLoad(searchTarget(warmupMemo = "外郎売", words = listOf("箸" to AccentType.ATAMADAKA)))

        assertEquals(listOf(rain.id), filteredIds(SessionFilter(keyword = "雨")))
        assertEquals(listOf(amenbo.id), filteredIds(SessionFilter(keyword = "あめんぼ")))
        assertEquals(emptyList<Long>(), filteredIds(SessionFilter(keyword = "雪")))
    }

    @Test
    fun `検索語はメモにも今までどおり当たる`() = runBlocking {
        val warmup = addAndLoad(searchTarget(date = LocalDate.of(2026, 11, 2), warmupMemo = "外郎売の早口"))
        val reading = addAndLoad(searchTarget(date = LocalDate.of(2026, 11, 1), readingMemo = "外郎売で噛んだ"))
        addAndLoad(searchTarget(warmupMemo = "リップロール"))

        // 並びは日付の新しい順
        assertEquals(listOf(warmup.id, reading.id), filteredIds(SessionFilter(keyword = "外郎売")))
        // 空白だけの検索語では絞り込まない
        assertEquals(3, filteredIds(SessionFilter(keyword = "  ")).size)
    }

    @Test
    fun `同じセッションの複数の単語が当たっても1回だけ返す`() = runBlocking {
        val saved = addAndLoad(
            searchTarget(
                warmupMemo = "雨の日",
                words = listOf("雨" to AccentType.ATAMADAKA, "雨雲" to AccentType.NAKADAKA_3)
            )
        )

        assertEquals(listOf(saved.id), filteredIds(SessionFilter(keyword = "雨")))
    }

    @Test
    fun `検索語と期間はANDで絞り込む`() = runBlocking {
        val inRange = addAndLoad(searchTarget(date = LocalDate.of(2026, 11, 10), words = listOf("雨" to AccentType.ATAMADAKA)))
        addAndLoad(searchTarget(date = LocalDate.of(2026, 10, 31), words = listOf("雨" to AccentType.ATAMADAKA)))
        addAndLoad(searchTarget(date = LocalDate.of(2026, 11, 10), words = listOf("箸" to AccentType.ATAMADAKA)))

        assertEquals(
            listOf(inRange.id),
            filteredIds(
                SessionFilter(keyword = "雨", from = LocalDate.of(2026, 11, 1), to = LocalDate.of(2026, 11, 30))
            )
        )
    }

    @Test
    fun `パーセントとアンダースコアは文字として検索する`() = runBlocking {
        val percent = addAndLoad(searchTarget(warmupMemo = "息の量を50%に"))
        val underscore = addAndLoad(searchTarget(words = listOf("a_b" to AccentType.HEIBAN)))
        addAndLoad(searchTarget(warmupMemo = "500回"))

        assertEquals(listOf(percent.id), filteredIds(SessionFilter(keyword = "50%")))
        assertEquals(listOf(percent.id), filteredIds(SessionFilter(keyword = "%")))
        assertEquals(listOf(underscore.id), filteredIds(SessionFilter(keyword = "_")))
    }

    @Test
    fun `バックスラッシュを含む検索語も文字として検索する`() = runBlocking {
        val backslash = addAndLoad(searchTarget(readingMemo = "C:\\メモ"))
        addAndLoad(searchTarget(readingMemo = "メモ"))

        assertEquals(listOf(backslash.id), filteredIds(SessionFilter(keyword = "\\")))
        assertEquals(listOf(backslash.id), filteredIds(SessionFilter(keyword = ":\\メ")))
    }

    @Test
    fun `正しいアクセント型が選んだ分類に入るセッションだけを返す`() = runBlocking {
        // 中高型は 2 型と 5 型（まとめの両端）のどちらでも当たる
        val nakadaka2 = addAndLoad(
            searchTarget(date = LocalDate.of(2026, 11, 3), words = listOf("雨雲" to AccentType.NAKADAKA_2))
        )
        val nakadaka5 = addAndLoad(
            searchTarget(date = LocalDate.of(2026, 11, 2), words = listOf("あめんぼあかいな" to AccentType.NAKADAKA_5))
        )
        // 間違えた型が中高型でも、正しい型が平板型なら当たらない
        val heiban = addAndLoad(
            searchTarget(words = listOf("飴" to AccentType.HEIBAN), wrongAccent = AccentType.NAKADAKA_3)
        )
        val odaka = addAndLoad(searchTarget(words = listOf("花" to AccentType.ODAKA)))
        // 間違いの無いセッションはどの分類でも当たらない
        addAndLoad(searchTarget(warmupMemo = "リップロール"))

        assertEquals(listOf(nakadaka2.id, nakadaka5.id), filteredIds(SessionFilter(accentGroup = AccentGroup.NAKADAKA)))
        assertEquals(listOf(heiban.id), filteredIds(SessionFilter(accentGroup = AccentGroup.HEIBAN)))
        assertEquals(listOf(odaka.id), filteredIds(SessionFilter(accentGroup = AccentGroup.ODAKA)))
        assertEquals(emptyList<Long>(), filteredIds(SessionFilter(accentGroup = AccentGroup.ATAMADAKA)))
    }

    @Test
    fun `アクセント型と期間はANDで絞り込む`() = runBlocking {
        val inRange = addAndLoad(
            searchTarget(date = LocalDate.of(2026, 11, 30), words = listOf("箸" to AccentType.ATAMADAKA))
        )
        addAndLoad(searchTarget(date = LocalDate.of(2026, 12, 1), words = listOf("箸" to AccentType.ATAMADAKA)))
        addAndLoad(searchTarget(date = LocalDate.of(2026, 11, 15), words = listOf("橋" to AccentType.ODAKA)))

        assertEquals(
            listOf(inRange.id),
            filteredIds(
                SessionFilter(
                    accentGroup = AccentGroup.ATAMADAKA,
                    from = LocalDate.of(2026, 11, 1),
                    to = LocalDate.of(2026, 11, 30)
                )
            )
        )
    }

    @Test
    fun `検索語とアクセント型はセッション単位で別々に判定する`() = runBlocking {
        // 検索語はメモに当たり、アクセント型は別の単語の間違いに当たる
        val memoAndOtherWord = addAndLoad(
            searchTarget(
                date = LocalDate.of(2026, 11, 3),
                warmupMemo = "雨の日の発声",
                words = listOf("箸" to AccentType.ATAMADAKA)
            )
        )
        // 検索語とアクセント型が、同じセッションの別々の間違いに当たる
        val acrossMistakes = addAndLoad(
            searchTarget(
                date = LocalDate.of(2026, 11, 2),
                words = listOf("雨" to AccentType.HEIBAN, "箸" to AccentType.ATAMADAKA)
            )
        )
        // 検索語には当たるが、選んだアクセント型の間違いが無い
        addAndLoad(searchTarget(date = LocalDate.of(2026, 11, 1), words = listOf("雨" to AccentType.HEIBAN)))

        assertEquals(
            listOf(memoAndOtherWord.id, acrossMistakes.id),
            filteredIds(SessionFilter(keyword = "雨", accentGroup = AccentGroup.ATAMADAKA))
        )
    }

    // --- 記録の種類での絞り込み ---

    /** 種類の絞り込みの試験用の記録。種目記録・発声の記録の数と、間違いの単語を指定する */
    private fun kindTarget(
        date: LocalDate = LocalDate.of(2026, 11, 1),
        drills: Int = 0,
        voices: Int = 0,
        words: List<Pair<String, AccentType>> = emptyList(),
        warmupMemo: String = ""
    ) = searchTarget(date = date, warmupMemo = warmupMemo, words = words).copy(
        drillRecords = List(drills) { DrillRecord(exerciseName = "外郎売$it") },
        voiceRecords = List(voices) { VoiceRecord(exerciseName = "ロングトーン$it", seconds = 30) }
    )

    @Test
    fun `種類が滑舌なら滑舌の種目記録があるセッションだけが出る`() = runBlocking {
        val drillOnly = addAndLoad(kindTarget(date = LocalDate.of(2026, 11, 3), drills = 1))
        val drillAndVoice = addAndLoad(kindTarget(date = LocalDate.of(2026, 11, 2), drills = 2, voices = 1))
        addAndLoad(kindTarget(date = LocalDate.of(2026, 11, 1), voices = 1))
        addAndLoad(kindTarget(words = listOf("雨" to AccentType.ATAMADAKA)))
        addAndLoad(kindTarget(warmupMemo = "メモだけ"))

        assertEquals(listOf(drillOnly.id, drillAndVoice.id), filteredIds(SessionFilter(recordKind = RecordKind.DRILL)))
    }

    @Test
    fun `種類が発声なら滑舌も記録した日を含めて発声のあるセッションが出る`() = runBlocking {
        val voiceOnly = addAndLoad(kindTarget(date = LocalDate.of(2026, 11, 3), voices = 1))
        val drillAndVoice = addAndLoad(kindTarget(date = LocalDate.of(2026, 11, 2), drills = 1, voices = 1))
        addAndLoad(kindTarget(date = LocalDate.of(2026, 11, 1), drills = 1))
        addAndLoad(kindTarget(words = listOf("雨" to AccentType.ATAMADAKA)))

        assertEquals(listOf(voiceOnly.id, drillAndVoice.id), filteredIds(SessionFilter(recordKind = RecordKind.VOICE)))
    }

    @Test
    fun `種類がアクセント間違いなら間違いのあるセッションだけが出る`() = runBlocking {
        val mistakeOnly = addAndLoad(
            kindTarget(date = LocalDate.of(2026, 11, 3), words = listOf("雨" to AccentType.ATAMADAKA))
        )
        val withVoice = addAndLoad(
            kindTarget(date = LocalDate.of(2026, 11, 2), voices = 1, words = listOf("箸" to AccentType.ATAMADAKA))
        )
        addAndLoad(kindTarget(date = LocalDate.of(2026, 11, 1), drills = 1, voices = 1))

        assertEquals(listOf(mistakeOnly.id, withVoice.id), filteredIds(SessionFilter(recordKind = RecordKind.MISTAKE)))
    }

    @Test
    fun `種類がnullなら絞り込まない`() = runBlocking {
        val drill = addAndLoad(kindTarget(date = LocalDate.of(2026, 11, 4), drills = 1))
        val voice = addAndLoad(kindTarget(date = LocalDate.of(2026, 11, 3), voices = 1))
        val mistake = addAndLoad(kindTarget(date = LocalDate.of(2026, 11, 2), words = listOf("雨" to AccentType.ATAMADAKA)))
        val empty = addAndLoad(kindTarget(date = LocalDate.of(2026, 11, 1), warmupMemo = "メモだけ"))

        assertEquals(
            listOf(drill.id, voice.id, mistake.id, empty.id),
            filteredIds(SessionFilter(recordKind = null))
        )
    }

    @Test
    fun `記録が複数あっても同じセッションは1回だけ出る`() = runBlocking {
        val twoVoices = addAndLoad(kindTarget(voices = 2))

        assertEquals(listOf(twoVoices.id), filteredIds(SessionFilter(recordKind = RecordKind.VOICE)))
    }

    @Test
    fun `種類と検索語と期間とアクセント型はANDで組み合わさる`() = runBlocking {
        val words = listOf("雨" to AccentType.ATAMADAKA)
        // すべての条件に当たる 2 件（日付の新しい順に並ぶことも確かめる）
        val older = addAndLoad(kindTarget(date = LocalDate.of(2026, 11, 5), voices = 1, words = words))
        val newer = addAndLoad(kindTarget(date = LocalDate.of(2026, 11, 20), voices = 1, drills = 1, words = words))
        // 種類だけ外れる（発声が無い）
        addAndLoad(kindTarget(date = LocalDate.of(2026, 11, 10), drills = 1, words = words))
        // 期間だけ外れる
        addAndLoad(kindTarget(date = LocalDate.of(2026, 12, 1), voices = 1, words = words))
        // 検索語だけ外れる
        addAndLoad(
            kindTarget(date = LocalDate.of(2026, 11, 10), voices = 1, words = listOf("箸" to AccentType.ATAMADAKA))
        )
        // アクセント型だけ外れる
        addAndLoad(kindTarget(date = LocalDate.of(2026, 11, 10), voices = 1, words = listOf("雨" to AccentType.HEIBAN)))

        assertEquals(
            listOf(newer.id, older.id),
            filteredIds(
                SessionFilter(
                    keyword = "雨",
                    accentGroup = AccentGroup.ATAMADAKA,
                    from = LocalDate.of(2026, 11, 1),
                    to = LocalDate.of(2026, 11, 30),
                    recordKind = RecordKind.VOICE
                )
            )
        )
    }
}
