package com.abekazuki.koelog.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class LikeEscapeTest {

    @Test
    fun `記号を含まない検索語はそのまま返す`() {
        assertEquals("外郎売", LikeEscape.escape("外郎売"))
        assertEquals("", LikeEscape.escape(""))
    }

    @Test
    fun `パーセントはエスケープする`() {
        assertEquals("50\\%", LikeEscape.escape("50%"))
        assertEquals("\\%\\%", LikeEscape.escape("%%"))
    }

    @Test
    fun `アンダースコアはエスケープする`() {
        assertEquals("\\_", LikeEscape.escape("_"))
        assertEquals("a\\_b\\%c", LikeEscape.escape("a_b%c"))
    }

    @Test
    fun `エスケープ文字のバックスラッシュ自体もエスケープする`() {
        assertEquals("\\\\", LikeEscape.escape("\\"))
        // バックスラッシュを先に処理しないと、% の前に付けた \ まで二重になる
        assertEquals("\\\\\\%", LikeEscape.escape("\\%"))
        assertEquals('\\', LikeEscape.ESCAPE_CHAR)
    }
}
