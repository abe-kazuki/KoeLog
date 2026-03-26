package com.abekazuki.koelog

import android.app.Application
import com.abekazuki.koelog.data.local.KoeLogDatabase
import com.abekazuki.koelog.data.repository.MistakeRepository
import com.abekazuki.koelog.data.repository.MistakeRepositoryImpl

class KoeLogApplication : Application() {

    val database by lazy { KoeLogDatabase.getDatabase(this) }
    val repository: MistakeRepository by lazy {
        MistakeRepositoryImpl(database.mistakeDao())
    }
}
