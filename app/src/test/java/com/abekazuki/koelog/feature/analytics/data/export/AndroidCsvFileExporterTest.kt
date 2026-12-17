package com.abekazuki.koelog.feature.analytics.data.export

import android.app.Application
import android.content.Context
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException
import java.lang.reflect.Modifier
import java.nio.file.Files

/** ファイルの書き出しと、Manifest の FileProvider（authority と公開パス）がそろっているかを確かめる */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class AndroidCsvFileExporterTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val exporter = AndroidCsvFileExporter(context)
    private val exportDir = File(context.cacheDir, "exports")

    /**
     * FileProvider は authority ごとの公開パスをプロセス全体で覚えている。Robolectric は
     * テストごとに別の cacheDir を作るため、前のテストのパスが残ると URI を作れない。
     * 実機では cacheDir は変わらないので、テストの中だけで消す。
     */
    @Before
    fun clearFileProviderCache() {
        val cacheField = FileProvider::class.java.declaredFields.single {
            Modifier.isStatic(it.modifiers) && Map::class.java.isAssignableFrom(it.type)
        }
        cacheField.isAccessible = true
        val cache = cacheField.get(null) as MutableMap<*, *>
        synchronized(cache) { cache.clear() }
    }

    /** `exports/` の外に置くファイル。掃除が外に及ばないことを確かめるために使う */
    private val outsideCsv = File(context.cacheDir, "outside.csv")

    @After
    fun tearDown() {
        exportDir.deleteRecursively()
        outsideCsv.delete()
    }

    @Test
    fun `exportsにファイルができ、中身が渡した文字列と同じになる`() = runTest {
        val csv = "﻿日付\r\n2026-12-05\r\n"

        exporter.export(csv, "koelog_20261205.csv")

        val file = File(exportDir, "koelog_20261205.csv")
        assertEquals(csv, file.readText(Charsets.UTF_8))
    }

    @Test
    fun `同じ名前で2回書くと上書きされる`() = runTest {
        exporter.export("1回目\r\n", "koelog_20261205.csv")
        exporter.export("2回目\r\n", "koelog_20261205.csv")

        assertEquals("2回目\r\n", File(exportDir, "koelog_20261205.csv").readText(Charsets.UTF_8))
        assertEquals(listOf("koelog_20261205.csv"), exportDir.list()?.toList())
    }

    @Test
    fun `返るURIはFileProviderのexportsを指すcontentのURI`() = runTest {
        val uri = exporter.export("日付\r\n", "koelog_20261205.csv")

        assertEquals("content://com.abekazuki.koelog.fileprovider/exports/koelog_20261205.csv", uri)
    }

    @Test
    fun `親フォルダを指す名前は書き出さない`() = runTest {
        assertRejected("../x.csv")
        assertFalse(File(context.cacheDir, "x.csv").exists())
    }

    @Test
    fun `区切り文字を含む名前は書き出さない`() = runTest {
        assertRejected("a/b.csv")
        assertRejected("a\\b.csv")
    }

    @Test
    fun `空の名前とcsv以外の名前は書き出さない`() = runTest {
        assertRejected("")
        assertRejected(".csv")
        assertRejected("koelog_20261205.txt")
        assertRejected("koelog_20261205")
    }

    @Test
    fun `書き出すと前の日付のCSVが消え、新しい1つだけが残る`() = runTest {
        val old = previousCsv()

        exporter.export("日付\r\n", "koelog_20261205.csv")

        assertFalse(old.exists())
        assertEquals(listOf("koelog_20261205.csv"), exportDir.list()?.toList())
    }

    @Test
    fun `前のCSVがあるところへ同じ名前で2回書いても、CSVは1つだけ残る`() = runTest {
        previousCsv()

        exporter.export("1回目\r\n", "koelog_20261205.csv")
        exporter.export("2回目\r\n", "koelog_20261205.csv")

        assertEquals(listOf("koelog_20261205.csv"), exportDir.list()?.toList())
        assertEquals("2回目\r\n", File(exportDir, "koelog_20261205.csv").readText(Charsets.UTF_8))
    }

    @Test
    fun `CSV以外のファイルと、csvで終わる名前のフォルダは消さない`() = runTest {
        exportDir.mkdirs()
        val memo = File(exportDir, "memo.txt").apply { writeText("メモ") }
        val folder = File(exportDir, "old.csv").apply { mkdirs() }

        exporter.export("日付\r\n", "koelog_20261205.csv")

        assertTrue(memo.isFile)
        assertTrue(folder.isDirectory)
        assertEquals(
            setOf("koelog_20261205.csv", "memo.txt", "old.csv"),
            exportDir.list()?.toSet()
        )
    }

    @Test
    fun `不正な名前で書き出そうとしても、前のCSVは消えない`() = runTest {
        val old = previousCsv()

        try {
            exporter.export("日付\r\n", "../x.csv")
            fail("「../x.csv」は書き出せないはず")
        } catch (e: IllegalArgumentException) {
            // 期待どおり
        }

        assertTrue(old.isFile)
        assertEquals(listOf(old.name), exportDir.list()?.toList())
    }

    @Test
    fun `書き込みに失敗したら例外になり、前のCSVは残る`() = runTest {
        val old = previousCsv()
        // 同じ名前のフォルダがあると writeText がファイルを開けずに失敗する
        File(exportDir, "koelog_20261205.csv").mkdirs()

        try {
            exporter.export("日付\r\n", "koelog_20261205.csv")
            fail("フォルダには書けないはず")
        } catch (e: IOException) {
            // 期待どおり
        }

        assertTrue(old.isFile)
        assertEquals("前の日付\r\n", old.readText(Charsets.UTF_8))
    }

    @Test
    fun `exportsの外のCSVを指すリンクがあっても、外のCSVは消さない`() = runTest {
        exportDir.mkdirs()
        outsideCsv.writeText("外のファイル")
        val linkCreated = try {
            Files.createSymbolicLink(File(exportDir, "link.csv").toPath(), outsideCsv.toPath())
            true
        } catch (e: Exception) {
            // リンクを作れない環境（権限やファイルシステムの都合）では確かめようがないので飛ばす
            false
        }
        assumeTrue("シンボリックリンクを作れない環境", linkCreated)

        exporter.export("日付\r\n", "koelog_20261205.csv")

        assertTrue(outsideCsv.isFile)
        assertEquals("外のファイル", outsideCsv.readText())
    }

    /** 前の日に書き出した CSV を `exports/` に置く */
    private fun previousCsv(): File {
        exportDir.mkdirs()
        return File(exportDir, "koelog_20261204.csv").apply { writeText("前の日付\r\n", Charsets.UTF_8) }
    }

    private suspend fun assertRejected(fileName: String) {
        try {
            exporter.export("日付\r\n", fileName)
            fail("「$fileName」は書き出せないはず")
        } catch (e: IllegalArgumentException) {
            // 期待どおり
        }
        assertFalse("「$fileName」でファイルができている", exportDir.list()?.isNotEmpty() == true)
    }
}
