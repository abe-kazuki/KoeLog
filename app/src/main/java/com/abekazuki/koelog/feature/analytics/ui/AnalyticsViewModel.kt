package com.abekazuki.koelog.feature.analytics.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.abekazuki.koelog.feature.analytics.data.export.CsvFileExporter
import com.abekazuki.koelog.core.model.AccentType
import com.abekazuki.koelog.core.model.BpmHistoryPoint
import com.abekazuki.koelog.core.model.KanaRow
import com.abekazuki.koelog.feature.analytics.model.PracticeLogCsv
import com.abekazuki.koelog.feature.analytics.model.PracticeStats
import com.abekazuki.koelog.feature.analytics.model.VoiceSecondsTrend
import com.abekazuki.koelog.core.model.RatingHistoryPoint
import com.abekazuki.koelog.core.data.PracticeSessionRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * @param today ファイル名の日付。テストで固定するために差し替えられる
 * @param ioDispatcher 書き出しの読み出し・組み立て・書き込みを行う場所。
 *   メインスレッドで処理しないことをテストで確かめるために差し替えられる
 */
class AnalyticsViewModel(
    private val repository: PracticeSessionRepository,
    private val csvFileExporter: CsvFileExporter,
    private val today: () -> LocalDate = { LocalDate.now() },
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    val accentCounts: StateFlow<List<Pair<AccentType, Int>>> =
        repository.countByCorrectAccent()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val topWords: StateFlow<List<Pair<String, Int>>> =
        repository.topMistakeWords()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bpmHistory: StateFlow<List<BpmHistoryPoint>> =
        repository.getBpmHistory()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bestBpmByExercise: StateFlow<Map<String, Int>> =
        repository.getBestBpmByExercise()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    /** 発声の秒数の推移（種目別）。秒数を入れた発声の記録が無ければ空 */
    val voiceSecondsTrends: StateFlow<List<VoiceSecondsTrend>> =
        repository.getVoiceSecondsHistory()
            .map { points -> VoiceSecondsTrend.from(points) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ratingHistory: StateFlow<List<RatingHistoryPoint>> =
        repository.getRatingHistory()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val weakSoundCounts: StateFlow<List<Pair<KanaRow, Int>>> =
        repository.getWeakSoundCounts()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val practiceStats: StateFlow<PracticeStats> =
        repository.getPracticeDates()
            .map { dates -> PracticeStats.from(dates, LocalDate.now()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PracticeStats.EMPTY)

    private val _exportState = MutableStateFlow(ExportState())
    val exportState: StateFlow<ExportState> = _exportState.asStateFlow()

    /**
     * 全記録を CSV に書き出す。書き出し中に呼ばれても何もしない。
     * 履歴画面の絞り込みとは関係なく、すべての記録を使う。記録は読むだけで変えない。
     */
    fun exportCsv() {
        val current = _exportState.value
        if (current.isExporting) return
        // 呼ばれるスレッドに頼らず二重開始を防ぐため、確認と切り替えを 1 回の compareAndSet で行う。
        // 処理されずに残っていた前の結果もここで消し、共有シートが二重に開かないようにする
        if (!_exportState.compareAndSet(current, ExportState(isExporting = true, result = null))) return

        viewModelScope.launch {
            val result = try {
                withContext(ioDispatcher) {
                    val sessions = repository.getAllSessions().first()
                    if (sessions.isEmpty()) {
                        ExportResult.NoRecords
                    } else {
                        val csv = PracticeLogCsv.build(sessions)
                        ExportResult.Ready(csvFileExporter.export(csv, PracticeLogCsv.fileName(today())))
                    }
                }
            } catch (e: CancellationException) {
                // 画面を離れて破棄されたときは失敗ではないので、そのまま伝える
                throw e
            } catch (e: Exception) {
                // 画面には原因を出さないので、調べられるよう例外だけをログに残す（CSV の中身は出さない）
                Log.w(TAG, "CSVの書き出しに失敗しました", e)
                ExportResult.Failed
            }
            _exportState.value = ExportState(isExporting = false, result = result)
        }
    }

    /** 画面が結果を処理したあとに呼ぶ。作り直された画面で同じ結果を二度処理しないため */
    fun onExportResultHandled() {
        _exportState.update { it.copy(result = null) }
    }

    private companion object {
        const val TAG = "AnalyticsViewModel"
    }
}
