package com.abekazuki.koelog.core.database.relation

import androidx.room.Embedded
import androidx.room.Relation
import com.abekazuki.koelog.core.database.entity.DrillRecordEntity
import com.abekazuki.koelog.core.database.entity.MistakeEntity
import com.abekazuki.koelog.core.database.entity.PracticeSessionEntity
import com.abekazuki.koelog.core.database.entity.VoiceRecordEntity

data class PracticeSessionWithDetails(
    @Embedded val session: PracticeSessionEntity,
    @Relation(parentColumn = "id", entityColumn = "sessionId")
    val drillRecords: List<DrillRecordEntity>,
    @Relation(parentColumn = "id", entityColumn = "sessionId")
    val mistakes: List<MistakeEntity>,
    @Relation(parentColumn = "id", entityColumn = "sessionId")
    val voiceRecords: List<VoiceRecordEntity>
)
