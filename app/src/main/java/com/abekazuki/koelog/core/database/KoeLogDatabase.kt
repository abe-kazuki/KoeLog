package com.abekazuki.koelog.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.abekazuki.koelog.core.database.dao.DrillRecordDao
import com.abekazuki.koelog.core.database.dao.MistakeDao
import com.abekazuki.koelog.core.database.dao.PracticeSessionDao
import com.abekazuki.koelog.core.database.entity.DrillRecordEntity
import com.abekazuki.koelog.core.database.entity.MistakeEntity
import com.abekazuki.koelog.core.database.entity.PracticeSessionEntity

@Database(
    entities = [MistakeEntity::class, PracticeSessionEntity::class, DrillRecordEntity::class],
    version = 3,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class KoeLogDatabase : RoomDatabase() {

    abstract fun mistakeDao(): MistakeDao
    abstract fun practiceSessionDao(): PracticeSessionDao
    abstract fun drillRecordDao(): DrillRecordDao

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
                    .addMigrations(MIGRATION_2_3)
                    // v1はセッション導入前のスキーマ（mistakesにsessionIdが無い）で、v1→v2はもともと作り直し前提だった。
                    // v1から直接v3に上がる端末だけDBを作り直し、v2→v3は上のMigrationでデータを引き継ぐ
                    .fallbackToDestructiveMigrationFrom(1)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
