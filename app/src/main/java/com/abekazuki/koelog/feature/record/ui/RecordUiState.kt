package com.abekazuki.koelog.feature.record.ui

import com.abekazuki.koelog.core.model.AccentType
import com.abekazuki.koelog.core.model.DrillRecord
import com.abekazuki.koelog.core.model.KanaRow
import com.abekazuki.koelog.core.model.Mistake
import com.abekazuki.koelog.core.model.PracticeSession
import java.time.LocalDate
import java.time.LocalDateTime

/** 保存前のアクセント間違い。[id] が 0、[createdAt] が null のものはまだ保存されていない */
data class MistakeDraft(
    val id: Long = 0,
    val word: String,
    val correctAccent: AccentType,
    val wrongAccent: AccentType,
    val memo: String = "",
    val createdAt: LocalDateTime? = null
) {
    fun toMistake(): Mistake = Mistake(
        id = id,
        word = word,
        correctAccent = correctAccent,
        wrongAccent = wrongAccent,
        memo = memo,
        createdAt = createdAt ?: LocalDateTime.now()
    )

    companion object {
        fun from(mistake: Mistake): MistakeDraft = MistakeDraft(
            id = mistake.id,
            word = mistake.word,
            correctAccent = mistake.correctAccent,
            wrongAccent = mistake.wrongAccent,
            memo = mistake.memo,
            createdAt = mistake.createdAt
        )
    }
}

/** 編集する記録の読み込みの状態。新規は最初から [READY] */
enum class RecordLoadState { LOADING, READY, NOT_FOUND }

/** 入力の操作の結果。できないときは状態を変えず、理由を返す */
sealed class InputResult {
    data class Applied(val state: RecordUiState) : InputResult()
    data class Rejected(val message: String) : InputResult()
}

/**
 * 記録の入力画面（新規・編集）の状態。判定と入力の反映は、Android に依存しない純粋関数にしている。
 *
 * [editingDrillIndex] / [editingMistakeIndex] は、追加済みのどの件を入力欄で直しているか（直していなければ null）
 */
