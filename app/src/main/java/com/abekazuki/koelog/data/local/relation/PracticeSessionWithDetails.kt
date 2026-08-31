package com.abekazuki.koelog.data.local.relation

import androidx.room.Embedded
import androidx.room.Relation
import com.abekazuki.koelog.data.local.entity.BpmRecordEntity
import com.abekazuki.koelog.data.local.entity.MistakeEntity
import com.abekazuki.koelog.data.local.entity.PracticeSessionEntity

data class PracticeSessionWithDetails(
    @Embedded val session: PracticeSessionEntity,
    @Relation(parentColumn = "id", entityColumn = "sessionId")
    val bpmRecords: List<BpmRecordEntity>,
    @Relation(parentColumn = "id", entityColumn = "sessionId")
    val mistakes: List<MistakeEntity>
)
