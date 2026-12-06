package com.abekazuki.koelog.ui.analytics

import android.app.Application
import com.abekazuki.koelog.data.export.CsvFileExporter
import com.abekazuki.koelog.data.model.AccentType
import com.abekazuki.koelog.data.model.BpmHistoryPoint
import com.abekazuki.koelog.data.model.KanaRow
import com.abekazuki.koelog.data.model.PracticeLogCsv
import com.abekazuki.koelog.data.model.PracticeSession
import com.abekazuki.koelog.data.model.RatingHistoryPoint
import com.abekazuki.koelog.data.repository.PracticeSessionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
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

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class AnalyticsViewModelTest {

    private val mainDispatcher = StandardTestDispatcher()

    /** メインとは別のスケジューラにして、進めるまで書き出しが動かないことを確かめられるようにする */
    private val ioDispatcher = StandardTestDispatcher()

    private val repository = FakeRepository()
    private val exporter = FakeCsvFileExporter()

    private val sessions = listOf(
        PracticeSession(date = LocalDate.of(2026, 12, 1)),
        PracticeSession(date = LocalDate.of(2026, 11, 20))
    )
    private val uri = "content://com.abekazuki.koelog.fileprovider/exports/koelog_20261205.csv"

    @Before
    fun setUp() = Dispatchers.setMain(mainDispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun newViewModel() = AnalyticsViewModel(
        repository = repository,
        csvFileExporter = exporter,
        today = { LocalDate.of(2026, 12, 5) },
        ioDispatcher = ioDispatcher
    )

    /** メインと ioDispatcher の両方で、待っている処理をすべて進める */
    private fun TestScope.advanceAll() {
        runCurrent()
        ioDispatcher.scheduler.advanceUntilIdle()
        runCurrent()
    }

    private fun runVmTest(block: suspend TestScope.() -> Unit) = runTest(mainDispatcher, testBody = block)

    @Test
    fun `書き出せたら、ReadyにURIが入り書き出し中が終わる`() = runVmTest {
        repository.sessions = sessions
        exporter.uri = uri
        val viewModel = newViewModel()

        viewModel.exportCsv()
        advanceAll()

        assertEquals(ExportState(isExporting = false, result = ExportResult.Ready(uri)), viewModel.exportState.value)
    }

    @Test
    fun `今日の日付のファイル名と、全記録から作ったCSVが書き出しに渡る`() = runVmTest {
        repository.sessions = sessions
        val viewModel = newViewModel()

        viewModel.exportCsv()
        advanceAll()

        assertEquals(listOf(PracticeLogCsv.build(sessions) to "koelog_20261205.csv"), exporter.calls)
    }

    @Test
    fun `ioDispatcherを進めるまで、読み出しも書き出しもメインでは行わない`() = runVmTest {
        repository.sessions = sessions
        val viewModel = newViewModel()

        viewModel.exportCsv()
        runCurrent()

        assertTrue(viewModel.exportState.value.isExporting)
        assertEquals(0, repository.readCount)
        assertEquals(0, exporter.calls.size)

        ioDispatcher.scheduler.advanceUntilIdle()
        runCurrent()

        assertEquals(1, repository.readCount)
        assertEquals(1, exporter.calls.size)
        assertFalse(viewModel.exportState.value.isExporting)
    }

    @Test
    fun `書き出し中にもう一度押しても無視され、書き出しは1回だけ`() = runVmTest {
        repository.sessions = sessions
        val viewModel = newViewModel()

        viewModel.exportCsv()
        runCurrent()
        assertTrue(viewModel.exportState.value.isExporting)
        viewModel.exportCsv()
        advanceAll()

        assertEquals(1, repository.readCount)
        assertEquals(1, exporter.calls.size)
        assertEquals(ExportResult.Ready(exporter.uri), viewModel.exportState.value.result)
    }

    @Test
    fun `記録が0件なら、ファイルを作らずNoRecordsになる`() = runVmTest {
        repository.sessions = emptyList()
        val viewModel = newViewModel()

        viewModel.exportCsv()
        advanceAll()

        assertEquals(ExportState(isExporting = false, result = ExportResult.NoRecords), viewModel.exportState.value)
        assertEquals(0, exporter.calls.size)
    }

    @Test
    fun `書き込みに失敗したら、落ちずにFailedになり書き出し中が終わる`() = runVmTest {
        repository.sessions = sessions
        exporter.failure = IOException("試験のための失敗")
        val viewModel = newViewModel()

        viewModel.exportCsv()
        advanceAll()

        assertEquals(ExportState(isExporting = false, result = ExportResult.Failed), viewModel.exportState.value)
    }

    @Test
    fun `結果を処理したら消え、次に押すと新しい書き出しが始まる`() = runVmTest {
        repository.sessions = sessions
        val viewModel = newViewModel()
        viewModel.exportCsv()
        advanceAll()

        viewModel.onExportResultHandled()
        assertEquals(ExportState(), viewModel.exportState.value)

        viewModel.exportCsv()
        runCurrent()
        assertEquals(ExportState(isExporting = true, result = null), viewModel.exportState.value)
        advanceAll()

        assertEquals(2, exporter.calls.size)
        assertEquals(ExportResult.Ready(exporter.uri), viewModel.exportState.value.result)
    }

    @Test
    fun `記録0件でNoRecordsになったあとも、次に押すと新しい書き出しが始まる`() = runVmTest {
        repository.sessions = emptyList()
        val viewModel = newViewModel()
        viewModel.exportCsv()
        advanceAll()
        assertEquals(ExportResult.NoRecords, viewModel.exportState.value.result)

        repository.sessions = sessions
        viewModel.exportCsv()
        runCurrent()
        assertEquals(ExportState(isExporting = true, result = null), viewModel.exportState.value)
        advanceAll()

        assertEquals(2, repository.readCount)
        assertEquals(ExportState(isExporting = false, result = ExportResult.Ready(exporter.uri)), viewModel.exportState.value)
    }

    @Test
    fun `Failedのあとにやり直せて、成功すればReadyになる`() = runVmTest {
        repository.sessions = sessions
        exporter.failure = IOException("試験のための失敗")
        val viewModel = newViewModel()
        viewModel.exportCsv()
        advanceAll()
        assertEquals(ExportResult.Failed, viewModel.exportState.value.result)

        exporter.failure = null
        viewModel.exportCsv()
        advanceAll()

        assertEquals(2, exporter.calls.size)
        assertEquals(ExportState(isExporting = false, result = ExportResult.Ready(exporter.uri)), viewModel.exportState.value)
    }

    @Test
    fun `結果を処理する前でも次の書き出しが始まり、前の結果は消える`() = runVmTest {
        repository.sessions = sessions
        val viewModel = newViewModel()
        viewModel.exportCsv()
        advanceAll()
        assertEquals(ExportResult.Ready(exporter.uri), viewModel.exportState.value.result)

        // onExportResultHandled を呼ばずに、もう一度押す
        viewModel.exportCsv()
        runCurrent()
        assertEquals(ExportState(isExporting = true, result = null), viewModel.exportState.value)
        advanceAll()

        assertEquals(2, exporter.calls.size)
        assertEquals(ExportResult.Ready(exporter.uri), viewModel.exportState.value.result)
    }

    @Test
    fun `書き出しに失敗しても、Repositoryの書き込み系の関数は呼ばれない`() = runVmTest {
        repository.sessions = sessions
        exporter.failure = IOException("試験のための失敗")
        val viewModel = newViewModel()

        viewModel.exportCsv()
        advanceAll()

        assertEquals(ExportResult.Failed, viewModel.exportState.value.result)
        assertEquals(1, repository.readCount)
        assertEquals(0, repository.writeCount)
    }

    /** 書き出しに要る全記録の読み出しだけを返し、読み出しと書き込みの回数を数える偽の Repository */
    private class FakeRepository : PracticeSessionRepository {
        var sessions: List<PracticeSession> = emptyList()
        var readCount = 0

        /** 書き込み系の呼び出し回数。例外は ViewModel の中で Failed に変わり見えなくなるので、回数で確かめる */
        var writeCount = 0

        override fun getAllSessions(): Flow<List<PracticeSession>> = flow {
            readCount++
            emit(sessions)
        }

        override suspend fun addSession(session: PracticeSession) = recordWrite()
        override suspend fun updateSession(session: PracticeSession) = recordWrite()
        override suspend fun deleteSession(session: PracticeSession) = recordWrite()

        private fun recordWrite(): Nothing {
            writeCount++
            error("書き出しでは記録を変えない")
        }
        override fun searchSessions(keyword: String): Flow<List<PracticeSession>> = emptyFlow()
        override fun getSessionsBetween(from: LocalDate, to: LocalDate): Flow<List<PracticeSession>> = emptyFlow()
        override fun searchSessionsBetween(
            keyword: String,
            from: LocalDate,
            to: LocalDate
        ): Flow<List<PracticeSession>> = emptyFlow()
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

    /** 渡された CSV とファイル名を記録し、URI を返すか指定の例外を投げる */
    private class FakeCsvFileExporter : CsvFileExporter {
        val calls = mutableListOf<Pair<String, String>>()
        var uri = "content://test/exports/koelog.csv"
        var failure: Exception? = null

        override suspend fun export(csv: String, fileName: String): String {
            calls += csv to fileName
            failure?.let { throw it }
            return uri
        }
    }
}
