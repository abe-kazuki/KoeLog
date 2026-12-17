package com.abekazuki.koelog.feature.analytics.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class ShareIntentTest {

    private val uri = Uri.parse("content://com.abekazuki.koelog.fileprovider/exports/koelog_20261205.csv")

    /** chooser の中に包まれた、送り先に渡る Intent */
    @Suppress("DEPRECATION")
    private fun innerIntent(): Intent {
        val chooser = buildShareIntent(uri)
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        val inner = chooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        assertNotNull("chooser に送る Intent が入っていない", inner)
        return inner!!
    }

    @Test
    fun `共有シートの中のIntentはACTION_SENDでtext_csv`() {
        val intent = innerIntent()

        assertEquals(Intent.ACTION_SEND, intent.action)
        assertEquals("text/csv", intent.type)
    }

    @Suppress("DEPRECATION")
    @Test
    fun `EXTRA_STREAMとClipDataの両方にURIが入る`() {
        val intent = innerIntent()

        assertEquals(uri, intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM))
        val clip = intent.clipData!!
        assertEquals(1, clip.itemCount)
        assertEquals(uri, clip.getItemAt(0).uri)
    }

    @Test
    fun `送り先には読み取りだけを許し、書き込みは許さない`() {
        val flags = innerIntent().flags

        assertTrue(flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        assertEquals(0, flags and Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
    }
}
