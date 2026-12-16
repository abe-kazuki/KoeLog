package com.abekazuki.koelog.feature.analytics.data.export

import android.content.Context
import android.util.Log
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

        // 書けなければ例外がそのまま上がり、下の掃除には進まない（前の CSV は残る）
        file.writeText(csv, Charsets.UTF_8)
        // 共有した CSV がキャッシュに溜まり続けないよう、書けたあとで最新の 1 つだけを残す
        deleteOtherCsvFiles(dir, keep = file)

        // Manifest の `${applicationId}.fileprovider` と同じ値をコードでも作り、食い違いを防ぐ
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file).toString()
    }

    /**
     * [dir] 直下の、[keep] 以外の `.csv` の普通のファイルを消す。
     *
     * フォルダや `exports/` の外を指すリンクは、正規化したパスで親が [dir] でなければ触らない。
     * 消せなくても書き出し自体は成功しているので、ログに残して続ける。
     * ログにはファイル名だけを渡し、CSV の中身は出さない。
     */
    private fun deleteOtherCsvFiles(dir: File, keep: File) {
        val files = dir.listFiles() ?: return
        val canonicalDir = dir.canonicalFile
        for (f in files) {
            try {
                val isTarget = f.isFile &&
                    f.name.endsWith(".csv") &&
                    f.name != keep.name &&
                    f.canonicalFile.parentFile == canonicalDir
                if (isTarget && !f.delete()) {
                    Log.w(TAG, "古いCSVを消せませんでした: ${f.name}")
                }
            } catch (e: Exception) {
                Log.w(TAG, "古いCSVを消せませんでした: ${f.name}", e)
            }
        }
    }

    private companion object {
        const val TAG = "AndroidCsvFileExporter"
        const val EXPORT_DIR = "exports"
        val SAFE_FILE_NAME = Regex("[A-Za-z0-9_-]+\\.csv")
    }
}
