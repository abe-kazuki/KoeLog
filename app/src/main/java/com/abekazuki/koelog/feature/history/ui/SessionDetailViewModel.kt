package com.abekazuki.koelog.feature.history.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.abekazuki.koelog.core.model.PracticeSession
import com.abekazuki.koelog.core.data.PracticeSessionRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SessionDetailViewModel(
    private val repository: PracticeSessionRepository,
    sessionId: Long
) : ViewModel() {

    val session: StateFlow<PracticeSession?> = repository.getSessionById(sessionId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun delete(session: PracticeSession) {
        viewModelScope.launch {
            repository.deleteSession(session)
        }
    }
}
