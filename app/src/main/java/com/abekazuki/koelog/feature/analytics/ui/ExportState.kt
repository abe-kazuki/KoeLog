package com.abekazuki.koelog.feature.analytics.ui

/**
 * CSV 書き出しの状態。
 *
 * 結果をワンショットの知らせではなく状態で持つのは、画面が作り直されても
 * 取りこぼさず、処理したら [AnalyticsViewModel.onExportResultHandled] で消せるようにするため。
 */
data class ExportState(
    val isExporting: Boolean = false,
    val result: ExportResult? = null
)

/** 書き出しの結果。`Ready` などの短い名前がほかの型とぶつからないよう、種類は入れ子で置く */
sealed interface ExportResult {
    /** 書き出せた。[uri] は共有シートに渡す `content://` の URI */
    data class Ready(val uri: String) : ExportResult

    /** 記録が 0 件で、ファイルを作らなかった */
    data object NoRecords : ExportResult

    /** 読み出し・書き込み・URI の取得のどこかで失敗した */
    data object Failed : ExportResult
}
