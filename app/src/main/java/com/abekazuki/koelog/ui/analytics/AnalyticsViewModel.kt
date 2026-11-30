package com.abekazuki.koelog.ui.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.abekazuki.koelog.data.model.AccentType
import com.abekazuki.koelog.data.model.BpmHistoryPoint
import com.abekazuki.koelog.data.model.KanaRow
import com.abekazuki.koelog.data.model.PracticeStats
import com.abekazuki.koelog.data.model.RatingHistoryPoint
import com.abekazuki.koelog.data.repository.PracticeSessionRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

class AnalyticsViewModel(
    repository: PracticeSessionRepository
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
}
