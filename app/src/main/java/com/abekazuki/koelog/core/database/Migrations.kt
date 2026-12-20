package com.abekazuki.koelog.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** bpm_records を滑舌の評価列付きの drill_records に置き換える（既存のBPM記録は引き継ぐ） */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `drill_records` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `sessionId` INTEGER NOT NULL,
                `exerciseName` TEXT NOT NULL,
                `bpm` INTEGER,
                `vowelClarity` INTEGER,
                `consonantClarity` INTEGER,
                `resonance` INTEGER,
                `weakSounds` TEXT NOT NULL,
                `memo` TEXT NOT NULL,
                FOREIGN KEY(`sessionId`) REFERENCES `practice_sessions`(`id`)
                    ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            INSERT INTO drill_records
                (id, sessionId, exerciseName, bpm, vowelClarity, consonantClarity, resonance, weakSounds, memo)
            SELECT id, sessionId, exerciseName, bpm, NULL, NULL, NULL, '', ''
            FROM bpm_records
            """.trimIndent()
        )
        db.execSQL("DROP TABLE bpm_records")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_drill_records_sessionId` ON `drill_records` (`sessionId`)")
    }
}

/** 発声の種目記録の表 voice_records を足す（既存の表には触らない） */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `voice_records` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `sessionId` INTEGER NOT NULL,
                `exerciseName` TEXT NOT NULL,
                `seconds` INTEGER,
                `breathSupport` INTEGER,
                `volume` INTEGER,
                `pitchStability` INTEGER,
                `memo` TEXT NOT NULL,
                FOREIGN KEY(`sessionId`) REFERENCES `practice_sessions`(`id`)
                    ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_voice_records_sessionId` ON `voice_records` (`sessionId`)")
    }
}
