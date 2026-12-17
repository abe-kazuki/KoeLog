package com.abekazuki.koelog.feature.analytics.ui

import android.content.ClipData
import android.content.Intent
import android.net.Uri

/**
 * 書き出した CSV を共有シートで送る Intent。
 *
 * `createChooser` で包むと EXTRA_STREAM だけでは読み取り権限が送り先に渡らない OS があるため、
 * 同じ URI を `ClipData` にも入れる。送り先には読み取りだけを許し、書き込みは許さない。
 */
fun buildShareIntent(uri: Uri): Intent {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = ClipData.newRawUri("", uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    return Intent.createChooser(send, "CSV を共有")
}
