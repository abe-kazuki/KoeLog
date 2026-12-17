package com.abekazuki.koelog.feature.record.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExercisePresetTest {

    @Test
    fun `定番種目の名前は重複しない`() {
        val names = defaultExercisePresets.map { it.name }
        assertEquals(names.size, names.toSet().size)
    }

    @Test
    fun `定番種目の名前と基準テキストは空でない`() {
        defaultExercisePresets.forEach { preset ->
            assertTrue(preset.name.isNotBlank())
            preset.referenceText?.let { assertTrue(it.isNotBlank()) }
        }
    }
}
