package com.abekazuki.koelog.data.model

enum class AccentType(val code: Int, val displayName: String) {
    HEIBAN(0, "平板型（0型）"),
    ATAMADAKA(1, "頭高型（1型）"),
    NAKADAKA_2(2, "中高型（2型）"),
    NAKADAKA_3(3, "中高型（3型）"),
    NAKADAKA_4(4, "中高型（4型）"),
    NAKADAKA_5(5, "中高型（5型）"),
    ODAKA(-1, "尾高型");

    companion object {
        fun fromCode(code: Int): AccentType =
            entries.first { it.code == code }
    }
}
