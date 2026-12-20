package com.abekazuki.koelog.core.database

import android.app.Application
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.abekazuki.koelog.core.database.entity.PracticeSessionEntity
import com.abekazuki.koelog.core.database.entity.VoiceRecordEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * v3 の DB を MIGRATION_3_4 で v4 に上げられることを確かめる。
 * スキーマを書き出していない（exportSchema = false）ので、v4 の DB から voice_records を消して
 * v3 の形を作り、Room に開かせる。移行後の表が Entity と食い違えば Room が開くときに例外を投げる。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class MigrationsTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val dbName = "migration-test.db"

    @Before
    fun setUp() {
        context.deleteDatabase(dbName)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(dbName)
    }

    /** v3 の形の DB（セッション1件入り）を作り、そのセッションの ID を返す */
    private fun createVersion3Database(): Long {
        val v4 = Room.databaseBuilder(context, KoeLogDatabase::class.java, dbName).build()
        val sessionId = runBlocking {
            v4.practiceSessionDao().insert(
                PracticeSessionEntity(date = LocalDate.of(2026, 11, 1), warmupMemo = "残す", createdAt = 0L)
            )
        }
        v4.close()

        SQLiteDatabase.openDatabase(context.getDatabasePath(dbName).path, null, SQLiteDatabase.OPEN_READWRITE)
            .use { db ->
                db.execSQL("DROP INDEX `index_voice_records_sessionId`")
                db.execSQL("DROP TABLE `voice_records`")
                db.version = 3
            }
        return sessionId
    }

    private fun openMigrated(): KoeLogDatabase =
        Room.databaseBuilder(context, KoeLogDatabase::class.java, dbName)
            .addMigrations(MIGRATION_2_3, MIGRATION_3_4)
            .build()

    @Test
    fun `v3からv4に上げても既存の記録は残り、発声の記録を保存できる`() = runBlocking {
        val sessionId = createVersion3Database()

        val migrated = openMigrated()
        try {
            val sessions = migrated.practiceSessionDao().getAllWithDetails().first()
            assertEquals(listOf("残す"), sessions.map { it.session.warmupMemo })

            migrated.voiceRecordDao().insertAll(
                listOf(VoiceRecordEntity(sessionId = sessionId, exerciseName = "ロングトーン", seconds = 20))
            )
            assertEquals(20, migrated.voiceRecordDao().getSecondsHistory().first().single().seconds)
        } finally {
            migrated.close()
        }
    }

    @Test
    fun `v4に上げたあと、セッションを消すと発声の記録も消える`() = runBlocking {
        val sessionId = createVersion3Database()

        val migrated = openMigrated()
        try {
            migrated.voiceRecordDao().insertAll(
                listOf(VoiceRecordEntity(sessionId = sessionId, exerciseName = "ハミング", seconds = 8))
            )
            migrated.practiceSessionDao().delete(
                PracticeSessionEntity(id = sessionId, date = LocalDate.of(2026, 11, 1), createdAt = 0L)
            )
            assertEquals(emptyList<Any>(), migrated.voiceRecordDao().getSecondsHistory().first())
        } finally {
            migrated.close()
        }
    }
}
