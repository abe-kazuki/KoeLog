# Logical Components — U2 u2-csv-format

新しい部品は作らない。既存の `PracticeLogCsv`（`app/src/main/java/com/abekazuki/koelog/data/model/PracticeLogCsv.kt`）の中身を置き換えるだけで、入口（`build`、`fileName`）の形は約束 C1 のまま。

```mermaid
flowchart LR
    VM[AnalyticsViewModel<br/>U1・ioDispatcher の中] -->|sessions| B[PracticeLogCsv.build]
    B --> S[並べ替え<br/>日付→作成日時→ID]
    S --> R[行を作る<br/>種目・間違い・メモのみ]
    R --> E[escape<br/>RFC 4180]
    E --> J[CRLF でつなぐ<br/>先頭に BOM]
    J -->|String| VM
```
<!-- Text fallback: U1 の AnalyticsViewModel が IO 用のディスパッチャの中で build を呼ぶ。build の中は、並べ替え → 行を作る → 各セルを escape → CRLF でつないで先頭に BOM、の順で、できた文字列を ViewModel に返す。 -->

| 中の役割 | 受け持つ ID | メモ |
|---|---|---|
| 並べ替え | NFR3.2、NFR2.5 | `sortedWith(compareBy({ it.date }, { it.createdAt }, { it.id }))`。安定ソートなので、キーがすべて同じなら入力の順を保つ |
| 行を作る | NFR3.3、NFR3.6 | 固定の 14 列の順で値を取り出す private 関数。種目・間違い・メモのみの 3 種類。セッションの中では種目記録を `sortedBy { it.id }`、間違いを `sortedBy { it.id }` で並べる（BR2.2）。崩れた音は `KanaRow.entries.filter { it in weakSounds }` で決まった順・重複なしにし、表示名を「・」でつなぐ（BR3.3）。アクセントと崩れた音の表示名は enum に固定の文字列で持っているので、`Context` は要らない |
| escape | NFR3.4、NFR3.5 | すべてのセルが通る 1 つの private 関数 |
| つなぐ | NFR2.5 | 1 つの `StringBuilder` に書き足す。件数に比例する時間で済む。並べ替えのコピー（参照の一覧）以外に、行やセルの一覧を全件分ためない |

- 外部ライブラリは使わない（NFR1.5）。Kotlin 標準と `java.time` だけ。
- スレッドは切り替えない（NFR2.5）。呼び出し側（U1）がすでに IO 用のディスパッチャの中で呼んでいる。
- テストは JUnit4 だけで、`app/src/test/java/com/abekazuki/koelog/data/model/PracticeLogCsvTest.kt` を書き換える（NFR4.3〜NFR4.5）。

## Sources

- `aidlc/spaces/default/intents/261205-csv-export-share/construction/u2-csv-format/nfr-requirements/tech-stack-decisions.md`
- `aidlc/spaces/default/intents/261205-csv-export-share/construction/u2-csv-format/functional-design/functional-spec.md`
- `aidlc/spaces/default/intents/261205-csv-export-share/inception/contract-design/contract-summary.md`
