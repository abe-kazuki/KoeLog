package com.abekazuki.koelog.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class SessionChangesTest {

    private val createdAt = LocalDateTime.of(2026, 11, 1, 9, 30)

    private val amenbo = DrillRecord(id = 1, exerciseName = "アメンボ", bpm = 120)
    private val uiro = DrillRecord(id = 2, exerciseName = "外郎売")
    private val hashi = Mistake(
        id = 11,
        word = "箸",
        correctAccent = AccentType.ATAMADAKA,
        wrongAccent = AccentType.ODAKA,
        createdAt = createdAt
    )
    private val ame = Mistake(
        id = 12,
        word = "雨",
        correctAccent = AccentType.ATAMADAKA,
        wrongAccent = AccentType.HEIBAN,
        createdAt = createdAt
    )

    private val before = PracticeSession(
        id = 100,
        date = LocalDate.of(2026, 11, 1),
        drillRecords = listOf(amenbo, uiro),
        mistakes = listOf(hashi, ame),
        createdAt = createdAt
    )

    private fun <T> noChanges() = ItemChanges<T>(emptyList(), emptyList(), emptyList())

    @Test
    fun `変えていなければ差分は空`() {
        assertEquals(SessionChanges(noChanges(), noChanges()), SessionChanges.between(before, before))
    }

    @Test
    fun `日付とメモだけの変更では、子の差分は空`() {
        val after = before.copy(date = LocalDate.of(2026, 12, 1), warmupMemo = "追記", readingMemo = "追記")

        assertEquals(SessionChanges(noChanges(), noChanges()), SessionChanges.between(before, after))
    }

    @Test
    fun `IDが0の子は追加になり、並び順を保つ`() {
        val newDrills = listOf(DrillRecord(exerciseName = "割り箸発声"), DrillRecord(exerciseName = "ロングトーン"))
        val newMistake = hashi.copy(id = 0, word = "橋")
        val after = before.copy(
            drillRecords = before.drillRecords + newDrills,
            mistakes = before.mistakes + newMistake
        )

        val changes = SessionChanges.between(before, after)

        assertEquals(noChanges<DrillRecord>().copy(toInsert = newDrills), changes.drillRecords)
        assertEquals(noChanges<Mistake>().copy(toInsert = listOf(newMistake)), changes.mistakes)
    }

    @Test
    fun `同じ内容でもIDが0なら追加になる`() {
        val copied = amenbo.copy(id = 0)
        val after = before.copy(drillRecords = before.drillRecords + copied)

        assertEquals(listOf(copied), SessionChanges.between(before, after).drillRecords.toInsert)
    }

    @Test
    fun `中身を変えた1件だけが更新に入る`() {
        val faster = amenbo.copy(bpm = 130)
        val corrected = ame.copy(memo = "飴と混同")
        val after = before.copy(drillRecords = listOf(faster, uiro), mistakes = listOf(hashi, corrected))

        val changes = SessionChanges.between(before, after)

        assertEquals(noChanges<DrillRecord>().copy(toUpdate = listOf(faster)), changes.drillRecords)
        assertEquals(noChanges<Mistake>().copy(toUpdate = listOf(corrected)), changes.mistakes)
    }

    @Test
    fun `種目記録のどの項目を変えても更新に入る`() {
        val variations = listOf(
            amenbo.copy(exerciseName = "外郎売"),
            amenbo.copy(bpm = null),
            amenbo.copy(vowelClarity = 1),
            amenbo.copy(consonantClarity = 1),
            amenbo.copy(resonance = 1),
            amenbo.copy(weakSounds = listOf(KanaRow.entries.first())),
            amenbo.copy(memo = "メモ")
        )

        variations.forEach { changed ->
            val after = before.copy(drillRecords = listOf(changed, uiro))
            assertEquals(listOf(changed), SessionChanges.between(before, after).drillRecords.toUpdate)
        }
    }

    @Test
    fun `間違いのどの項目を変えても更新に入る`() {
        val variations = listOf(
            hashi.copy(word = "端"),
            hashi.copy(correctAccent = AccentType.HEIBAN),
            hashi.copy(wrongAccent = AccentType.HEIBAN),
            hashi.copy(memo = "メモ")
        )

        variations.forEach { changed ->
            val after = before.copy(mistakes = listOf(changed, ame))
            assertEquals(listOf(changed), SessionChanges.between(before, after).mistakes.toUpdate)
        }
    }

    @Test
    fun `作成日時だけの違いは更新にしない`() {
        val after = before.copy(
            mistakes = listOf(hashi.copy(createdAt = createdAt.plusDays(1)), ame),
            createdAt = createdAt.plusDays(1)
        )

        assertEquals(SessionChanges(noChanges(), noChanges()), SessionChanges.between(before, after))
    }

    @Test
    fun `編集後に無い子は削除になる`() {
        val after = before.copy(drillRecords = listOf(uiro), mistakes = emptyList())

        val changes = SessionChanges.between(before, after)

        assertEquals(noChanges<DrillRecord>().copy(toDeleteIds = listOf(1L)), changes.drillRecords)
        assertEquals(noChanges<Mistake>().copy(toDeleteIds = listOf(11L, 12L)), changes.mistakes)
    }

    @Test
    fun `並べ替えただけでは差分にならない`() {
        val after = before.copy(drillRecords = listOf(uiro, amenbo))

        assertEquals(SessionChanges(noChanges(), noChanges()), SessionChanges.between(before, after))
    }

    @Test
    fun `追加と更新と削除を同時にできる`() {
        val new = DrillRecord(exerciseName = "割り箸発声")
        val changed = uiro.copy(memo = "速く")
        val after = before.copy(drillRecords = listOf(changed, new))

        assertEquals(
            ItemChanges(toInsert = listOf(new), toUpdate = listOf(changed), toDeleteIds = listOf(1L)),
            SessionChanges.between(before, after).drillRecords
        )
    }

    @Test
    fun `この記録に無い子が含まれていれば例外`() {
        assertThrows(IllegalArgumentException::class.java) {
            SessionChanges.between(before, before.copy(drillRecords = listOf(amenbo, uiro.copy(id = 99))))
        }
        assertThrows(IllegalArgumentException::class.java) {
            SessionChanges.between(before, before.copy(mistakes = listOf(hashi.copy(id = 99))))
        }
    }

    @Test
    fun `同じ子が2つ含まれていれば例外`() {
        assertThrows(IllegalArgumentException::class.java) {
            SessionChanges.between(before, before.copy(drillRecords = listOf(amenbo, amenbo.copy(bpm = 130))))
        }
    }

    @Test
    fun `別の記録どうしは比べられない`() {
        assertThrows(IllegalArgumentException::class.java) {
            SessionChanges.between(before, before.copy(id = 101))
        }
    }
}
