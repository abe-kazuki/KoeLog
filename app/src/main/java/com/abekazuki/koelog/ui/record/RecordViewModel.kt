package com.abekazuki.koelog.ui.record

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.abekazuki.koelog.data.model.AccentType
import com.abekazuki.koelog.data.model.KanaRow
import com.abekazuki.koelog.data.model.PracticeSession
import com.abekazuki.koelog.data.model.defaultExercisePresets
import com.abekazuki.koelog.data.repository.PracticeSessionRepository
import com.abekazuki.koelog.data.repository.SessionNotFoundException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

sealed class RecordEvent {
    data object Saved : RecordEvent()
    data class Error(val message: String) : RecordEvent()
}

/**
 * 記録の入力画面の ViewModel。新規と編集で共用する。
 *
 * @param editSessionId 編集する記録の ID。null なら新規
 */
class RecordViewModel(
    private val repository: PracticeSessionRepository,
    private val editSessionId: Long? = null
) : ViewModel() {

    /** 編集前の記録。新規と、読み込むまでは null */
    private var original: PracticeSession? = null

    private val _uiState = MutableStateFlow(
        RecordUiState(
            loadState = if (editSessionId == null) RecordLoadState.READY else RecordLoadState.LOADING
        )
    )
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

    init {
        if (editSessionId != null) {
            viewModelScope.launch { load(editSessionId) }
        }
    }

    /** 購読し続けると DB の変化で入力中の内容が上書きされるので、一度だけ読む */
    private suspend fun load(sessionId: Long) {
        val session = repository.getSessionById(sessionId).first()
        original = session
        _uiState.value = if (session == null) {
            RecordUiState(loadState = RecordLoadState.NOT_FOUND)
        } else {
            RecordUiState.from(session)
        }
    }

    /** 編集画面を、保存せずに閉じると失われる変更があるか */
    fun hasUnsavedChanges(): Boolean {
        val state = _uiState.value
        return !state.isSaved && original?.let { state.hasChangesFrom(it) } == true
    }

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

    fun startEditDrill(index: Int) = applyInput { it.startEditDrill(index) }

    fun clearDrillInput() {
        _uiState.update { it.clearDrillInput() }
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

    fun startEditMistake(index: Int) = applyInput { it.startEditMistake(index) }

    fun clearMistakeInput() {
        _uiState.update { it.clearMistakeInput() }
    }

    fun applyMistakeInput() = applyInput { it.applyMistakeInput() }

    fun removeMistakeEntry(index: Int) {
        _uiState.update { it.removeMistake(index) }
    }

    /** 入力の操作を状態に反映する。できないときは理由を知らせ、入力は残す */
    private fun applyInput(operation: (RecordUiState) -> InputResult) {
        when (val result = operation(_uiState.value)) {
            is InputResult.Applied -> _uiState.value = result.state
            is InputResult.Rejected -> notifyError(result.message)
        }
    }

    private fun notifyError(message: String) {
        viewModelScope.launch { _events.emit(RecordEvent.Error(message)) }
    }

    fun save() {
        val state = _uiState.value
        // 続けて押されても、二重に保存しない
        if (state.loadState != RecordLoadState.READY || state.isSaving || state.isSaved) return

        state.saveError()?.let {
            notifyError(it)
            return
        }

        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            try {
                if (editSessionId == null) {
                    repository.addSession(state.toSession())
                } else {
                    repository.updateSession(state.toSession(original))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "記録を保存できなかった", e)
                _uiState.update { it.copy(isSaving = false) }
                notifyError(
                    if (e is SessionNotFoundException) "記録が見つかりません。削除された可能性があります"
                    else "保存できませんでした"
                )
                return@launch
            }

            if (editSessionId == null) {
                _uiState.value = RecordUiState()
                _events.emit(RecordEvent.Saved)
            } else {
                // 画面が閉じるまでの間に「変更あり」とならないよう、入力は空にしない
                _uiState.update { it.copy(isSaving = false, isSaved = true) }
            }
        }
    }

    private companion object {
        const val TAG = "RecordViewModel"
    }
}
