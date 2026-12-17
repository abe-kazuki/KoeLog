package com.abekazuki.koelog.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class AccentGroupTest {

    @Test
    fun `平板型は0型だけを含む`() {
        assertEquals(setOf(AccentType.HEIBAN), AccentGroup.HEIBAN.types)
    }

    @Test
    fun `頭高型は1型だけを含む`() {
        assertEquals(setOf(AccentType.ATAMADAKA), AccentGroup.ATAMADAKA.types)
    }

    @Test
    fun `中高型は2型から5型をまとめて含む`() {
        assertEquals(
            setOf(AccentType.NAKADAKA_2, AccentType.NAKADAKA_3, AccentType.NAKADAKA_4, AccentType.NAKADAKA_5),
            AccentGroup.NAKADAKA.types
        )
        assertEquals(setOf(2, 3, 4, 5), AccentGroup.NAKADAKA.types.map { it.code }.toSet())
    }

    @Test
    fun `尾高型はコードがマイナス1の尾高型だけを含む`() {
        assertEquals(setOf(AccentType.ODAKA), AccentGroup.ODAKA.types)
        assertEquals(listOf(-1), AccentGroup.ODAKA.types.map { it.code })
    }

    @Test
    fun `どのアクセント型もちょうど1つの分類に属する`() {
        AccentType.entries.forEach { type ->
            val groups = AccentGroup.entries.filter { type in it.types }
            assertEquals("$type", 1, groups.size)
        }
    }
}
