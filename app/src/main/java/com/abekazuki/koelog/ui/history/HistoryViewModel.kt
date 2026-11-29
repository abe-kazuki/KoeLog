package com.abekazuki.koelog.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.abekazuki.koelog.data.model.PracticeSession
import com.abekazuki.koelog.data.repository.PracticeSessionRepository
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(FlowPreview::class)
class HistoryViewModel(
    private val repository: PracticeSessionRepository,
    private val today: () -> LocalDate = LocalDate::now
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query

    private val _period = MutableStateFlow(HistoryPeriod.ALL)
    val period: StateFlow<HistoryPeriod> = _period

    // 検索語の入力だけdebounceし、期間の切り替えはすぐ反映する
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val sessions: StateFlow<List<PracticeSession>> = combine(_query.debounce(200), _period) { keyword, period ->
        keyword to period.range(today())
    }
        .flatMapLatest { (keyword, range) ->
            when {
                range == null && keyword.isBlank() -> repository.getAllSessions()
                range == null -> repository.searchSessions(keyword)
                keyword.isBlank() -> repository.getSessionsBetween(range.start, range.endInclusive)
                else -> repository.searchSessionsBetween(keyword, range.start, range.endInclusive)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun updateQuery(keyword: String) {
        _query.value = keyword
    }

    fun updatePeriod(period: HistoryPeriod) {
        _period.value = period
    }

    fun delete(session: PracticeSession) {
        viewModelScope.launch {
            repository.deleteSession(session)
        }
    }
}
