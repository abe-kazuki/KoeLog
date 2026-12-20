package com.abekazuki.koelog.feature.record.ui

import com.abekazuki.koelog.core.model.PracticeSession
import com.abekazuki.koelog.core.model.VoiceRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RecordUiStateVoiceTest {

    private val longTone = VoiceRecord(id = 1, exerciseName = "ロングトーン", seconds = 20, breathSupport = 3)
    private val humming = VoiceRecord(id = 2, exerciseName = "ハミング", volume = 4, memo = "響きを前に")

    private fun applied(result: InputResult): RecordUiState {
        assertTrue("断られた: $result", result is InputResult.Applied)
        return (result as InputResult.Applied).state
    }

    private fun rejectedMessage(result: InputResult): String {
        assertTrue("反映された: $result", result is InputResult.Rejected)
        return (result as InputResult.Rejected).message
    }

    private fun withSeconds(seconds: String) =
        RecordUiState(voiceNameInput = "ロングトーン", voiceSecondsInput = seconds)

    // --- 入力のチェック ---

    @Test
    fun `秒数が1と600なら追加できる`() {
        assertEquals(1, applied(withSeconds("1").applyVoiceInput()).voiceEntries.single().seconds)
        assertEquals(600, applied(withSeconds("600").applyVoiceInput()).voiceEntries.single().seconds)
    }

    @Test
    fun `秒数が0や601なら、範囲外として断る`() {
        assertEquals(RecordUiState.VOICE_SECONDS_RANGE_MESSAGE, rejectedMessage(withSeconds("0").applyVoiceInput()))
        assertEquals(RecordUiState.VOICE_SECONDS_RANGE_MESSAGE, rejectedMessage(withSeconds("601").applyVoiceInput()))
        assertEquals(RecordUiState.VOICE_SECONDS_RANGE_MESSAGE, rejectedMessage(withSeconds("-5").applyVoiceInput()))
    }

    @Test
    fun `秒数が数字でなければ断る`() {
        assertEquals("秒数は数値で入力してください", rejectedMessage(withSeconds("十").applyVoiceInput()))
        assertEquals("秒数は数値で入力してください", rejectedMessage(withSeconds("1.5").applyVoiceInput()))
    }

    @Test
    fun `秒数が空なら、秒数なしで追加できる`() {
        val state = applied(withSeconds("  ").applyVoiceInput())
        assertNull(state.voiceEntries.single().seconds)
    }

    @Test
    fun `種目名が空なら断る`() {
        assertEquals(
            "種目名を入力してください",
            rejectedMessage(RecordUiState(voiceNameInput = "  ", voiceSecondsInput = "30").applyVoiceInput())
        )
    }

    @Test
    fun `評価が1から5の外なら断る`() {
        val state = RecordUiState(voiceNameInput = "腹式呼吸", voiceBreathInput = 6)
        assertEquals("評価は1〜5で選んでください", rejectedMessage(state.applyVoiceInput()))
        assertEquals(
            "評価は1〜5で選んでください",
            rejectedMessage(RecordUiState(voiceNameInput = "腹式呼吸", voicePitchInput = 0).applyVoiceInput())
        )
    }

    @Test
    fun `追加すると前後の空白を除いて末尾に入り、入力欄は空になる`() {
        val state = RecordUiState(
            voiceEntries = listOf(longTone),
            voiceNameInput = " ハミング ",
            voiceSecondsInput = " 15 ",
            voiceBreathInput = 2,
            voiceVolumeInput = 4,
            voicePitchInput = 5,
            voiceMemoInput = " 鼻に響かせる "
        )

        val result = applied(state.applyVoiceInput())

        assertEquals(
            listOf(
                longTone,
                VoiceRecord(
                    exerciseName = "ハミング",
                    seconds = 15,
                    breathSupport = 2,
                    volume = 4,
                    pitchStability = 5,
                    memo = "鼻に響かせる"
                )
            ),
            result.voiceEntries
        )
        assertEquals(RecordUiState(voiceEntries = result.voiceEntries), result)
    }

    // --- 押して直す・削除 ---

    @Test
    fun `押して直すと入力欄に読み込み、反映すると同じ位置でIDを保ったまま変わる`() {
        val state = RecordUiState(voiceEntries = listOf(longTone, humming))

        val editing = applied(state.startEditVoice(0))
        assertEquals(0, editing.editingVoiceIndex)
        assertEquals("ロングトーン", editing.voiceNameInput)
        assertEquals("20", editing.voiceSecondsInput)
        assertEquals(3, editing.voiceBreathInput)

        val result = applied(editing.copy(voiceSecondsInput = "25").applyVoiceInput())
        assertEquals(listOf(longTone.copy(seconds = 25), humming), result.voiceEntries)
        assertNull(result.editingVoiceIndex)
    }

    @Test
    fun `書きかけがあると、別の1件を直し始めるのを断る`() {
        val state = RecordUiState(voiceEntries = listOf(longTone, humming), voiceNameInput = "リップ")

        assertEquals(RecordUiState.PENDING_INPUT_MESSAGE, rejectedMessage(state.startEditVoice(1)))
    }

    @Test
    fun `直している1件を消すと入力欄も空になり、前の件を消すと直している位置がずれる`() {
        val editingFirst = applied(RecordUiState(voiceEntries = listOf(longTone, humming)).startEditVoice(0))
        assertEquals(RecordUiState(voiceEntries = listOf(humming)), editingFirst.removeVoice(0))

        val editingSecond = applied(RecordUiState(voiceEntries = listOf(longTone, humming)).startEditVoice(1))
        val removed = editingSecond.removeVoice(0)
        assertEquals(listOf(humming), removed.voiceEntries)
        assertEquals(0, removed.editingVoiceIndex)
        assertEquals("ハミング", removed.voiceNameInput)
    }

    @Test
    fun `範囲外の番号を消しても何も変わらない`() {
        val state = RecordUiState(voiceEntries = listOf(longTone))
        assertEquals(state, state.removeVoice(5))
    }

    // --- 書きかけの判定 ---

    @Test
    fun `空の入力欄は書きかけではない`() {
        assertFalse(RecordUiState().hasPendingVoiceInput())
        assertFalse(RecordUiState(voiceNameInput = "  ", voiceMemoInput = " ").hasPendingVoiceInput())
    }

    @Test
    fun `種目名・秒数・評価・メモのどれかが入っていれば書きかけ`() {
        assertTrue(RecordUiState(voiceNameInput = "ハミング").hasPendingVoiceInput())
        assertTrue(RecordUiState(voiceSecondsInput = "30").hasPendingVoiceInput())
        assertTrue(RecordUiState(voiceVolumeInput = 3).hasPendingVoiceInput())
        assertTrue(RecordUiState(voiceMemoInput = "メモ").hasPendingVoiceInput())
    }

    @Test
    fun `数字でない秒数や範囲外の秒数も書きかけ`() {
        assertTrue(RecordUiState(voiceSecondsInput = "abc").hasPendingVoiceInput())
        assertTrue(RecordUiState(voiceSecondsInput = "0").hasPendingVoiceInput())
        assertTrue(RecordUiState(voiceSecondsInput = "601").hasPendingVoiceInput())
    }

    @Test
    fun `直している1件と同じ内容なら書きかけではなく、変えると書きかけ`() {
        val editing = applied(RecordUiState(voiceEntries = listOf(longTone)).startEditVoice(0))

        assertFalse(editing.hasPendingVoiceInput())
        assertFalse(editing.copy(voiceNameInput = " ロングトーン ").hasPendingVoiceInput())
        assertTrue(editing.copy(voiceSecondsInput = "21").hasPendingVoiceInput())
        assertTrue(editing.copy(voiceBreathInput = null).hasPendingVoiceInput())
    }

    @Test
    fun `発声の書きかけがあると保存できない`() {
        val state = RecordUiState(warmupMemo = "メモ", voiceNameInput = "ハミング")

        assertTrue(state.hasPendingInput())
        assertEquals(RecordUiState.PENDING_INPUT_MESSAGE, state.saveError())
    }

    @Test
    fun `発声の記録だけでも保存できる`() {
        assertNull(RecordUiState(voiceEntries = listOf(longTone)).saveError())
    }

    // --- 記録との変換・変更の判定 ---

    @Test
    fun `記録から展開し、記録に戻すと発声の記録がそのまま入る`() {
        val session = PracticeSession(
            id = 7,
            date = LocalDate.of(2026, 12, 1),
            voiceRecords = listOf(longTone, humming)
        )

        val state = RecordUiState.from(session)

        assertEquals(listOf(longTone, humming), state.voiceEntries)
        assertEquals(session, state.toSession(session))
    }

    @Test
    fun `発声の記録を足す・消すと、編集前から変わったとみなす`() {
        val session = PracticeSession(id = 7, date = LocalDate.of(2026, 12, 1), voiceRecords = listOf(longTone))
        val state = RecordUiState.from(session)

        assertFalse(state.hasChangesFrom(session))
        assertTrue(state.removeVoice(0).hasChangesFrom(session))
        assertTrue(state.copy(voiceEntries = listOf(longTone, humming)).hasChangesFrom(session))
        assertTrue(state.copy(voiceNameInput = "ハミング").hasChangesFrom(session))
    }
}
