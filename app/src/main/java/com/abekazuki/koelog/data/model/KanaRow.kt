package com.abekazuki.koelog.data.model

enum class KanaRow(val displayName: String) {
    A("ア行"),
    KA("カ行"),
    GA("ガ行（鼻濁音）"),
    SA("サ行"),
    ZA("ザ行"),
    TA("タ行"),
    DA("ダ行"),
    NA("ナ行"),
    HA("ハ行"),
    BA("バ行"),
    PA("パ行"),
    MA("マ行"),
    YA("ヤ行"),
    RA("ラ行"),
    WA("ワ行");

    companion object {
        fun fromName(name: String): KanaRow? = entries.firstOrNull { it.name == name }
    }
}
