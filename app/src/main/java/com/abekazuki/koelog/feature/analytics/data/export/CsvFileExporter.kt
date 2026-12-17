package com.abekazuki.koelog.feature.analytics.data.export

/**
 * CSV の文字列をファイルに書き、共有用の URI を返す。
 *
 * ViewModel に `android.net.Uri` を持ち込まないため、URI は文字列で返す。
 * テストでは偽物に差し替える。
 */
interface CsvFileExporter {

    /**
     * [csv] を [fileName] の名前で書き出す（同じ名前があれば上書き）。
     * 実装はスレッドを自分で切り替えるので、呼び出し側は気にしなくてよい。
     * 書けたあと `exports/` のほかの CSV を消し、最新の 1 つだけを残す（キャッシュが溜まらないため）。
     * 書き込みに失敗したときは何も消さない。
     *
     * @return 共有シートに渡す `content://` の URI
     * @throws Exception 書き込みや URI の取得に失敗したとき（握りつぶさない）
     */
    suspend fun export(csv: String, fileName: String): String
}
