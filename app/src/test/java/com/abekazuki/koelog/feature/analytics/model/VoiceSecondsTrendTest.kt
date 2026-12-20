package com.abekazuki.koelog.feature.analytics.model

import com.abekazuki.koelog.core.model.VoiceSecondsHistoryPoint
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class VoiceSecondsTrendTest {

    private fun point(name: String, seconds: Int, day: Int) =
        VoiceSecondsHistoryPoint(exerciseName = name, seconds = seconds, date = LocalDate.of(2026, 12, day))

    @Test
    fun `記録が無ければ空のリストになる`() {
        assertEquals(emptyList<VoiceSecondsTrend>(), VoiceSecondsTrend.from(emptyList()))
    }

    @Test
    fun `種目ごとに分け、最初に出てきた順に並べる`() {
        val points = listOf(
            point("ロングトーン", 20, 1),
            point("ハミング", 10, 2),
            point("ロングトーン", 25, 3)
        )

        val trends = VoiceSecondsTrend.from(points)

        assertEquals(listOf("ロングトーン", "ハミング"), trends.map { it.exerciseName })
        assertEquals(listOf(20, 25), trends[0].recentSeconds)
        assertEquals(listOf(10), trends[1].recentSeconds)
    }

    @Test
    fun `直近の秒数は新しい6件だけを古い順に残す`() {
        val points = (1..8).map { point("ロングトーン", it * 10, it) }

        val trend = VoiceSecondsTrend.from(points).single()

        assertEquals(listOf(30, 40, 50, 60, 70, 80), trend.recentSeconds)
    }

    @Test
    fun `最長は直近6件より前の記録も含めた最大の秒数`() {
        val points = listOf(point("ロングトーン", 90, 1)) + (2..7).map { point("ロングトーン", 30, it) }

        val trend = VoiceSecondsTrend.from(points).single()

        assertEquals(90, trend.bestSeconds)
        assertEquals(listOf(30, 30, 30, 30, 30, 30), trend.recentSeconds)
    }

    @Test
    fun `同じ日に複数の記録があればすべて並べる`() {
        val points = listOf(point("腹式呼吸", 15, 5), point("腹式呼吸", 18, 5))

        val trend = VoiceSecondsTrend.from(points).single()

        assertEquals(listOf(15, 18), trend.recentSeconds)
        assertEquals(18, trend.bestSeconds)
    }
}
