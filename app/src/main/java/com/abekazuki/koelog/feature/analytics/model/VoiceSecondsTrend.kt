package com.abekazuki.koelog.feature.analytics.model

import com.abekazuki.koelog.core.model.VoiceSecondsHistoryPoint

/**
 * 分析画面の「発声の秒数の推移」1種目分。BPM 推移と同じく、直近の値を古い順に並べ、最長を添える。
 *
 * @param recentSeconds 直近 [RECENT_COUNT] 件の秒数（古い順）
 * @param bestSeconds その種目の全記録での最長秒数（直近より前も含む）
 */
data class VoiceSecondsTrend(
    val exerciseName: String,
    val recentSeconds: List<Int>,
    val bestSeconds: Int
) {
    companion object {
        /** BPM 推移の表示（直近6件）に揃える */
        const val RECENT_COUNT = 6

        /**
         * 日付順に並んだ秒数の記録を種目ごとにまとめる。種目は最初に出てきた順。
         * 最長は推移と同じデータから求められるので、DAO に別の集計を足さずここで計算する
         */
        fun from(points: List<VoiceSecondsHistoryPoint>): List<VoiceSecondsTrend> =
            points.groupBy { it.exerciseName }.map { (name, list) ->
                val seconds = list.map { it.seconds }
                VoiceSecondsTrend(
                    exerciseName = name,
                    recentSeconds = seconds.takeLast(RECENT_COUNT),
                    bestSeconds = seconds.max()
                )
            }
    }
}
