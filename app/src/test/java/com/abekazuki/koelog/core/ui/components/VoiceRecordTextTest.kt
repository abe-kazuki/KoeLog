package com.abekazuki.koelog.core.ui.components

import com.abekazuki.koelog.core.model.VoiceRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VoiceRecordTextTest {

    @Test
    fun `評価が1つも無ければ評価の表示はnull`() {
        assertNull(VoiceRecord(exerciseName = "ロングトーン").ratingsLabel())
    }

    @Test
    fun `評価は息・声・音の順に並び、未評価はハイフン`() {
        val record = VoiceRecord(exerciseName = "ロングトーン", breathSupport = 4, pitchStability = 2)
        assertEquals("息4 声- 音2", record.ratingsLabel())
    }

    @Test
    fun `要約は種目名・秒数・評価を並べる`() {
        val record = VoiceRecord(
            exerciseName = "ロングトーン",
            seconds = 30,
            breathSupport = 4,
            volume = 3,
            pitchStability = 5,
            memo = "後半ふらつく"
        )
        assertEquals("ロングトーン  30秒  息4 声3 音5", record.summary())
    }

    @Test
    fun `秒数も評価も無ければ要約は種目名だけ`() {
        assertEquals("腹式呼吸", VoiceRecord(exerciseName = "腹式呼吸").summary())
    }
}
