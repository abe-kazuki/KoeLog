package com.abekazuki.koelog.ui.record

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.abekazuki.koelog.data.model.AccentType
import com.abekazuki.koelog.data.model.KanaRow
import com.abekazuki.koelog.data.model.defaultExercisePresets
import com.abekazuki.koelog.data.repository.PracticeSessionRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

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

    /** 定番の種目名 + 過去に入力した種目名（重複除く） */
    val exerciseSuggestions: StateFlow<List<String>> = repository.getExerciseNames()
        .map { pastNames -> (defaultExercisePresets.map { it.name } + pastNames).distinct() }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            defaultExercisePresets.map { it.name }
        )

    fun updateDate(date: LocalDate) {
        _uiState.value = _uiState.value.copy(date = date)
    }

    fun updateWarmupMemo(memo: String) {
        _uiState.value = _uiState.value.copy(warmupMemo = memo)
    }

    fun updateReadingMemo(memo: String) {
        _uiState.value = _uiState.value.copy(readingMemo = memo)
    }

    fun updateDrillNameInput(value: String) {
        _uiState.value = _uiState.value.copy(drillNameInput = value)
    }

    fun updateDrillBpmInput(value: String) {
        _uiState.value = _uiState.value.copy(drillBpmInput = value)
    }

    fun updateDrillVowel(value: Int?) {
        _uiState.value = _uiState.value.copy(drillVowelInput = value)
    }

    fun updateDrillConsonant(value: Int?) {
        _uiState.value = _uiState.value.copy(drillConsonantInput = value)
    }

    fun updateDrillResonance(value: Int?) {
        _uiState.value = _uiState.value.copy(drillResonanceInput = value)
    }

    fun toggleDrillWeakSound(row: KanaRow) {
        val current = _uiState.value.drillWeakSoundsInput
        _uiState.value = _uiState.value.copy(
            drillWeakSoundsInput = if (row in current) current - row else current + row
        )
    }

    fun updateDrillMemoInput(value: String) {
        _uiState.value = _uiState.value.copy(drillMemoInput = value)
    }

    fun applyDrillInput() = applyInput { it.applyDrillInput() }

    fun removeDrillEntry(index: Int) {
        _uiState.update { it.removeDrill(index) }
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

    fun applyMistakeInput() = applyInput { it.applyMistakeInput() }

    fun removeMistakeEntry(index: Int) {
        _uiState.update { it.removeMistake(index) }
    }

    /** 入力の操作を状態に反映する。できないときは理由を知らせ、入力は残す */
    private fun applyInput(operation: (RecordUiState) -> InputResult) {
        when (val result = operation(_uiState.value)) {
            is InputResult.Applied -> _uiState.value = result.state
            is InputResult.Rejected -> viewModelScope.launch {
                _events.emit(RecordEvent.Error(result.message))
            }
        }
    }

    fun save() {
        val state = _uiState.value

        viewModelScope.launch {
            val isEmpty = state.warmupMemo.isBlank() &&
                state.readingMemo.isBlank() &&
                state.drillEntries.isEmpty() &&
                state.mistakeEntries.isEmpty()

            if (isEmpty) {
                _events.emit(RecordEvent.Error("何か記録する内容を入力してください"))
                return@launch
            }

            repository.addSession(state.toSession())
            _uiState.value = RecordUiState()
            _events.emit(RecordEvent.Saved)
        }
    }
}
