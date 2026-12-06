package com.abekazuki.koelog.data.export

import android.app.Application
import android.content.Context
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.lang.reflect.Modifier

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

    @After
    fun tearDown() {
        exportDir.deleteRecursively()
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
