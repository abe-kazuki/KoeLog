package com.abekazuki.koelog.ui.record

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.abekazuki.koelog.data.model.AccentType
import com.abekazuki.koelog.data.model.BpmRecord
import com.abekazuki.koelog.data.model.Mistake
import com.abekazuki.koelog.data.model.PracticeSession
import com.abekazuki.koelog.data.repository.PracticeSessionRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

data class MistakeDraft(
    val word: String,
    val correctAccent: AccentType,
    val wrongAccent: AccentType,
    val memo: String = ""
)

data class RecordUiState(
    val date: LocalDate = LocalDate.now(),
    val warmupMemo: String = "",
    val readingMemo: String = "",
    val bpmExerciseInput: String = "",
    val bpmValueInput: String = "",
    val bpmEntries: List<BpmRecord> = emptyList(),
    val mistakeWordInput: String = "",
    val mistakeCorrectInput: AccentType? = null,
    val mistakeWrongInput: AccentType? = null,
    val mistakeMemoInput: String = "",
    val mistakeEntries: List<MistakeDraft> = emptyList()
)

sealed class RecordEvent {
    data object Saved : RecordEvent()
    data class Error(val message: String) : RecordEvent()
}

class RecordViewModel(
    private val repository: PracticeSessionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecordUiState())
    val uiState: StateFlow<RecordUiState> = _uiState

    private val _events = MutableSharedFlow<RecordEvent>()
    val events: SharedFlow<RecordEvent> = _events

    fun updateDate(date: LocalDate) {
        _uiState.value = _uiState.value.copy(date = date)
    }

    fun updateWarmupMemo(memo: String) {
        _uiState.value = _uiState.value.copy(warmupMemo = memo)
    }

    fun updateReadingMemo(memo: String) {
        _uiState.value = _uiState.value.copy(readingMemo = memo)
    }

    fun updateBpmExerciseInput(value: String) {
        _uiState.value = _uiState.value.copy(bpmExerciseInput = value)
    }

    fun updateBpmValueInput(value: String) {
        _uiState.value = _uiState.value.copy(bpmValueInput = value)
    }

    fun addBpmEntry() {
        val state = _uiState.value
        val bpm = state.bpmValueInput.toIntOrNull()

        viewModelScope.launch {
            when {
                state.bpmExerciseInput.isBlank() -> _events.emit(RecordEvent.Error("種目名を入力してください"))
                bpm == null -> _events.emit(RecordEvent.Error("BPMは数値で入力してください"))
                else -> {
                    _uiState.value = state.copy(
                        bpmEntries = state.bpmEntries + BpmRecord(exerciseName = state.bpmExerciseInput.trim(), bpm = bpm),
                        bpmExerciseInput = "",
                        bpmValueInput = ""
                    )
                }
            }
        }
    }

    fun removeBpmEntry(index: Int) {
        val entries = _uiState.value.bpmEntries.toMutableList()
        entries.removeAt(index)
        _uiState.value = _uiState.value.copy(bpmEntries = entries)
    }

    fun updateMistakeWordInput(value: String) {
        _uiState.value = _uiState.value.copy(mistakeWordInput = value)
    }

    fun updateMistakeCorrectInput(accent: AccentType) {
        _uiState.value = _uiState.value.copy(mistakeCorrectInput = accent)
    }

    fun updateMistakeWrongInput(accent: AccentType) {
        _uiState.value = _uiState.value.copy(mistakeWrongInput = accent)
    }

    fun updateMistakeMemoInput(value: String) {
        _uiState.value = _uiState.value.copy(mistakeMemoInput = value)
    }

    fun addMistakeEntry() {
        val state = _uiState.value

        viewModelScope.launch {
            when {
                state.mistakeWordInput.isBlank() -> _events.emit(RecordEvent.Error("単語を入力してください"))
                state.mistakeCorrectInput == null || state.mistakeWrongInput == null ->
                    _events.emit(RecordEvent.Error("アクセント型を選択してください"))
                state.mistakeCorrectInput == state.mistakeWrongInput ->
                    _events.emit(RecordEvent.Error("正しいアクセントと間違えたアクセントが同じです"))
                else -> {
                    _uiState.value = state.copy(
                        mistakeEntries = state.mistakeEntries + MistakeDraft(
                            word = state.mistakeWordInput.trim(),
                            correctAccent = state.mistakeCorrectInput,
                            wrongAccent = state.mistakeWrongInput,
                            memo = state.mistakeMemoInput.trim()
                        ),
                        mistakeWordInput = "",
                        mistakeCorrectInput = null,
                        mistakeWrongInput = null,
                        mistakeMemoInput = ""
                    )
                }
            }
        }
    }

    fun removeMistakeEntry(index: Int) {
        val entries = _uiState.value.mistakeEntries.toMutableList()
        entries.removeAt(index)
        _uiState.value = _uiState.value.copy(mistakeEntries = entries)
    }

    fun save() {
        val state = _uiState.value

        viewModelScope.launch {
            val isEmpty = state.warmupMemo.isBlank() &&
                state.readingMemo.isBlank() &&
                state.bpmEntries.isEmpty() &&
                state.mistakeEntries.isEmpty()

            if (isEmpty) {
                _events.emit(RecordEvent.Error("何か記録する内容を入力してください"))
                return@launch
            }

            repository.addSession(
                PracticeSession(
                    date = state.date,
                    warmupMemo = state.warmupMemo.trim(),
                    readingMemo = state.readingMemo.trim(),
                    bpmRecords = state.bpmEntries,
                    mistakes = state.mistakeEntries.map {
                        Mistake(
                            word = it.word,
                            correctAccent = it.correctAccent,
                            wrongAccent = it.wrongAccent,
                            memo = it.memo
                        )
                    }
                )
            )
            _uiState.value = RecordUiState()
            _events.emit(RecordEvent.Saved)
        }
    }
}
