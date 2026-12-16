package com.abekazuki.koelog.feature.history.model

import com.abekazuki.koelog.core.model.AccentType
import com.abekazuki.koelog.core.model.DrillRecord
import com.abekazuki.koelog.core.model.Mistake
import com.abekazuki.koelog.core.model.PracticeSession
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class SessionSummaryTest {

    private val date = LocalDate.of(2026, 12, 1)

    private fun mistake(word: String) = Mistake(
        word = word,
        correctAccent = AccentType.entries.first(),
        wrongAccent = AccentType.entries.last()
    )

    @Test
    fun `種目記録もアクセント間違いも無ければどちらも0`() {
        val summary = SessionSummary.from(PracticeSession(date = date))
        assertEquals(SessionSummary(drillCount = 0, mistakeCount = 0), summary)
    }

    @Test
    fun `種目記録とアクセント間違いの件数を数える`() {
        val session = PracticeSession(
            date = date,
            drillRecords = listOf(
                DrillRecord(exerciseName = "アメンボの歌"),
                DrillRecord(exerciseName = "外郎売")
            ),
            mistakes = listOf(mistake("箸"), mistake("橋"), mistake("端"))
        )
        val summary = SessionSummary.from(session)
        assertEquals(2, summary.drillCount)
        assertEquals(3, summary.mistakeCount)
    }

    @Test
    fun `同じ種目を2回記録したら2件と数える`() {
        val session = PracticeSession(
            date = date,
            drillRecords = listOf(
                DrillRecord(exerciseName = "アメンボの歌", bpm = 120),
                DrillRecord(exerciseName = "アメンボの歌", bpm = 140)
            )
        )
        assertEquals(2, SessionSummary.from(session).drillCount)
    }
}
