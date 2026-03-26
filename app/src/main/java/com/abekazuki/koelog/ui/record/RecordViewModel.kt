package com.abekazuki.koelog.ui.record

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.abekazuki.koelog.data.model.AccentType
import com.abekazuki.koelog.data.model.Mistake
import com.abekazuki.koelog.data.repository.MistakeRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class RecordUiState(
    val word: String = "",
    val correctAccent: AccentType? = null,
    val wrongAccent: AccentType? = null,
    val memo: String = ""
)

sealed class RecordEvent {
    data object Saved : RecordEvent()
    data class Error(val message: String) : RecordEvent()
}

class RecordViewModel(
    private val repository: MistakeRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecordUiState())
    val uiState: StateFlow<RecordUiState> = _uiState

    private val _events = MutableSharedFlow<RecordEvent>()
    val events: SharedFlow<RecordEvent> = _events

    fun updateWord(word: String) {
        _uiState.value = _uiState.value.copy(word = word)
    }

    fun updateCorrectAccent(accent: AccentType) {
        _uiState.value = _uiState.value.copy(correctAccent = accent)
    }

    fun updateWrongAccent(accent: AccentType) {
        _uiState.value = _uiState.value.copy(wrongAccent = accent)
    }

    fun updateMemo(memo: String) {
        _uiState.value = _uiState.value.copy(memo = memo)
    }

    fun save() {
        val state = _uiState.value

        viewModelScope.launch {
            when {
                state.word.isBlank() -> {
                    _events.emit(RecordEvent.Error("単語を入力してください"))
                }
                state.correctAccent == null || state.wrongAccent == null -> {
                    _events.emit(RecordEvent.Error("アクセント型を選択してください"))
                }
                state.correctAccent == state.wrongAccent -> {
                    _events.emit(RecordEvent.Error("正しいアクセントと間違えたアクセントが同じです"))
                }
                else -> {
                    repository.addMistake(
                        Mistake(
                            word = state.word.trim(),
                            correctAccent = state.correctAccent,
                            wrongAccent = state.wrongAccent,
                            memo = state.memo.trim()
                        )
                    )
                    _uiState.value = RecordUiState()
                    _events.emit(RecordEvent.Saved)
                }
            }
        }
    }
}
