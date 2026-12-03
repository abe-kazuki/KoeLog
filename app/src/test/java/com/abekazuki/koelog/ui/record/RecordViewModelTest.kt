package com.abekazuki.koelog.ui.record

import android.app.Application
import com.abekazuki.koelog.data.model.AccentType
import com.abekazuki.koelog.data.model.BpmHistoryPoint
import com.abekazuki.koelog.data.model.DrillRecord
import com.abekazuki.koelog.data.model.KanaRow
import com.abekazuki.koelog.data.model.Mistake
import com.abekazuki.koelog.data.model.PracticeSession
import com.abekazuki.koelog.data.model.RatingHistoryPoint
import com.abekazuki.koelog.data.repository.PracticeSessionRepository
import com.abekazuki.koelog.data.repository.SessionNotFoundException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException
import java.time.LocalDate
import java.time.LocalDateTime

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class RecordViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeRepository()
    private val events = mutableListOf<RecordEvent>()

    private val createdAt = LocalDateTime.of(2026, 11, 1, 9, 30)
    private val saved = PracticeSession(
        id = 100,
        date = LocalDate.of(2026, 11, 1),
        warmupMemo = "リップロール",
        readingMemo = "語尾が弱い",
        drillRecords = listOf(
            DrillRecord(id = 1, exerciseName = "アメンボ", bpm = 120),
            DrillRecord(id = 2, exerciseName = "外郎売")
        ),
        mistakes = listOf(Mistake(11, "箸", AccentType.ATAMADAKA, AccentType.ODAKA, "", createdAt)),
        createdAt = createdAt
    )

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.newRecord(): RecordViewModel = collecting(RecordViewModel(repository))

    private fun TestScope.editing(session: PracticeSession? = saved): RecordViewModel {
        repository.stored.value = session
        return collecting(RecordViewModel(repository, editSessionId = 100))
    }

    private fun TestScope.collecting(viewModel: RecordViewModel): RecordViewModel {
        backgroundScope.launch { viewModel.events.collect { events += it } }
        runCurrent()
        return viewModel
    }

    private fun runVmTest(block: suspend TestScope.() -> Unit) = runTest(dispatcher, testBody = block)

    // --- 開く ---

    @Test
    fun `新規は、空のままですぐ入力できる`() = runVmTest {
        val state = RecordViewModel(repository).uiState.value

        assertEquals(RecordUiState(), state)
        assertEquals(RecordLoadState.READY, state.loadState)
    }

    @Test
    fun `編集は、読み込むと全項目が入る`() = runVmTest {
        repository.stored.value = saved
        val viewModel = RecordViewModel(repository, editSessionId = 100)
        assertEquals(RecordLoadState.LOADING, viewModel.uiState.value.loadState)

        runCurrent()

        assertEquals(RecordUiState.from(saved), viewModel.uiState.value)
        assertEquals(RecordLoadState.READY, viewModel.uiState.value.loadState)
        assertEquals(listOf(100L), repository.requestedIds)
    }

    @Test
    fun `記録が無ければ、NotFoundになり保存できない`() = runVmTest {
        val viewModel = editing(session = null)

        assertEquals(RecordLoadState.NOT_FOUND, viewModel.uiState.value.loadState)
        viewModel.updateWarmupMemo("メモ")
        viewModel.save()
        runCurrent()
        assertEquals(emptyList<PracticeSession>(), repository.added + repository.updated)
    }

    @Test
    fun `読み込む前は保存できない`() = runVmTest {
        repository.stored.value = saved
        val viewModel = RecordViewModel(repository, editSessionId = 100)
        viewModel.updateWarmupMemo("メモ")

        viewModel.save()
        runCurrent()

        assertEquals(emptyList<PracticeSession>(), repository.added + repository.updated)
    }

    @Test
    fun `編集中に保存済みの記録が変わっても、入力は上書きされない`() = runVmTest {
        val viewModel = editing()
        viewModel.updateWarmupMemo("入力中")

        repository.stored.value = saved.copy(warmupMemo = "ほかで変わった")
        runCurrent()

        assertEquals("入力中", viewModel.uiState.value.warmupMemo)
    }

    // --- 保存する ---

    @Test
    fun `編集の保存は、IDと作成日時を引き継いで更新だけを呼ぶ`() = runVmTest {
        val viewModel = editing()
        viewModel.updateDate(LocalDate.of(2026, 12, 31))
        viewModel.startEditDrill(0)
        viewModel.updateDrillBpmInput("130")
        viewModel.applyDrillInput()

        viewModel.save()
        runCurrent()

        assertEquals(
            listOf(
                saved.copy(
                    date = LocalDate.of(2026, 12, 31),
                    drillRecords = listOf(saved.drillRecords[0].copy(bpm = 130), saved.drillRecords[1])
                )
            ),
            repository.updated
        )
        assertEquals(emptyList<PracticeSession>(), repository.added)
    }

    @Test
    fun `編集の保存が終わると、入力を残したまま保存済みになり、変更なしとみなす`() = runVmTest {
        val viewModel = editing()
        viewModel.updateWarmupMemo("直した")

        viewModel.save()
        runCurrent()

        assertEquals(RecordUiState.from(saved).copy(warmupMemo = "直した", isSaved = true), viewModel.uiState.value)
        assertFalse(viewModel.hasUnsavedChanges())
        assertEquals(emptyList<RecordEvent>(), events)
    }

    @Test
    fun `新規の保存は追加だけを呼び、入力を空にして知らせる`() = runVmTest {
        val viewModel = newRecord()
        viewModel.updateWarmupMemo("メモ")

        viewModel.save()
        runCurrent()

        assertEquals(listOf("メモ"), repository.added.map { it.warmupMemo })
        assertEquals(listOf(0L), repository.added.map { it.id })
        assertEquals(emptyList<PracticeSession>(), repository.updated)
        assertEquals(RecordUiState(), viewModel.uiState.value)
        assertEquals(listOf<RecordEvent>(RecordEvent.Saved), events)
    }

    @Test
    fun `新規は、保存したあとに次の記録も保存できる`() = runVmTest {
        val viewModel = newRecord()
        listOf("1つ目", "2つ目").forEach {
            viewModel.updateWarmupMemo(it)
            viewModel.save()
            runCurrent()
        }

        assertEquals(listOf("1つ目", "2つ目"), repository.added.map { it.warmupMemo })
    }

    // --- 二重の保存 ---

    @Test
    fun `編集の保存中と保存後に押しても、二重に保存しない`() = runVmTest {
        val viewModel = editing()
        viewModel.updateDrillNameInput("割り箸発声")
        viewModel.applyDrillInput()
        repository.gate = CompletableDeferred()

        viewModel.save()
        viewModel.save()
        runCurrent()
        assertTrue(viewModel.uiState.value.isSaving)
        viewModel.save()
        repository.gate?.complete(Unit)
        runCurrent()
        viewModel.save()
        runCurrent()

        assertEquals(1, repository.updated.size)
        assertFalse(viewModel.uiState.value.isSaving)
    }

    @Test
    fun `新規の保存中に押しても、二重に保存しない`() = runVmTest {
        val viewModel = newRecord()
        viewModel.updateWarmupMemo("メモ")
        repository.gate = CompletableDeferred()

        viewModel.save()
        viewModel.save()
        runCurrent()
        viewModel.save()
        repository.gate?.complete(Unit)
        runCurrent()

        assertEquals(1, repository.added.size)
        assertFalse(viewModel.uiState.value.isSaving)
    }

    @Test
    fun `保存中と保存後の入力は受け付けない`() = runVmTest {
        val viewModel = editing()
        viewModel.updateWarmupMemo("直した")
        repository.gate = CompletableDeferred()
        viewModel.save()
        runCurrent()
        val saving = viewModel.uiState.value

        fun touchEverything() {
            viewModel.updateDate(LocalDate.of(2030, 1, 1))
            viewModel.updateWarmupMemo("保存中の入力")
            viewModel.updateReadingMemo("保存中の入力")
            viewModel.updateDrillNameInput("保存中の入力")
            viewModel.updateDrillBpmInput("1")
            viewModel.updateDrillVowel(1)
            viewModel.updateDrillConsonant(1)
            viewModel.updateDrillResonance(1)
            viewModel.toggleDrillWeakSound(KanaRow.entries.first())
            viewModel.updateDrillMemoInput("保存中の入力")
            viewModel.updateMistakeWordInput("保存中の入力")
            viewModel.updateMistakeCorrectInput(AccentType.HEIBAN)
            viewModel.updateMistakeWrongInput(AccentType.HEIBAN)
            viewModel.updateMistakeMemoInput("保存中の入力")
            viewModel.startEditDrill(0)
            viewModel.startEditMistake(0)
            viewModel.removeDrillEntry(0)
            viewModel.removeMistakeEntry(0)
        }
        touchEverything()
        assertEquals(saving, viewModel.uiState.value)

        repository.gate?.complete(Unit)
        runCurrent()
        touchEverything()
        assertEquals(saving.copy(isSaving = false, isSaved = true), viewModel.uiState.value)
        assertEquals(listOf("直した"), repository.updated.map { it.warmupMemo })
    }

    // --- 戻る ---

    @Test
    fun `変更がなければ、すぐ閉じてよい`() = runVmTest {
        val viewModel = editing()

        assertTrue(viewModel.requestClose())
        assertFalse(viewModel.uiState.value.isConfirmingDiscard)
    }

    @Test
    fun `変更があれば、閉じずに破棄の確認を出し、取り消せば入力が残る`() = runVmTest {
        val viewModel = editing()
        viewModel.updateWarmupMemo("直した")

        assertFalse(viewModel.requestClose())
        assertTrue(viewModel.uiState.value.isConfirmingDiscard)

        viewModel.cancelDiscard()
        assertEquals(RecordUiState.from(saved).copy(warmupMemo = "直した"), viewModel.uiState.value)
    }

    @Test
    fun `保存中は閉じられず、保存が終われば確認なしで閉じてよい`() = runVmTest {
        val viewModel = editing()
        viewModel.updateWarmupMemo("直した")
        repository.gate = CompletableDeferred()
        viewModel.save()

        assertFalse(viewModel.requestClose())
        assertFalse(viewModel.uiState.value.isConfirmingDiscard)

        repository.gate?.complete(Unit)
        runCurrent()
        assertTrue(viewModel.requestClose())
    }

    @Test
    fun `読み込む前は、すぐ閉じてよい`() = runVmTest {
        repository.stored.value = saved

        assertTrue(RecordViewModel(repository, editSessionId = 100).requestClose())
    }

    // --- 失敗 ---

    @Test
    fun `編集の保存に失敗したら、入力を残して知らせ、もう一度保存できる`() = runVmTest {
        val viewModel = editing()
        viewModel.updateWarmupMemo("直した")
        repository.failure = IOException("試験のための失敗")

        viewModel.save()
        runCurrent()

        assertEquals(RecordUiState.from(saved).copy(warmupMemo = "直した"), viewModel.uiState.value)
        assertTrue(viewModel.hasUnsavedChanges())
        assertEquals(listOf<RecordEvent>(RecordEvent.Error("保存できませんでした")), events)

        repository.failure = null
        viewModel.save()
        runCurrent()
        assertEquals(listOf("直した"), repository.updated.map { it.warmupMemo })
        assertTrue(viewModel.uiState.value.isSaved)
    }

    @Test
    fun `新規の保存に失敗したら、入力を残して知らせ、もう一度保存できる`() = runVmTest {
        val viewModel = newRecord()
        viewModel.updateWarmupMemo("メモ")
        repository.failure = IOException("試験のための失敗")

        viewModel.save()
        runCurrent()

        assertEquals("メモ", viewModel.uiState.value.warmupMemo)
        assertFalse(viewModel.uiState.value.isSaving)
        assertEquals(listOf<RecordEvent>(RecordEvent.Error("保存できませんでした")), events)

        repository.failure = null
        viewModel.save()
        runCurrent()
        assertEquals(listOf("メモ"), repository.added.map { it.warmupMemo })
    }

    @Test
    fun `保存したときに記録が消えていたら、作り直さず、入力を残して知らせる`() = runVmTest {
        val viewModel = editing()
        viewModel.updateWarmupMemo("直した")
        repository.failure = SessionNotFoundException(100)

        viewModel.save()
        runCurrent()

        assertEquals(
            listOf<RecordEvent>(RecordEvent.Error("記録が見つかりません。削除された可能性があります")),
            events
        )
        assertEquals(RecordUiState.from(saved).copy(warmupMemo = "直した"), viewModel.uiState.value)
        assertEquals(emptyList<PracticeSession>(), repository.added)
    }

    // --- 保存できない入力 ---

    @Test
    fun `書きかけがあれば、新規でも編集でも保存せずに知らせる`() = runVmTest {
        listOf(newRecord(), editing()).forEach { viewModel ->
            events.clear()
            viewModel.updateWarmupMemo("メモ")
            viewModel.updateMistakeCorrectInput(AccentType.HEIBAN)

            viewModel.save()
            runCurrent()

            assertEquals("メモ", viewModel.uiState.value.warmupMemo)
            assertEquals(AccentType.HEIBAN, viewModel.uiState.value.mistakeCorrectInput)
            assertTrue(RecordEvent.Error("追加していない入力があります") in events)
        }
        assertEquals(emptyList<PracticeSession>(), repository.added + repository.updated)
    }

    @Test
    fun `書きかけを消せば保存できる`() = runVmTest {
        val viewModel = newRecord()
        viewModel.updateWarmupMemo("メモ")
        viewModel.updateMistakeCorrectInput(AccentType.HEIBAN)
        viewModel.updateDrillNameInput("外")

        viewModel.clearMistakeInput()
        viewModel.clearDrillInput()
        viewModel.save()
        runCurrent()

        assertEquals(1, repository.added.size)
    }

    @Test
    fun `全部空にした編集は保存せずに知らせる`() = runVmTest {
        val viewModel = editing()
        viewModel.updateWarmupMemo("")
        viewModel.updateReadingMemo(" ")
        viewModel.removeDrillEntry(0)
        viewModel.removeDrillEntry(0)
        viewModel.removeMistakeEntry(0)

        viewModel.save()
        runCurrent()

        assertEquals(listOf<RecordEvent>(RecordEvent.Error("何か記録する内容を入力してください")), events)
        assertEquals(emptyList<PracticeSession>(), repository.updated)
    }

    @Test
    fun `追加できない入力は、状態を変えずに知らせる`() = runVmTest {
        val viewModel = newRecord()
        viewModel.updateDrillBpmInput("速い")
        viewModel.updateDrillNameInput("外郎売")

        viewModel.applyDrillInput()
        runCurrent()

        assertEquals("外郎売", viewModel.uiState.value.drillNameInput)
        assertEquals(listOf<RecordEvent>(RecordEvent.Error("BPMは数値で入力してください")), events)
    }

    // --- 変更の有無 ---

    @Test
    fun `編集は、変えたときだけ未保存の変更がある`() = runVmTest {
        val viewModel = editing()
        assertFalse(viewModel.hasUnsavedChanges())

        viewModel.updateWarmupMemo("直した")
        assertTrue(viewModel.hasUnsavedChanges())

        viewModel.updateWarmupMemo("リップロール")
        assertFalse(viewModel.hasUnsavedChanges())
    }

    @Test
    fun `読み込む前と、記録が無いときは、未保存の変更はない`() = runVmTest {
        repository.stored.value = saved
        assertFalse(RecordViewModel(repository, editSessionId = 100).hasUnsavedChanges())
        assertFalse(editing(session = null).hasUnsavedChanges())
    }

    /** 保存を途中で止めたり失敗させたりできる、偽の Repository */
    private class FakeRepository : PracticeSessionRepository {
        val stored = MutableStateFlow<PracticeSession?>(null)
        val requestedIds = mutableListOf<Long>()
        val added = mutableListOf<PracticeSession>()
        val updated = mutableListOf<PracticeSession>()
        var gate: CompletableDeferred<Unit>? = null
        var failure: Exception? = null

        override fun getSessionById(id: Long): Flow<PracticeSession?> {
            requestedIds += id
            return stored
        }

        override suspend fun addSession(session: PracticeSession) {
            gate?.await()
            failure?.let { throw it }
            added += session
        }

        override suspend fun updateSession(session: PracticeSession) {
            gate?.await()
            failure?.let { throw it }
            updated += session
        }

        override suspend fun deleteSession(session: PracticeSession) = error("使わない")
        override fun getAllSessions(): Flow<List<PracticeSession>> = emptyFlow()
        override fun searchSessions(keyword: String): Flow<List<PracticeSession>> = emptyFlow()
        override fun getSessionsBetween(from: LocalDate, to: LocalDate): Flow<List<PracticeSession>> = emptyFlow()
        override fun searchSessionsBetween(
            keyword: String,
            from: LocalDate,
            to: LocalDate
        ): Flow<List<PracticeSession>> = emptyFlow()
        override fun countByCorrectAccent(): Flow<List<Pair<AccentType, Int>>> = emptyFlow()
        override fun topMistakeWords(): Flow<List<Pair<String, Int>>> = emptyFlow()
        override fun getBpmHistory(): Flow<List<BpmHistoryPoint>> = emptyFlow()
        override fun getBestBpmByExercise(): Flow<Map<String, Int>> = emptyFlow()
        override fun getRatingHistory(): Flow<List<RatingHistoryPoint>> = emptyFlow()
        override fun getWeakSoundCounts(): Flow<List<Pair<KanaRow, Int>>> = emptyFlow()
        override fun getExerciseNames(): Flow<List<String>> = emptyFlow()
        override fun getPracticeDates(): Flow<List<LocalDate>> = emptyFlow()
    }
}
