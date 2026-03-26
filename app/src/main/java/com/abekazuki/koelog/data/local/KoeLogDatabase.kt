package com.abekazuki.koelog.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.abekazuki.koelog.data.local.dao.MistakeDao
import com.abekazuki.koelog.data.local.entity.MistakeEntity

@Database(entities = [MistakeEntity::class], version = 1, exportSchema = false)
abstract class KoeLogDatabase : RoomDatabase() {

    abstract fun mistakeDao(): MistakeDao

    companion object {
        @Volatile
        private var INSTANCE: KoeLogDatabase? = null

        fun getDatabase(context: Context): KoeLogDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    KoeLogDatabase::class.java,
                    "koelog_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
