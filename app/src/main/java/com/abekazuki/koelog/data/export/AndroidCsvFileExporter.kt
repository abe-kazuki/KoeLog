package com.abekazuki.koelog.data.export

import android.content.Context
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/**
 * アプリ専用のキャッシュ `exports/` に CSV を書き、FileProvider の URI を返す。
 *
 * キャッシュに置くのはストレージの権限を求めないため。公開するのは
 * `res/xml/file_paths.xml` で `exports/` だけにしてあり、DB などは URI にできない。
 */
class AndroidCsvFileExporter(private val context: Context) : CsvFileExporter {

    override suspend fun export(csv: String, fileName: String): String = withContext(Dispatchers.IO) {
        // 名前に区切り文字や `..` が入るとフォルダの外を指せるので、許可リストで確かめる
        require(SAFE_FILE_NAME.matches(fileName)) { "書き出せないファイル名です: $fileName" }

        val dir = File(context.cacheDir, EXPORT_DIR)
        if (!dir.isDirectory && !dir.mkdirs()) {
            throw IOException("書き出し用のフォルダを作れませんでした: $dir")
        }
        val file = File(dir, fileName)
        // 許可リストを抜けても外に出ないよう、正規化したパスでも確かめる（多重の防御）
        require(file.canonicalFile.parentFile == dir.canonicalFile) {
            "書き出し用のフォルダの外は指せません: $fileName"
        }

        file.writeText(csv, Charsets.UTF_8)

        // Manifest の `${applicationId}.fileprovider` と同じ値をコードでも作り、食い違いを防ぐ
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file).toString()
    }

    private companion object {
        const val EXPORT_DIR = "exports"
        val SAFE_FILE_NAME = Regex("[A-Za-z0-9_-]+\\.csv")
    }
}
