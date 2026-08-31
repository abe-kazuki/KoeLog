package com.abekazuki.koelog.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.abekazuki.koelog.data.model.PracticeSession
import com.abekazuki.koelog.data.repository.PracticeSessionRepository
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(FlowPreview::class)
class HistoryViewModel(
    private val repository: PracticeSessionRepository
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val sessions: StateFlow<List<PracticeSession>> = _query
        .debounce(200)
        .flatMapLatest { keyword ->
            if (keyword.isBlank()) repository.getAllSessions() else repository.searchSessions(keyword)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun updateQuery(keyword: String) {
        _query.value = keyword
    }

    fun delete(session: PracticeSession) {
        viewModelScope.launch {
            repository.deleteSession(session)
        }
    }
}
