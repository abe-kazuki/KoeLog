package com.abekazuki.koelog.feature.history.ui

import com.abekazuki.koelog.core.model.AccentGroup
import com.abekazuki.koelog.core.model.AccentType
import com.abekazuki.koelog.core.model.BpmHistoryPoint
import com.abekazuki.koelog.core.model.KanaRow
import com.abekazuki.koelog.core.model.PracticeSession
import com.abekazuki.koelog.core.model.RatingHistoryPoint
import com.abekazuki.koelog.core.model.RecordKind
import com.abekazuki.koelog.core.model.SessionFilter
import com.abekazuki.koelog.core.model.VoiceSecondsHistoryPoint
import com.abekazuki.koelog.core.data.PracticeSessionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeRepository()

    /** 水曜日。今週は 12/7（月）〜12/13（日） */
    private val today = LocalDate.of(2026, 12, 9)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    /** 一覧を購読しておき（WhileSubscribed のため）、debounce を含めて待っている処理を進める */
    private fun TestScope.newViewModel(): HistoryViewModel {
        val viewModel = HistoryViewModel(repository, today = { today })
        backgroundScope.launch { viewModel.sessions.collect {} }
        advanceUntilIdle()
        return viewModel
    }

    private fun runVmTest(block: suspend TestScope.() -> Unit) = runTest(dispatcher, testBody = block)

    @Test
    fun `何も絞り込まないときは条件なしで取得する`() = runVmTest {
        newViewModel()

        assertEquals(SessionFilter(), repository.filters.last())
    }

    @Test
    fun `検索語と期間とアクセント型をまとめて1つの条件にする`() = runVmTest {
        val viewModel = newViewModel()

        viewModel.updateQuery("雨")
        viewModel.updatePeriod(HistoryPeriod.THIS_WEEK)
        viewModel.toggleAccentGroup(AccentGroup.NAKADAKA)
        advanceUntilIdle()

        assertEquals(
            SessionFilter(
                keyword = "雨",
                accentGroup = AccentGroup.NAKADAKA,
                from = LocalDate.of(2026, 12, 7),
                to = LocalDate.of(2026, 12, 13)
            ),
            repository.filters.last()
        )
    }

    @Test
    fun `同じアクセント型をもう一度押すと解除する`() = runVmTest {
        val viewModel = newViewModel()

        viewModel.toggleAccentGroup(AccentGroup.HEIBAN)
        advanceUntilIdle()
        assertEquals(AccentGroup.HEIBAN, viewModel.accentGroup.value)
        assertEquals(AccentGroup.HEIBAN, repository.filters.last().accentGroup)

        viewModel.toggleAccentGroup(AccentGroup.HEIBAN)
        advanceUntilIdle()
        assertNull(viewModel.accentGroup.value)
        assertEquals(SessionFilter(), repository.filters.last())
    }

    @Test
    fun `別のアクセント型を押すと選択が切り替わる`() = runVmTest {
        val viewModel = newViewModel()

        viewModel.toggleAccentGroup(AccentGroup.ATAMADAKA)
        viewModel.toggleAccentGroup(AccentGroup.ODAKA)
        advanceUntilIdle()

        assertEquals(AccentGroup.ODAKA, viewModel.accentGroup.value)
        assertEquals(AccentGroup.ODAKA, repository.filters.last().accentGroup)
    }

    @Test
    fun `空白だけの検索語は検索語なしとして扱う`() = runVmTest {
        val viewModel = newViewModel()

        viewModel.updateQuery("  ")
        advanceUntilIdle()

        // 検索語はそのまま渡し、絞り込むかどうかは条件の側で判定する
        val filter = repository.filters.last()
        assertEquals("  ", filter.keyword)
        assertFalse(filter.hasKeyword)
    }

    @Test
    fun `種類を選ぶと条件に入る`() = runVmTest {
        val viewModel = newViewModel()

        viewModel.toggleRecordKind(RecordKind.VOICE)
        advanceUntilIdle()

        assertEquals(RecordKind.VOICE, viewModel.recordKind.value)
        assertEquals(SessionFilter(recordKind = RecordKind.VOICE), repository.filters.last())
    }

    @Test
    fun `同じ種類をもう一度選ぶと解除される`() = runVmTest {
        val viewModel = newViewModel()

        viewModel.toggleRecordKind(RecordKind.DRILL)
        advanceUntilIdle()
        assertEquals(RecordKind.DRILL, repository.filters.last().recordKind)

        viewModel.toggleRecordKind(RecordKind.DRILL)
        advanceUntilIdle()
        assertNull(viewModel.recordKind.value)
        assertEquals(SessionFilter(), repository.filters.last())
    }

    @Test
    fun `別の種類を選ぶと切り替わる`() = runVmTest {
        val viewModel = newViewModel()

        viewModel.toggleRecordKind(RecordKind.VOICE)
        advanceUntilIdle()
        viewModel.toggleRecordKind(RecordKind.MISTAKE)
        advanceUntilIdle()

        assertEquals(RecordKind.MISTAKE, viewModel.recordKind.value)
        assertEquals(RecordKind.MISTAKE, repository.filters.last().recordKind)
    }

    @Test
    fun `種類はdebounceを待たずにすぐ反映される`() = runVmTest {
        val viewModel = newViewModel()
        val countBefore = repository.filters.size

        viewModel.toggleRecordKind(RecordKind.VOICE)
        // 時間を進めずに、いま実行できる処理だけを進める
        runCurrent()

        assertEquals(countBefore + 1, repository.filters.size)
        assertEquals(RecordKind.VOICE, repository.filters.last().recordKind)
    }

    @Test
    fun `種類は検索語と期間とアクセント型と一緒に条件に入る`() = runVmTest {
        val viewModel = newViewModel()

        viewModel.updateQuery("雨")
        viewModel.updatePeriod(HistoryPeriod.THIS_WEEK)
        viewModel.toggleAccentGroup(AccentGroup.NAKADAKA)
        viewModel.toggleRecordKind(RecordKind.MISTAKE)
        advanceUntilIdle()

        assertEquals(
            SessionFilter(
                keyword = "雨",
                accentGroup = AccentGroup.NAKADAKA,
                recordKind = RecordKind.MISTAKE,
                from = LocalDate.of(2026, 12, 7),
                to = LocalDate.of(2026, 12, 13)
            ),
            repository.filters.last()
        )
    }

    /** [getFilteredSessions] に渡された条件を記録する偽の Repository */
    private class FakeRepository : PracticeSessionRepository {
        val filters = mutableListOf<SessionFilter>()

        override fun getFilteredSessions(filter: SessionFilter): Flow<List<PracticeSession>> {
            filters += filter
            return flowOf(emptyList())
        }

        override suspend fun deleteSession(session: PracticeSession) = Unit
        override fun getAllSessions(): Flow<List<PracticeSession>> = error("使わない")
        override fun getSessionById(id: Long): Flow<PracticeSession?> = error("使わない")
        override suspend fun addSession(session: PracticeSession) = error("使わない")
        override suspend fun updateSession(session: PracticeSession) = error("使わない")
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
