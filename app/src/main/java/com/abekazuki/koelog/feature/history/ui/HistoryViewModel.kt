package com.abekazuki.koelog.feature.history.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.abekazuki.koelog.core.model.AccentGroup
import com.abekazuki.koelog.core.model.PracticeSession
import com.abekazuki.koelog.core.model.RecordKind
import com.abekazuki.koelog.core.model.SessionFilter
import com.abekazuki.koelog.core.data.PracticeSessionRepository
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

    private val _accentGroup = MutableStateFlow<AccentGroup?>(null)
    /** 選んでいるアクセント型の分類。null なら絞り込まない */
    val accentGroup: StateFlow<AccentGroup?> = _accentGroup

    private val _recordKind = MutableStateFlow<RecordKind?>(null)
    /** 選んでいる記録の種類。null なら絞り込まない */
    val recordKind: StateFlow<RecordKind?> = _recordKind

    // 検索語の入力だけdebounceし、期間・アクセント型・種類の切り替えはすぐ反映する
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val sessions: StateFlow<List<PracticeSession>> = combine(
        _query.debounce(200),
        _period,
        _accentGroup,
        _recordKind
    ) { keyword, period, accentGroup, recordKind ->
        val range = period.range(today())
        SessionFilter(
            keyword = keyword,
            accentGroup = accentGroup,
            recordKind = recordKind,
            from = range?.start,
            to = range?.endInclusive
        )
    }
        .flatMapLatest { filter -> repository.getFilteredSessions(filter) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun updateQuery(keyword: String) {
        _query.value = keyword
    }

    fun updatePeriod(period: HistoryPeriod) {
        _period.value = period
    }

    /** 選べるのは 1 つだけ。選んでいるものをもう一度押すと解除し、別のものを押すと切り替える */
    fun toggleAccentGroup(group: AccentGroup) {
        _accentGroup.value = if (_accentGroup.value == group) null else group
    }

    /** アクセント型と同じく、選べるのは 1 つだけ。もう一度押すと解除し、別のものを押すと切り替える */
    fun toggleRecordKind(kind: RecordKind) {
        _recordKind.value = if (_recordKind.value == kind) null else kind
    }

    fun delete(session: PracticeSession) {
        viewModelScope.launch {
            repository.deleteSession(session)
        }
    }
}
