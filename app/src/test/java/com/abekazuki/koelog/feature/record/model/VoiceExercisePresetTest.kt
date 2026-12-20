package com.abekazuki.koelog.feature.record.model

import org.junit.Assert.assertEquals
import org.junit.Test

class VoiceExercisePresetTest {

    @Test
    fun `発声のプリセットは4つで、決めた順に並ぶ`() {
        assertEquals(
            listOf("ロングトーン", "腹式呼吸", "リップロール", "ハミング"),
            voiceExercisePresets.map { it.name }
        )
    }

    @Test
    fun `発声のプリセットを足しても、滑舌のプリセットは13件のまま変わらない`() {
        assertEquals(13, defaultExercisePresets.size)
        assertEquals("アメンボ", defaultExercisePresets.first().name)
        assertEquals("リップロール", defaultExercisePresets.last().name)
    }
}
