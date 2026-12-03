package com.abekazuki.koelog.data.model

/** 子（種目記録・間違い）1種類分の差分。変わっていない子はどこにも入らない */
data class ItemChanges<T>(
    val toInsert: List<T>,
    val toUpdate: List<T>,
    val toDeleteIds: List<Long>
)

/** 記録の編集前と編集後の差分。DB には変わったものだけを反映する */
data class SessionChanges(
    val drillRecords: ItemChanges<DrillRecord>,
    val mistakes: ItemChanges<Mistake>
) {
    companion object {
        /**
         * @throws IllegalArgumentException 別の記録どうしを比べたとき、[after] に [before] に無い子や
         *   同じ子が2つ含まれるとき（ほかの記録の子を書き換えないため）
         */
        fun between(before: PracticeSession, after: PracticeSession): SessionChanges {
            require(before.id == after.id) { "別の記録は比べられない: ${before.id} と ${after.id}" }
            return SessionChanges(
                drillRecords = itemChanges(
                    before = before.drillRecords,
                    after = after.drillRecords,
                    idOf = { it.id },
                    isSameContent = { old, new -> old == new }
                ),
                mistakes = itemChanges(
                    before = before.mistakes,
                    after = after.mistakes,
                    idOf = { it.id },
                    // 作成日時は編集で変えないので、違っても更新の理由にしない
                    isSameContent = { old, new -> old.copy(createdAt = new.createdAt) == new }
                )
            )
        }

        private fun <T> itemChanges(
            before: List<T>,
            after: List<T>,
            idOf: (T) -> Long,
            isSameContent: (T, T) -> Boolean
        ): ItemChanges<T> {
            val beforeById = before.associateBy(idOf)
            val (new, existing) = after.partition { idOf(it) == 0L }

            val existingIds = existing.map(idOf)
            require(existingIds.size == existingIds.toSet().size) { "同じ ID の子がある: $existingIds" }
            val unknownIds = existingIds - beforeById.keys
            require(unknownIds.isEmpty()) { "この記録に無い子がある: $unknownIds" }

            return ItemChanges(
                toInsert = new,
                toUpdate = existing.filterNot { isSameContent(beforeById.getValue(idOf(it)), it) },
                toDeleteIds = before.map(idOf) - existingIds.toSet()
            )
        }
    }
}
