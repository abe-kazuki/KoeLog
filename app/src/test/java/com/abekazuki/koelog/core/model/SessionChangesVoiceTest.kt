package com.abekazuki.koelog.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

/** 発声の記録の差分（滑舌の種目記録と同じく、変わったものだけを拾う） */
class SessionChangesVoiceTest {

    private val longTone = VoiceRecord(id = 1, exerciseName = "ロングトーン", seconds = 20, breathSupport = 3)
    private val humming = VoiceRecord(id = 2, exerciseName = "ハミング")

    private val before = PracticeSession(
        id = 100,
        date = LocalDate.of(2026, 11, 1),
        voiceRecords = listOf(longTone, humming),
        createdAt = LocalDateTime.of(2026, 11, 1, 9, 30)
    )

    private fun <T> noChanges() = ItemChanges<T>(emptyList(), emptyList(), emptyList())

    @Test
    fun `発声の記録を変えていなければ発声の差分は空`() {
        val after = before.copy(warmupMemo = "追記")

        assertEquals(noChanges<VoiceRecord>(), SessionChanges.between(before, after).voiceRecords)
    }

    @Test
    fun `発声の記録の追加・変更・削除をそれぞれ拾う`() {
        val newRecord = VoiceRecord(exerciseName = "リップロール", seconds = 15)
        val after = before.copy(voiceRecords = listOf(longTone.copy(seconds = 25), newRecord))

        val changes = SessionChanges.between(before, after)

        assertEquals(
            ItemChanges(
                toInsert = listOf(newRecord),
                toUpdate = listOf(longTone.copy(seconds = 25)),
                toDeleteIds = listOf(2L)
            ),
            changes.voiceRecords
        )
        // ほかの子の差分には混ざらない
        assertEquals(noChanges<DrillRecord>(), changes.drillRecords)
        assertEquals(noChanges<Mistake>(), changes.mistakes)
    }

    @Test
    fun `秒数を消しただけでも変更として拾う`() {
        val after = before.copy(voiceRecords = listOf(longTone.copy(seconds = null), humming))

        assertEquals(
            listOf(longTone.copy(seconds = null)),
            SessionChanges.between(before, after).voiceRecords.toUpdate
        )
    }

    @Test
    fun `この記録に無い発声の記録を含むと失敗する`() {
        val after = before.copy(voiceRecords = listOf(longTone, VoiceRecord(id = 99, exerciseName = "ハミング")))

        assertThrows(IllegalArgumentException::class.java) { SessionChanges.between(before, after) }
    }
}
