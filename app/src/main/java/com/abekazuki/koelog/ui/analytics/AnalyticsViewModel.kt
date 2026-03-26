package com.abekazuki.koelog.ui.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.abekazuki.koelog.data.model.AccentType
import com.abekazuki.koelog.data.repository.MistakeRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class AnalyticsViewModel(
    repository: MistakeRepository
) : ViewModel() {

    val accentCounts: StateFlow<List<Pair<AccentType, Int>>> =
        repository.countByCorrectAccent()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val topWords: StateFlow<List<Pair<String, Int>>> =
        repository.topMistakeWords()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}
