package com.abekazuki.koelog.feature.record.model

data class ExercisePreset(
    val name: String,
    val referenceText: String? = null
)

val defaultExercisePresets = listOf(
    ExercisePreset(
        name = "アメンボ",
        referenceText = "あめんぼあかいなあいうえお うきもにこえびもおよいでる " +
            "かきのきくりのきかきくけこ きつつきこつこつかれけやき " +
            "ささげにすをかけさしすせそ そのうおあさせでさしました"
    ),
    ExercisePreset(
        name = "外郎売",
        referenceText = "拙者親方と申すは、お立ち会いの中に、御存じのお方もござりましょうが、" +
            "御江戸を発って二十里上方、相州小田原一色町をお過ぎなされて、" +
            "青物町を登りへおいでなさるれば、欄干橋虎屋藤右衛門、" +
            "只今は剃髪致して円斎と名乗りまする。"
    ),
    ExercisePreset(name = "割り箸発声"),
    ExercisePreset(name = "母音練習（あいうえお）", referenceText = "あいうえお"),
    ExercisePreset(name = "生麦生米生卵", referenceText = "生麦生米生卵"),
    ExercisePreset(name = "東京特許許可局", referenceText = "東京特許許可局"),
    ExercisePreset(name = "隣の客はよく柿食う客だ", referenceText = "隣の客はよく柿食う客だ"),
    ExercisePreset(name = "赤巻紙青巻紙黄巻紙", referenceText = "赤巻紙青巻紙黄巻紙"),
    ExercisePreset(name = "バスガス爆発", referenceText = "バスガス爆発"),
    ExercisePreset(
        name = "坊主が屏風に上手に坊主の絵を描いた",
        referenceText = "坊主が屏風に上手に坊主の絵を描いた"
    ),
    ExercisePreset(name = "腹式呼吸"),
    ExercisePreset(name = "ロングトーン"),
    ExercisePreset(name = "リップロール")
)
