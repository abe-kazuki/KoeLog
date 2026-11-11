package com.abekazuki.koelog.data.local.relation

import androidx.room.Embedded
import androidx.room.Relation
import com.abekazuki.koelog.data.local.entity.DrillRecordEntity
import com.abekazuki.koelog.data.local.entity.MistakeEntity
import com.abekazuki.koelog.data.local.entity.PracticeSessionEntity

data class PracticeSessionWithDetails(
    @Embedded val session: PracticeSessionEntity,
    @Relation(parentColumn = "id", entityColumn = "sessionId")
    val drillRecords: List<DrillRecordEntity>,
    @Relation(parentColumn = "id", entityColumn = "sessionId")
    val mistakes: List<MistakeEntity>
)
