package com.abekazuki.koelog.data.model

/**
 * LIKE の検索語に含まれる `%` と `_` を、ワイルドカードではなく文字として扱うためのエスケープ。
 * SQL 側の `ESCAPE '\'` と組で使う。片方だけだと `\` がただの文字になり、エスケープが効かない。
 */
object LikeEscape {
    const val ESCAPE_CHAR = '\\'

    fun escape(keyword: String): String =
        // エスケープ文字そのものを先に処理する。後にすると、% や _ の前に付けた \ まで二重になる
        keyword
            .replace("$ESCAPE_CHAR", "$ESCAPE_CHAR$ESCAPE_CHAR")
            .replace("%", "$ESCAPE_CHAR%")
            .replace("_", "${ESCAPE_CHAR}_")
}
