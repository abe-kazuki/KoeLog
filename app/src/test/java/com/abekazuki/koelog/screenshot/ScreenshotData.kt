package com.abekazuki.koelog.screenshot

import com.abekazuki.koelog.core.model.AccentType
import com.abekazuki.koelog.core.model.DrillRecord
import com.abekazuki.koelog.core.model.KanaRow
import com.abekazuki.koelog.core.model.Mistake
import com.abekazuki.koelog.core.model.PracticeSession
import com.abekazuki.koelog.core.model.VoiceRecord
import java.time.LocalDate
import java.time.LocalDateTime

/** スクショ用の固定データ。日付を固定しないと、撮るたびに「今日」がずれて差分が出る */
object ScreenshotData {
    val today: LocalDate = LocalDate.of(2026, 12, 20)
    private val fixedTime: LocalDateTime = LocalDateTime.of(2026, 12, 20, 9, 0)

    /** 滑舌・発声・アクセント間違いが全部ある日 */
    val mixedSession = PracticeSession(
        id = 1,
        date = today,
        warmupMemo = "腹式を意識して、息を長く",
        readingMemo = "外郎売の前半を通しで",
        drillRecords = listOf(
            DrillRecord(exerciseName = "外郎売", bpm = 140, vowelClarity = 4, consonantClarity = 3, resonance = 4, weakSounds = listOf(KanaRow.SA, KanaRow.RA)),
            DrillRecord(exerciseName = "アメンボの歌", bpm = 120, vowelClarity = 5, consonantClarity = 4, resonance = 3)
        ),
        voiceRecords = listOf(
            VoiceRecord(exerciseName = "ロングトーン", seconds = 30, breathSupport = 4, volume = 3, pitchStability = 5),
            VoiceRecord(exerciseName = "リップロール", seconds = 20, memo = "後半で息が切れた")
        ),
        mistakes = listOf(
            Mistake(word = "箸", correctAccent = AccentType.ATAMADAKA, wrongAccent = AccentType.ODAKA, createdAt = fixedTime)
        ),
        createdAt = fixedTime
    )

    /** 発声だけの日（#10 のあと、一覧と詳細の見え方を直したところ） */
    val voiceOnlySession = PracticeSession(
        id = 2,
        date = today.minusDays(2),
        voiceRecords = listOf(
            VoiceRecord(exerciseName = "ロングトーン", seconds = 25, breathSupport = 3, volume = 3, pitchStability = 4),
            VoiceRecord(exerciseName = "ハミング")
        ),
        createdAt = fixedTime.minusDays(2)
    )

    /** 滑舌だけの日 */
    val drillOnlySession = PracticeSession(
        id = 3,
        date = today.minusDays(5),
        warmupMemo = "早口言葉を3つ",
        drillRecords = listOf(DrillRecord(exerciseName = "外郎売", bpm = 130, vowelClarity = 3, consonantClarity = 3, resonance = 3)),
        mistakes = listOf(
            Mistake(word = "橋", correctAccent = AccentType.ODAKA, wrongAccent = AccentType.ATAMADAKA, createdAt = fixedTime.minusDays(5)),
            Mistake(word = "箸", correctAccent = AccentType.ATAMADAKA, wrongAccent = AccentType.HEIBAN, createdAt = fixedTime.minusDays(5))
        ),
        createdAt = fixedTime.minusDays(5)
    )

    val sessions = listOf(mixedSession, voiceOnlySession, drillOnlySession)
}
