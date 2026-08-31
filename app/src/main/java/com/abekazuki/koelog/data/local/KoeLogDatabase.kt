package com.abekazuki.koelog.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.abekazuki.koelog.data.local.dao.BpmRecordDao
import com.abekazuki.koelog.data.local.dao.MistakeDao
import com.abekazuki.koelog.data.local.dao.PracticeSessionDao
import com.abekazuki.koelog.data.local.entity.BpmRecordEntity
import com.abekazuki.koelog.data.local.entity.MistakeEntity
import com.abekazuki.koelog.data.local.entity.PracticeSessionEntity

@Database(
    entities = [MistakeEntity::class, PracticeSessionEntity::class, BpmRecordEntity::class],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class KoeLogDatabase : RoomDatabase() {

    abstract fun mistakeDao(): MistakeDao
    abstract fun practiceSessionDao(): PracticeSessionDao
    abstract fun bpmRecordDao(): BpmRecordDao

    companion object {
        @Volatile
        private var INSTANCE: KoeLogDatabase? = null

        fun getDatabase(context: Context): KoeLogDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    KoeLogDatabase::class.java,
                    "koelog_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