data class RecordUiState(
    val date: LocalDate = LocalDate.now(),
    val warmupMemo: String = "",
    val readingMemo: String = "",
    val drillNameInput: String = "",
    val drillBpmInput: String = "",
    val drillVowelInput: Int? = null,
    val drillConsonantInput: Int? = null,
    val drillResonanceInput: Int? = null,
    val drillWeakSoundsInput: Set<KanaRow> = emptySet(),
    val drillMemoInput: String = "",
    val drillEntries: List<DrillRecord> = emptyList(),
    val editingDrillIndex: Int? = null,
    val mistakeWordInput: String = "",
    val mistakeCorrectInput: AccentType? = null,
    val mistakeWrongInput: AccentType? = null,
    val mistakeMemoInput: String = "",
    val mistakeEntries: List<MistakeDraft> = emptyList(),
    val editingMistakeIndex: Int? = null,
    val loadState: RecordLoadState = RecordLoadState.READY,
    val isSaving: Boolean = false,
    /** 編集の保存が終わったか。新規は保存すると空の状態に戻るので使わない */
    val isSaved: Boolean = false,
    /** 変更を破棄してよいか確認しているか（編集のみ） */
    val isConfirmingDiscard: Boolean = false
) {
    // --- 判定 ---

    /** 種目の入力欄に書きかけがあるか。1件を直している間は、元の1件と違うか */
    fun hasPendingDrillInput(): Boolean {
        val bpmText = drillBpmInput.trim()
        val bpm = bpmText.toIntOrNull()
        if (bpmText.isNotEmpty() && bpm == null) return true

        val base = editingDrillIndex?.let { drillEntries.getOrNull(it) } ?: DrillRecord(exerciseName = "")
        return drillInput(base, bpm) != base.normalized()
    }

    /** 間違いの入力欄に書きかけがあるか。1件を直している間は、元の1件と違うか */
    fun hasPendingMistakeInput(): Boolean {
        val base = editingMistakeIndex?.let { mistakeEntries.getOrNull(it) }
        return mistakeWordInput.trim() != base?.word.orEmpty().trim() ||
            mistakeCorrectInput != base?.correctAccent ||
            mistakeWrongInput != base?.wrongAccent ||
            mistakeMemoInput.trim() != base?.memo.orEmpty().trim()
    }

    fun hasPendingInput(): Boolean = hasPendingDrillInput() || hasPendingMistakeInput()

    /** 編集前の記録から変わっているか。前後の空白と崩れた音の順は無視する。書きかけも変更とみなす */
    fun hasChangesFrom(original: PracticeSession): Boolean =
        hasPendingInput() ||
            date != original.date ||
            warmupMemo.trim() != original.warmupMemo.trim() ||
            readingMemo.trim() != original.readingMemo.trim() ||
            drillEntries.map { it.normalized() } != original.drillRecords.map { it.normalized() } ||
            mistakeEntries.map { it.normalized() } != original.mistakes.map { MistakeDraft.from(it).normalized() }

    /** 保存できない理由。保存できるなら null */
    fun saveError(): String? = when {
        hasPendingInput() -> PENDING_INPUT_MESSAGE
        warmupMemo.isBlank() && readingMemo.isBlank() && drillEntries.isEmpty() && mistakeEntries.isEmpty() ->
            "何か記録する内容を入力してください"
        else -> null
    }

    // --- 種目記録 ---

    /** 追加済みの1件を入力欄に読み込む。書きかけがあれば捨てずに断る */
    fun startEditDrill(index: Int): InputResult {
        val entry = drillEntries.getOrNull(index)
        return when {
            entry == null || index == editingDrillIndex -> InputResult.Applied(this)
            hasPendingDrillInput() -> InputResult.Rejected(PENDING_INPUT_MESSAGE)
            else -> InputResult.Applied(
                copy(
                    editingDrillIndex = index,
                    drillNameInput = entry.exerciseName,
                    drillBpmInput = entry.bpm?.toString().orEmpty(),
                    drillVowelInput = entry.vowelClarity,
                    drillConsonantInput = entry.consonantClarity,
                    drillResonanceInput = entry.resonance,
                    drillWeakSoundsInput = entry.weakSounds.toSet(),
                    drillMemoInput = entry.memo
                )
            )
        }
    }

    /** 入力欄の内容を、末尾に追加するか、直している1件の位置に反映する */
    fun applyDrillInput(): InputResult {
        val bpmText = drillBpmInput.trim()
        val bpm = bpmText.toIntOrNull()
        return when {
            drillNameInput.isBlank() -> InputResult.Rejected("種目名を入力してください")
            bpmText.isNotEmpty() && bpm == null -> InputResult.Rejected("BPMは数値で入力してください")
            else -> {
                val index = editingDrillIndex
                val entries = if (index == null) {
                    drillEntries + drillInput(DrillRecord(exerciseName = ""), bpm)
                } else {
                    drillEntries.mapIndexed { i, entry -> if (i == index) drillInput(entry, bpm) else entry }
                }
                InputResult.Applied(copy(drillEntries = entries).clearDrillInput())
            }
        }
    }

    /** 種目の入力欄を空にし、1件を直している途中ならやめる */
    fun clearDrillInput(): RecordUiState = copy(
        editingDrillIndex = null,
        drillNameInput = "",
        drillBpmInput = "",
        drillVowelInput = null,
        drillConsonantInput = null,
        drillResonanceInput = null,
        drillWeakSoundsInput = emptySet(),
        drillMemoInput = ""
    )

    /** 1件を取り除く。直している1件なら入力欄も空にする */
    fun removeDrill(index: Int): RecordUiState {
        if (index !in drillEntries.indices) return this
        val removed = copy(drillEntries = drillEntries.filterIndexed { i, _ -> i != index })
        return when {
            index == editingDrillIndex -> removed.clearDrillInput()
            else -> removed.copy(editingDrillIndex = shiftedIndex(editingDrillIndex, index))
        }
    }

    // --- アクセント間違い ---

    /** 追加済みの1件を入力欄に読み込む。書きかけがあれば捨てずに断る */
    fun startEditMistake(index: Int): InputResult {
        val entry = mistakeEntries.getOrNull(index)
        return when {
            entry == null || index == editingMistakeIndex -> InputResult.Applied(this)
            hasPendingMistakeInput() -> InputResult.Rejected(PENDING_INPUT_MESSAGE)
            else -> InputResult.Applied(
                copy(
                    editingMistakeIndex = index,
                    mistakeWordInput = entry.word,
                    mistakeCorrectInput = entry.correctAccent,
                    mistakeWrongInput = entry.wrongAccent,
                    mistakeMemoInput = entry.memo
                )
            )
        }
    }

    /** 入力欄の内容を、末尾に追加するか、直している1件の位置に反映する */
    fun applyMistakeInput(): InputResult = when {
        mistakeWordInput.isBlank() -> InputResult.Rejected("単語を入力してください")
        mistakeCorrectInput == null || mistakeWrongInput == null ->
            InputResult.Rejected("アクセント型を選択してください")
        mistakeCorrectInput == mistakeWrongInput ->
            InputResult.Rejected("正しいアクセントと間違えたアクセントが同じです")
        else -> {
            val base = editingMistakeIndex?.let { mistakeEntries.getOrNull(it) }
            val input = MistakeDraft(
                id = base?.id ?: 0,
                word = mistakeWordInput.trim(),
                correctAccent = mistakeCorrectInput,
                wrongAccent = mistakeWrongInput,
                memo = mistakeMemoInput.trim(),
                createdAt = base?.createdAt
            )
            val entries = if (base == null) {
                mistakeEntries + input
            } else {
                mistakeEntries.mapIndexed { i, entry -> if (i == editingMistakeIndex) input else entry }
            }
            InputResult.Applied(copy(mistakeEntries = entries).clearMistakeInput())
        }
    }

    /** 間違いの入力欄を空にし、1件を直している途中ならやめる */
    fun clearMistakeInput(): RecordUiState = copy(
        editingMistakeIndex = null,
        mistakeWordInput = "",
        mistakeCorrectInput = null,
        mistakeWrongInput = null,
        mistakeMemoInput = ""
    )

    /** 1件を取り除く。直している1件なら入力欄も空にする */
    fun removeMistake(index: Int): RecordUiState {
        if (index !in mistakeEntries.indices) return this
        val removed = copy(mistakeEntries = mistakeEntries.filterIndexed { i, _ -> i != index })
        return when {
            index == editingMistakeIndex -> removed.clearMistakeInput()
            else -> removed.copy(editingMistakeIndex = shiftedIndex(editingMistakeIndex, index))
        }
    }

    // --- 記録との変換 ---

    /** 保存する記録。編集なら [original] の ID と作成日時を引き継ぐ */
    fun toSession(original: PracticeSession? = null): PracticeSession {
        val base = original ?: PracticeSession(date = date)
        return base.copy(
            date = date,
            warmupMemo = warmupMemo.trim(),
            readingMemo = readingMemo.trim(),
            drillRecords = drillEntries,
            mistakes = mistakeEntries.map { it.toMistake() }
        )
    }

    /** 入力欄の内容を [base] に重ねる（ID は [base] のまま） */
    private fun drillInput(base: DrillRecord, bpm: Int?): DrillRecord = base.copy(
        exerciseName = drillNameInput.trim(),
        bpm = bpm,
        vowelClarity = drillVowelInput,
        consonantClarity = drillConsonantInput,
        resonance = drillResonanceInput,
        weakSounds = KanaRow.entries.filter { it in drillWeakSoundsInput },
        memo = drillMemoInput.trim()
    )

    companion object {
        const val PENDING_INPUT_MESSAGE = "追加していない入力があります"

        /** 保存済みの記録を入力欄に展開する */
        fun from(session: PracticeSession): RecordUiState = RecordUiState(
            date = session.date,
            warmupMemo = session.warmupMemo,
            readingMemo = session.readingMemo,
            drillEntries = session.drillRecords,
            mistakeEntries = session.mistakes.map { MistakeDraft.from(it) }
        )

        private fun DrillRecord.normalized(): DrillRecord = copy(
            exerciseName = exerciseName.trim(),
            weakSounds = KanaRow.entries.filter { it in weakSounds },
            memo = memo.trim()
        )

        private fun MistakeDraft.normalized(): MistakeDraft =
            copy(word = word.trim(), memo = memo.trim())

        private fun shiftedIndex(editing: Int?, removed: Int): Int? =
            if (editing != null && removed < editing) editing - 1 else editing
    }
}
