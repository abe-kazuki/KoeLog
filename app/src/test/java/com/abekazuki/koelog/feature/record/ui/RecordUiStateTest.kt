package com.abekazuki.koelog.feature.record.ui

import com.abekazuki.koelog.core.model.AccentType
import com.abekazuki.koelog.core.model.DrillRecord
import com.abekazuki.koelog.core.model.KanaRow
import com.abekazuki.koelog.core.model.Mistake
import com.abekazuki.koelog.core.model.PracticeSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class RecordUiStateTest {

    private val createdAt = LocalDateTime.of(2026, 11, 1, 9, 30)
    private val rows = KanaRow.entries

    private val original = PracticeSession(
        id = 100,
        date = LocalDate.of(2026, 11, 1),
        warmupMemo = "リップロール",
        readingMemo = "語尾が弱い",
        drillRecords = listOf(
            DrillRecord(
                id = 1,
                exerciseName = "アメンボ",
                bpm = 120,
                vowelClarity = 4,
                consonantClarity = 3,
                resonance = 5,
                weakSounds = listOf(rows[0], rows[2]),
                memo = "鼻腔"
            ),
            DrillRecord(id = 2, exerciseName = "割り箸発声"),
            DrillRecord(id = 3, exerciseName = "外郎売", bpm = 100)
        ),
        mistakes = listOf(
            Mistake(11, "箸", AccentType.ATAMADAKA, AccentType.ODAKA, "橋と混同", createdAt),
            Mistake(12, "雨", AccentType.ATAMADAKA, AccentType.HEIBAN, "", createdAt),
            Mistake(13, "花", AccentType.ODAKA, AccentType.HEIBAN, "", createdAt)
        ),
        createdAt = createdAt
    )

    private val opened = RecordUiState.from(original)

    private fun InputResult.state(): RecordUiState = (this as InputResult.Applied).state
    private fun InputResult.message(): String = (this as InputResult.Rejected).message

    private val filledDrill = RecordUiState(
        drillNameInput = " アメンボ ",
        drillBpmInput = " 120 ",
        drillVowelInput = 4,
        drillConsonantInput = 3,
        drillResonanceInput = 5,
        drillWeakSoundsInput = linkedSetOf(rows[2], rows[0]),
        drillMemoInput = " 鼻腔 "
    )

    private val filledMistake = RecordUiState(
        mistakeWordInput = " 箸 ",
        mistakeCorrectInput = AccentType.ATAMADAKA,
        mistakeWrongInput = AccentType.ODAKA,
        mistakeMemoInput = " 橋と混同 "
    )

    // --- 記録との変換 ---

    @Test
    fun `記録を開いてそのまま戻すと、同じ記録になる`() {
        assertEquals(original, opened.toSession(original))
    }

    @Test
    fun `新規の記録はIDが0になり、メモの前後の空白を除く`() {
        val session = RecordUiState(
            date = original.date,
            warmupMemo = " リップロール ",
            readingMemo = " 語尾 "
        ).toSession()

        assertEquals(0L, session.id)
        assertEquals(original.date, session.date)
        assertEquals("リップロール", session.warmupMemo)
        assertEquals("語尾", session.readingMemo)
    }

    @Test
    fun `編集した記録は、IDと作成日時を引き継ぐ`() {
        val session = opened.copy(date = LocalDate.of(2026, 12, 31), warmupMemo = "直した").toSession(original)

        assertEquals(
            original.copy(date = LocalDate.of(2026, 12, 31), warmupMemo = "直した"),
            session
        )
    }

    // --- 追加（新規と同じ動き） ---

    @Test
    fun `種目を追加すると末尾に入り、入力欄が空になる`() {
        val state = opened.copy(
            drillNameInput = filledDrill.drillNameInput,
            drillBpmInput = filledDrill.drillBpmInput,
            drillVowelInput = 4,
            drillConsonantInput = 3,
            drillResonanceInput = 5,
            drillWeakSoundsInput = filledDrill.drillWeakSoundsInput,
            drillMemoInput = filledDrill.drillMemoInput
        ).applyDrillInput().state()

        assertEquals(
            opened.copy(drillEntries = original.drillRecords + original.drillRecords[0].copy(id = 0)),
            state
        )
    }

    @Test
    fun `間違いを追加すると末尾に入り、入力欄が空になる`() {
        val state = filledMistake.applyMistakeInput().state()

        assertEquals(
            listOf(MistakeDraft(0, "箸", AccentType.ATAMADAKA, AccentType.ODAKA, "橋と混同", null)),
            state.mistakeEntries
        )
        assertEquals(RecordUiState(date = state.date), state.copy(mistakeEntries = emptyList()))
    }

    @Test
    fun `種目の入力が正しくなければ、理由を返す`() {
        assertEquals("種目名を入力してください", filledDrill.copy(drillNameInput = " ").applyDrillInput().message())
        assertEquals("BPMは数値で入力してください", filledDrill.copy(drillBpmInput = "速い").applyDrillInput().message())
    }

    @Test
    fun `BPMは空でもよい`() {
        assertNull(filledDrill.copy(drillBpmInput = " ").applyDrillInput().state().drillEntries.single().bpm)
    }

    @Test
    fun `間違いの入力が正しくなければ、理由を返す`() {
        assertEquals("単語を入力してください", filledMistake.copy(mistakeWordInput = "").applyMistakeInput().message())
        assertEquals(
            "アクセント型を選択してください",
            filledMistake.copy(mistakeCorrectInput = null).applyMistakeInput().message()
        )
        assertEquals(
            "アクセント型を選択してください",
            filledMistake.copy(mistakeWrongInput = null).applyMistakeInput().message()
        )
        assertEquals(
            "正しいアクセントと間違えたアクセントが同じです",
            filledMistake.copy(mistakeWrongInput = AccentType.ATAMADAKA).applyMistakeInput().message()
        )
    }

    // --- 1件の中身を直す ---

    @Test
    fun `種目の1件を開くと、すべての項目が入力欄に入る`() {
        val state = opened.startEditDrill(0).state()

        assertEquals(
            opened.copy(
                editingDrillIndex = 0,
                drillNameInput = "アメンボ",
                drillBpmInput = "120",
                drillVowelInput = 4,
                drillConsonantInput = 3,
                drillResonanceInput = 5,
                drillWeakSoundsInput = setOf(rows[0], rows[2]),
                drillMemoInput = "鼻腔"
            ),
            state
        )
    }

    @Test
    fun `間違いの1件を開くと、すべての項目が入力欄に入る`() {
        assertEquals(
            opened.copy(
                editingMistakeIndex = 0,
                mistakeWordInput = "箸",
                mistakeCorrectInput = AccentType.ATAMADAKA,
                mistakeWrongInput = AccentType.ODAKA,
                mistakeMemoInput = "橋と混同"
            ),
            opened.startEditMistake(0).state()
        )
    }

    @Test
    fun `種目の1件を直すと、元の位置に反映されIDが残り、ほかの件は変わらない`() {
        val state = opened.startEditDrill(1).state()
            .copy(drillNameInput = "割り箸", drillBpmInput = "90", drillVowelInput = 1)
            .applyDrillInput().state()

        assertEquals(
            opened.copy(
                drillEntries = listOf(
                    original.drillRecords[0],
                    DrillRecord(id = 2, exerciseName = "割り箸", bpm = 90, vowelClarity = 1),
                    original.drillRecords[2]
                )
            ),
            state
        )
    }

    @Test
    fun `間違いの1件を直すと、元の位置に反映されIDと作成日時が残り、ほかの件は変わらない`() {
        val state = opened.startEditMistake(1).state()
            .copy(mistakeWordInput = "飴", mistakeCorrectInput = AccentType.HEIBAN, mistakeWrongInput = AccentType.ODAKA)
            .applyMistakeInput().state()

        assertEquals(
            opened.copy(
                mistakeEntries = listOf(
                    opened.mistakeEntries[0],
                    MistakeDraft(12, "飴", AccentType.HEIBAN, AccentType.ODAKA, "", createdAt),
                    opened.mistakeEntries[2]
                )
            ),
            state
        )
    }

    @Test
    fun `直した1件の入力が正しくなければ、理由を返す`() {
        assertEquals(
            "種目名を入力してください",
            opened.startEditDrill(0).state().copy(drillNameInput = "").applyDrillInput().message()
        )
        assertEquals(
            "正しいアクセントと間違えたアクセントが同じです",
            opened.startEditMistake(0).state()
                .copy(mistakeWrongInput = AccentType.ATAMADAKA).applyMistakeInput().message()
        )
    }

    @Test
    fun `BPMと評価を未入力に戻せる`() {
        val entry = opened.startEditDrill(0).state()
            .copy(drillBpmInput = "", drillVowelInput = null, drillWeakSoundsInput = emptySet())
            .applyDrillInput().state().drillEntries[0]

        assertEquals(
            original.drillRecords[0].copy(bpm = null, vowelClarity = null, weakSounds = emptyList()),
            entry
        )
    }

    @Test
    fun `書きかけがあると、別の1件を開けない`() {
        val pendingNew = opened.copy(drillNameInput = "外郎")
        val pendingEdit = opened.startEditDrill(0).state().copy(drillMemoInput = "直し中")

        assertEquals(RecordUiState.PENDING_INPUT_MESSAGE, pendingNew.startEditDrill(0).message())
        assertEquals(RecordUiState.PENDING_INPUT_MESSAGE, pendingEdit.startEditDrill(1).message())
        assertEquals(
            RecordUiState.PENDING_INPUT_MESSAGE,
            opened.copy(mistakeWrongInput = AccentType.HEIBAN).startEditMistake(0).message()
        )
    }

    @Test
    fun `直していなければ、続けて別の1件を開ける`() {
        val state = opened.startEditDrill(0).state().startEditDrill(2).state()

        assertEquals(2, state.editingDrillIndex)
        assertEquals("外郎売", state.drillNameInput)
        assertEquals("", state.drillMemoInput)
    }

    @Test
    fun `種目の書きかけは、間違いの1件を開くことを妨げない`() {
        assertEquals(0, opened.copy(drillNameInput = "外郎").startEditMistake(0).state().editingMistakeIndex)
    }

    @Test
    fun `直している件をもう一度押しても、書きかけは消えない`() {
        val editing = opened.startEditDrill(0).state().copy(drillMemoInput = "直し中")

        assertEquals(editing, editing.startEditDrill(0).state())
    }

    @Test
    fun `やめると入力欄が空になり、件は変わらない`() {
        val drill = opened.startEditDrill(0).state().copy(drillMemoInput = "直し中")
        val mistake = opened.startEditMistake(0).state().copy(mistakeMemoInput = "直し中")

        assertEquals(opened, drill.clearDrillInput())
        assertEquals(opened, mistake.clearMistakeInput())
    }

    // --- 取り除く ---

    @Test
    fun `直している件を取り除くと、入力欄が空になる`() {
        val drill = opened.startEditDrill(1).state().removeDrill(1)
        val mistake = opened.startEditMistake(1).state().removeMistake(1)

        assertEquals(
            opened.copy(drillEntries = listOf(original.drillRecords[0], original.drillRecords[2])),
            drill
        )
        assertEquals(
            opened.copy(mistakeEntries = listOf(opened.mistakeEntries[0], opened.mistakeEntries[2])),
            mistake
        )
    }

    @Test
    fun `前の件を取り除いても、直している件に反映される`() {
        val drills = opened.startEditDrill(2).state().removeDrill(0)
            .copy(drillBpmInput = "150").applyDrillInput().state().drillEntries
        val mistakes = opened.startEditMistake(2).state().removeMistake(0)
            .copy(mistakeMemoInput = "直した").applyMistakeInput().state().mistakeEntries

        assertEquals(listOf(original.drillRecords[1], original.drillRecords[2].copy(bpm = 150)), drills)
        assertEquals(
            listOf(opened.mistakeEntries[1], opened.mistakeEntries[2].copy(memo = "直した")),
            mistakes
        )
    }

    @Test
    fun `後ろの件を取り除いても、直している件に反映される`() {
        val drills = opened.startEditDrill(0).state().removeDrill(2)
            .copy(drillBpmInput = "150").applyDrillInput().state().drillEntries

        assertEquals(listOf(original.drillRecords[0].copy(bpm = 150), original.drillRecords[1]), drills)
    }

    @Test
    fun `取り除いても、新しい書きかけは消えない`() {
        assertEquals("外郎", opened.copy(drillNameInput = "外郎").removeDrill(0).drillNameInput)
    }

    @Test
    fun `無い番号を取り除いても何も起きない`() {
        assertEquals(opened, opened.removeDrill(3))
        assertEquals(opened, opened.removeMistake(3))
    }

    // --- 書きかけの判定 ---

    @Test
    fun `何も入れていなければ、書きかけではない`() {
        assertFalse(RecordUiState().hasPendingInput())
        assertFalse(opened.hasPendingInput())
    }

    @Test
    fun `入力欄のどれか1つでも入っていれば、書きかけ`() {
        val empty = RecordUiState()
        listOf(
            empty.copy(drillNameInput = "外"),
            empty.copy(drillBpmInput = "1"),
            empty.copy(drillBpmInput = "速い"),
            empty.copy(drillVowelInput = 1),
            empty.copy(drillConsonantInput = 1),
            empty.copy(drillResonanceInput = 1),
            empty.copy(drillWeakSoundsInput = setOf(rows[0])),
            empty.copy(drillMemoInput = "メ"),
            empty.copy(mistakeWordInput = "箸"),
            empty.copy(mistakeCorrectInput = AccentType.HEIBAN),
            empty.copy(mistakeWrongInput = AccentType.HEIBAN),
            empty.copy(mistakeMemoInput = "メ")
        ).forEach { assertTrue("$it", it.hasPendingInput()) }
    }

    @Test
    fun `空白だけの入力は、書きかけではない`() {
        assertFalse(
            RecordUiState(
                drillNameInput = " ",
                drillBpmInput = " ",
                drillMemoInput = " ",
                mistakeWordInput = " ",
                mistakeMemoInput = " "
            ).hasPendingInput()
        )
    }

    @Test
    fun `1件を開いただけなら、書きかけではない`() {
        original.drillRecords.indices.forEach { assertFalse(opened.startEditDrill(it).state().hasPendingInput()) }
        original.mistakes.indices.forEach { assertFalse(opened.startEditMistake(it).state().hasPendingInput()) }
    }

    @Test
    fun `開いた1件のどれか1つでも変えれば書きかけ、元に戻せば書きかけではない`() {
        val drill = opened.startEditDrill(0).state()
        val mistake = opened.startEditMistake(0).state()
        listOf(
            drill.copy(drillNameInput = "外郎売"),
            drill.copy(drillNameInput = ""),
            drill.copy(drillBpmInput = ""),
            drill.copy(drillBpmInput = "130"),
            drill.copy(drillVowelInput = null),
            drill.copy(drillConsonantInput = 1),
            drill.copy(drillResonanceInput = 1),
            drill.copy(drillWeakSoundsInput = emptySet()),
            drill.copy(drillMemoInput = ""),
            mistake.copy(mistakeWordInput = "橋"),
            mistake.copy(mistakeCorrectInput = AccentType.HEIBAN),
            mistake.copy(mistakeWrongInput = AccentType.HEIBAN),
            mistake.copy(mistakeMemoInput = "")
        ).forEach { assertTrue("$it", it.hasPendingInput()) }

        assertFalse(drill.copy(drillMemoInput = "").copy(drillMemoInput = "鼻腔 ").hasPendingInput())
    }

    // --- 変更の判定 ---

    @Test
    fun `開いただけなら変更なし`() {
        assertFalse(opened.hasChangesFrom(original))
        assertFalse(opened.startEditDrill(0).state().hasChangesFrom(original))
    }

    @Test
    fun `日付とメモと件の変更は、変更あり`() {
        listOf(
            opened.copy(date = original.date.plusDays(1)),
            opened.copy(warmupMemo = "直した"),
            opened.copy(readingMemo = ""),
            opened.removeDrill(0),
            opened.removeMistake(0),
            opened.startEditDrill(0).state().copy(drillBpmInput = "130").applyDrillInput().state(),
            opened.startEditMistake(0).state().copy(mistakeMemoInput = "").applyMistakeInput().state(),
            opened.copy(drillNameInput = "外郎売").applyDrillInput().state()
        ).forEach { assertTrue("$it", it.hasChangesFrom(original)) }
    }

    @Test
    fun `書きかけも変更あり`() {
        assertTrue(opened.copy(drillNameInput = "外").hasChangesFrom(original))
        assertTrue(opened.copy(mistakeCorrectInput = AccentType.HEIBAN).hasChangesFrom(original))
    }

    @Test
    fun `元に戻せば変更なし`() {
        val added = opened.copy(drillNameInput = "外郎売").applyDrillInput().state()
        val faster = opened.startEditDrill(0).state().copy(drillBpmInput = "130").applyDrillInput().state()

        assertFalse(added.removeDrill(3).hasChangesFrom(original))
        assertFalse(
            faster.startEditDrill(0).state().copy(drillBpmInput = "120").applyDrillInput().state()
                .hasChangesFrom(original)
        )
        assertFalse(opened.copy(drillNameInput = "外").clearDrillInput().hasChangesFrom(original))
    }

    @Test
    fun `前後の空白だけ、崩れた音の順だけの違いは変更なし`() {
        val untidy = original.copy(
            warmupMemo = " リップロール ",
            drillRecords = listOf(
                original.drillRecords[0].copy(exerciseName = " アメンボ", weakSounds = listOf(rows[2], rows[0]), memo = "鼻腔 ")
            ) + original.drillRecords.drop(1),
            mistakes = listOf(original.mistakes[0].copy(word = " 箸", memo = "橋と混同 ")) + original.mistakes.drop(1)
        )

        assertFalse(opened.hasChangesFrom(untidy))
        assertFalse(opened.copy(readingMemo = "語尾が弱い ").hasChangesFrom(original))
        // 空白の付いた1件を開いて、そのまま反映しても変更なし
        val reapplied = RecordUiState.from(untidy).startEditDrill(0).state().applyDrillInput().state()
        assertFalse(reapplied.hasChangesFrom(untidy))
    }

    // --- 保存できるか ---

    @Test
    fun `メモも種目も間違いも空なら保存できない`() {
        assertEquals("何か記録する内容を入力してください", RecordUiState().saveError())
        assertEquals("何か記録する内容を入力してください", RecordUiState(warmupMemo = " ").saveError())
    }

    @Test
    fun `どれか1つあれば保存できる`() {
        listOf(
            RecordUiState(warmupMemo = "a"),
            RecordUiState(readingMemo = "a"),
            RecordUiState(drillEntries = original.drillRecords),
            RecordUiState(mistakeEntries = opened.mistakeEntries)
        ).forEach { assertNull(it.saveError()) }
    }

    @Test
    fun `書きかけがあれば保存できない`() {
        assertEquals("追加していない入力があります", opened.copy(drillNameInput = "外").saveError())
        assertEquals("追加していない入力があります", opened.copy(mistakeMemoInput = "メモ").saveError())
        assertEquals(
            "追加していない入力があります",
            opened.startEditDrill(0).state().copy(drillBpmInput = "130").saveError()
        )
    }

    @Test
    fun `1件を開いただけなら保存できる`() {
        assertNull(opened.startEditDrill(0).state().saveError())
    }

    @Test
    fun `誤って選んだアクセント型を消せば保存できる`() {
        assertNull(opened.copy(mistakeCorrectInput = AccentType.HEIBAN).clearMistakeInput().saveError())
    }
}
