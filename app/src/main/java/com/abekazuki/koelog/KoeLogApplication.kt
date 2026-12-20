package com.abekazuki.koelog

import android.app.Application
import com.abekazuki.koelog.feature.analytics.data.export.AndroidCsvFileExporter
import com.abekazuki.koelog.feature.analytics.data.export.CsvFileExporter
import com.abekazuki.koelog.core.database.KoeLogDatabase
import com.abekazuki.koelog.core.data.PracticeSessionRepository
import com.abekazuki.koelog.core.data.PracticeSessionRepositoryImpl

class KoeLogApplication : Application() {

    val database by lazy { KoeLogDatabase.getDatabase(this) }
    val practiceSessionRepository: PracticeSessionRepository by lazy {
        PracticeSessionRepositoryImpl(
            database = database,
            sessionDao = database.practiceSessionDao(),
            drillDao = database.drillRecordDao(),
            mistakeDao = database.mistakeDao(),
            voiceDao = database.voiceRecordDao()
        )
    }
    val csvFileExporter: CsvFileExporter by lazy { AndroidCsvFileExporter(this) }
}
