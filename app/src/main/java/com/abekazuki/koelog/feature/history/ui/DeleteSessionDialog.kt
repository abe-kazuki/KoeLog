package com.abekazuki.koelog.feature.history.ui

import androidx.compose.runtime.Composable
import com.abekazuki.koelog.core.model.PracticeSession
import com.abekazuki.koelog.core.ui.components.ConfirmDialog
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFormatter = DateTimeFormatter.ofPattern("yyyy/M/d (E)", Locale.JAPANESE)

/** 記録を削除する前の確認。履歴詳細と、履歴一覧のスワイプで共用する */
@Composable
fun DeleteSessionDialog(
    session: PracticeSession,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    ConfirmDialog(
        title = "この記録を削除しますか？",
        text = "${session.date.format(dateFormatter)} の記録です。" +
            "種目記録とアクセント間違いも一緒に消え、元に戻せません。",
        confirmLabel = "削除",
        dismissLabel = "キャンセル",
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}
