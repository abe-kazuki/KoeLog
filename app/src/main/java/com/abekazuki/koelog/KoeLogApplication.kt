package com.abekazuki.koelog

import android.app.Application
import com.abekazuki.koelog.data.local.KoeLogDatabase
import com.abekazuki.koelog.data.repository.PracticeSessionRepository
import com.abekazuki.koelog.data.repository.PracticeSessionRepositoryImpl

class KoeLogApplication : Application() {

    val database by lazy { KoeLogDatabase.getDatabase(this) }
    val practiceSessionRepository: PracticeSessionRepository by lazy {
        PracticeSessionRepositoryImpl(
            database = database,
            sessionDao = database.practiceSessionDao(),
            drillDao = database.drillRecordDao(),
            mistakeDao = database.mistakeDao()
        )
    }
}
