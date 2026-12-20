package com.abekazuki.koelog.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecordKindTest {

    @Test
    fun `種類は滑舌・発声・アクセント間違いの順に並ぶ`() {
        assertEquals(
            listOf(RecordKind.DRILL, RecordKind.VOICE, RecordKind.MISTAKE),
            RecordKind.entries.toList()
        )
        assertEquals(listOf("滑舌", "発声", "アクセント間違い"), RecordKind.entries.map { it.label })
    }

    @Test
    fun `絞り込み条件の種類は初期値がnullで絞り込まない`() {
        assertNull(SessionFilter().recordKind)
    }
}
