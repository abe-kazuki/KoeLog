package com.abekazuki.koelog.feature.record.ui

import android.app.Application
import com.abekazuki.koelog.core.data.PracticeSessionRepository
import com.abekazuki.koelog.core.model.AccentType
import com.abekazuki.koelog.core.model.BpmHistoryPoint
import com.abekazuki.koelog.core.model.KanaRow
import com.abekazuki.koelog.core.model.PracticeSession
import com.abekazuki.koelog.core.model.RatingHistoryPoint
import com.abekazuki.koelog.core.model.SessionFilter
import com.abekazuki.koelog.core.model.VoiceRecord
import com.abekazuki.koelog.core.model.VoiceSecondsHistoryPoint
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
import java.time.LocalDate
import java.time.LocalDateTime

/** 記録画面の ViewModel のうち、発声の記録に関わる操作 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class RecordViewModelVoiceTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeRepository()
    private val events = mutableListOf<RecordEvent>()

    private val longTone = VoiceRecord(id = 5, exerciseName = "ロングトーン", seconds = 20, breathSupport = 3)
    private val saved = PracticeSession(
        id = 100,
        date = LocalDate.of(2026, 12, 1),
        warmupMemo = "ストレッチ",
        createdAt = LocalDateTime.of(2026, 12, 1, 9, 0),
        voiceRecords = listOf(longTone)
    )

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.collecting(viewModel: RecordViewModel): RecordViewModel {
        backgroundScope.launch { viewModel.events.collect { events += it } }
        runCurrent()
        return viewModel
    }

    private fun runVmTest(block: suspend TestScope.() -> Unit) = runTest(dispatcher, testBody = block)

    @Test
    fun `発声の種目名の候補は、発声のプリセットだけ`() = runVmTest {
        val viewModel = RecordViewModel(repository)

        assertEquals(listOf("ロングトーン", "腹式呼吸", "リップロール", "ハミング"), viewModel.voiceExerciseSuggestions)
    }

    @Test
    fun `新規で発声の記録を追加して保存すると、記録に入り入力は空に戻る`() = runVmTest {
        val viewModel = collecting(RecordViewModel(repository))

        viewModel.updateVoiceNameInput("ハミング")
        viewModel.updateVoiceSecondsInput("45")
        viewModel.updateVoiceBreath(4)
        viewModel.updateVoiceVolume(2)
        viewModel.updateVoicePitch(5)
        viewModel.updateVoiceMemoInput("鼻に響かせる")
        viewModel.applyVoiceInput()
        viewModel.save()
        runCurrent()

        assertEquals(
            listOf(
                VoiceRecord(
                    exerciseName = "ハミング",
                    seconds = 45,
                    breathSupport = 4,
                    volume = 2,
                    pitchStability = 5,
                    memo = "鼻に響かせる"
                )
            ),
            repository.added.single().voiceRecords
        )
        assertEquals(RecordUiState(), viewModel.uiState.value)
        assertEquals(listOf<RecordEvent>(RecordEvent.Saved), events)
    }

    @Test
    fun `範囲外の秒数は追加を断って知らせ、入力は残す`() = runVmTest {
        val viewModel = collecting(RecordViewModel(repository))

        viewModel.updateVoiceNameInput("ロングトーン")
        viewModel.updateVoiceSecondsInput("601")
        viewModel.applyVoiceInput()
        runCurrent()

        assertEquals(listOf<RecordEvent>(RecordEvent.Error(RecordUiState.VOICE_SECONDS_RANGE_MESSAGE)), events)
        assertEquals("601", viewModel.uiState.value.voiceSecondsInput)
        assertTrue(viewModel.uiState.value.voiceEntries.isEmpty())
    }

    @Test
    fun `発声の書きかけがあると保存せずに知らせる`() = runVmTest {
        val viewModel = collecting(RecordViewModel(repository))

        viewModel.updateWarmupMemo("ストレッチ")
        viewModel.updateVoiceNameInput("腹式呼吸")
        viewModel.save()
        runCurrent()

        assertTrue(repository.added.isEmpty())
        assertEquals(listOf<RecordEvent>(RecordEvent.Error(RecordUiState.PENDING_INPUT_MESSAGE)), events)
    }

    @Test
    fun `編集で発声の記録を押して直して保存すると、IDを保ったまま更新される`() = runVmTest {
        repository.stored.value = saved
        val viewModel = collecting(RecordViewModel(repository, editSessionId = 100))

        assertEquals(listOf(longTone), viewModel.uiState.value.voiceEntries)
        assertFalse(viewModel.hasUnsavedChanges())

        viewModel.startEditVoice(0)
        viewModel.updateVoiceSecondsInput("30")
        viewModel.applyVoiceInput()
        assertTrue(viewModel.hasUnsavedChanges())
        viewModel.save()
        runCurrent()

        assertEquals(listOf(longTone.copy(seconds = 30)), repository.updated.single().voiceRecords)
        assertEquals(100L, repository.updated.single().id)
    }

    @Test
    fun `編集で発声の記録を消して保存すると、空で更新される`() = runVmTest {
        repository.stored.value = saved
        val viewModel = collecting(RecordViewModel(repository, editSessionId = 100))

        viewModel.removeVoiceEntry(0)
        assertFalse(viewModel.requestClose())
        assertTrue(viewModel.uiState.value.isConfirmingDiscard)
        viewModel.cancelDiscard()
        viewModel.save()
        runCurrent()

        assertEquals(emptyList<VoiceRecord>(), repository.updated.single().voiceRecords)
    }

    private class FakeRepository : PracticeSessionRepository {
        val stored = MutableStateFlow<PracticeSession?>(null)
        val added = mutableListOf<PracticeSession>()
        val updated = mutableListOf<PracticeSession>()

        override fun getSessionById(id: Long): Flow<PracticeSession?> = stored
        override suspend fun addSession(session: PracticeSession) {
            added += session
        }

        override suspend fun updateSession(session: PracticeSession) {
            updated += session
        }

        override suspend fun deleteSession(session: PracticeSession) = error("使わない")
        override fun getAllSessions(): Flow<List<PracticeSession>> = emptyFlow()
        override fun getFilteredSessions(filter: SessionFilter): Flow<List<PracticeSession>> = emptyFlow()
        override fun countByCorrectAccent(): Flow<List<Pair<AccentType, Int>>> = emptyFlow()
        override fun topMistakeWords(): Flow<List<Pair<String, Int>>> = emptyFlow()
        override fun getBpmHistory(): Flow<List<BpmHistoryPoint>> = emptyFlow()
        override fun getBestBpmByExercise(): Flow<Map<String, Int>> = emptyFlow()
        override fun getRatingHistory(): Flow<List<RatingHistoryPoint>> = emptyFlow()
        override fun getWeakSoundCounts(): Flow<List<Pair<KanaRow, Int>>> = emptyFlow()
        override fun getExerciseNames(): Flow<List<String>> = emptyFlow()
        override fun getPracticeDates(): Flow<List<LocalDate>> = emptyFlow()
        override fun getVoiceSecondsHistory(): Flow<List<VoiceSecondsHistoryPoint>> = emptyFlow()
    }
}
