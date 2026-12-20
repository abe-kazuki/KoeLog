package com.abekazuki.koelog.feature.analytics.ui

import android.app.Application
import com.abekazuki.koelog.core.data.PracticeSessionRepository
import com.abekazuki.koelog.core.model.AccentType
import com.abekazuki.koelog.core.model.BpmHistoryPoint
import com.abekazuki.koelog.core.model.KanaRow
import com.abekazuki.koelog.core.model.PracticeSession
import com.abekazuki.koelog.core.model.RatingHistoryPoint
import com.abekazuki.koelog.core.model.SessionFilter
import com.abekazuki.koelog.core.model.VoiceSecondsHistoryPoint
import com.abekazuki.koelog.feature.analytics.data.export.CsvFileExporter
import com.abekazuki.koelog.feature.analytics.model.VoiceSecondsTrend
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class AnalyticsViewModelVoiceTest {

    private val mainDispatcher = UnconfinedTestDispatcher()
    private val repository = VoiceFakeRepository()

    @Before
    fun setUp() = Dispatchers.setMain(mainDispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun newViewModel() = AnalyticsViewModel(
        repository = repository,
        csvFileExporter = object : CsvFileExporter {
            override suspend fun export(csv: String, fileName: String): String = error("使わない")
        },
        today = { LocalDate.of(2026, 12, 5) },
        ioDispatcher = mainDispatcher
    )

    private fun point(name: String, seconds: Int, day: Int) =
        VoiceSecondsHistoryPoint(exerciseName = name, seconds = seconds, date = LocalDate.of(2026, 12, day))

    @Test
    fun `秒数を入れた発声の記録が無ければ推移は空`() = runTest(mainDispatcher) {
        val viewModel = newViewModel()
        backgroundScope.launch { viewModel.voiceSecondsTrends.collect {} }

        assertEquals(emptyList<VoiceSecondsTrend>(), viewModel.voiceSecondsTrends.value)
    }

    @Test
    fun `秒数の記録があれば種目別の推移と最長が入る`() = runTest(mainDispatcher) {
        repository.voiceHistory.value = listOf(
            point("ロングトーン", 20, 1),
            point("ハミング", 12, 2),
            point("ロングトーン", 35, 3)
        )
        val viewModel = newViewModel()
        backgroundScope.launch { viewModel.voiceSecondsTrends.collect {} }

        assertEquals(
            listOf(
                VoiceSecondsTrend("ロングトーン", recentSeconds = listOf(20, 35), bestSeconds = 35),
                VoiceSecondsTrend("ハミング", recentSeconds = listOf(12), bestSeconds = 12)
            ),
            viewModel.voiceSecondsTrends.value
        )
    }

    @Test
    fun `記録が増えると推移も更新される`() = runTest(mainDispatcher) {
        val viewModel = newViewModel()
        backgroundScope.launch { viewModel.voiceSecondsTrends.collect {} }

        repository.voiceHistory.value = listOf(point("腹式呼吸", 40, 4))

        assertEquals(
            listOf(VoiceSecondsTrend("腹式呼吸", recentSeconds = listOf(40), bestSeconds = 40)),
            viewModel.voiceSecondsTrends.value
        )
    }

    /** 発声の秒数の推移だけを差し替えられる偽の Repository。書き込みは使わない */
    private class VoiceFakeRepository : PracticeSessionRepository {
        val voiceHistory = MutableStateFlow<List<VoiceSecondsHistoryPoint>>(emptyList())

        override fun getVoiceSecondsHistory(): Flow<List<VoiceSecondsHistoryPoint>> = voiceHistory

        override suspend fun addSession(session: PracticeSession) = error("使わない")
        override suspend fun updateSession(session: PracticeSession) = error("使わない")
        override suspend fun deleteSession(session: PracticeSession) = error("使わない")
        override fun getAllSessions(): Flow<List<PracticeSession>> = emptyFlow()
        override fun getFilteredSessions(filter: SessionFilter): Flow<List<PracticeSession>> = emptyFlow()
        override fun getSessionById(id: Long): Flow<PracticeSession?> = emptyFlow()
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
