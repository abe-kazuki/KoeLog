package com.abekazuki.koelog.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.abekazuki.koelog.data.model.Mistake
import com.abekazuki.koelog.data.repository.MistakeRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HistoryViewModel(
    private val repository: MistakeRepository
) : ViewModel() {

    val mistakes: StateFlow<List<Mistake>> = repository.getAllMistakes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun delete(mistake: Mistake) {
        viewModelScope.launch {
            repository.deleteMistake(mistake)
        }
    }
}
