# Functional Spec — U2 u2-csv-format

この Unit が実装するストーリー（`inception/user-stories/stories.md`）: US2.1、US2.2、US2.3、US2.4。

U1 で入口だけ作った `PracticeLogCsv.build(sessions)` の中身を、要件どおりの 14 列の CSV に置き換える。入口の形（名前・引数・戻り値）と `fileName()` は変えない（約束 C1）。画面・ファイル・共有は U1 のまま。

## 流れ: CSV を組み立てる

1. 入力のセッション一覧を、日付 → 作成日時 → ID の古い順に並べる（BR2.1）。入力の並び順には頼らない。
2. 出力の先頭に BOM を置く（BR4.3）。
3. 見出し行を書く（BR1.1）。
4. 並べたセッションを 1 つずつ見る:
   1. 種目記録を ID 順に、1 件ずつ「種目」の行にする（BR1.2、BR2.2）。
   2. 間違いを ID 順に、1 件ずつ「間違い」の行にする（BR1.3、BR2.2）。
   3. どちらも 0 件なら「メモのみ」の 1 行にする（BR1.4）。
   4. どの行にも、セッションの日付と 2 つのメモを入れる（BR1.5）。
5. 各セルの値を BR3.1〜BR3.5 の書き方で文字にし、BR4.1 の規則で必要なものだけ囲む。
6. セルをカンマでつなぎ、行の後に CRLF を付ける（BR4.2）。
7. セッションが 0 件なら、手順 4 で何も足さず、BOM + 見出し + CRLF だけになる（BR1.6）。

例外は投げない。入力の値（空文字、改行、カンマ、BPM の 0 など）はすべて上の規則で文字にできる。

## 行の種類と列（埋める列 = ○、空 = 空欄）

| 列 | 種目 | 間違い | メモのみ |
|---|---|---|---|
| 日付 | ○ | ○ | ○ |
| 種類 | 種目 | 間違い | メモのみ |
| 種目名・BPM・母音の明瞭さ・子音の明瞭さ・響き・崩れた音 | ○（未入力の数値と崩れた音なしは空） |  |  |
| 単語・正しいアクセント・間違えたアクセント |  | ○ |  |
| 明細のメモ | ○ | ○ |  |
| ウォームアップ・滑舌メモ・音読・気づきメモ | ○ | ○ | ○ |

## 例（受け入れ基準から）

セッション 2026-12-05、ウォームアップ・滑舌メモ「口を大きく」、音読・気づきメモ空、種目記録 2 件（外郎売 BPM 120・母音 4・崩れた音 カ行とサ行、早口言葉 未入力のみ）、間違い 1 件（雨 平板型 → 頭高型、メモ「a,b」）:

```
﻿日付,種類,種目名,BPM,母音の明瞭さ,子音の明瞭さ,響き,崩れた音,単語,正しいアクセント,間違えたアクセント,明細のメモ,ウォームアップ・滑舌メモ,音読・気づきメモ⏎
2026-12-05,種目,外郎売,120,4,,,カ行・サ行,,,,,口を大きく,⏎
2026-12-05,種目,早口言葉,,,,,,,,,,口を大きく,⏎
2026-12-05,間違い,,,,,,,雨,平板型（0型）,頭高型（1型）,"a,b",口を大きく,⏎
```
（`⏎` は CRLF。先頭の見えない文字は BOM）

## 図（entities.md から作ったもの）

```mermaid
erDiagram
    PracticeSession ||--o{ DrillRecord : has
    PracticeSession ||--o{ Mistake : has
    PracticeSession ||--|{ CsvRow : "becomes 1..N rows"
    DrillRecord ||--o| CsvRow : "種目 row"
    Mistake ||--o| CsvRow : "間違い row"
```
<!-- Text fallback: 1 つのセッションは種目記録と間違いを 0 件以上持つ。セッションは 1 行以上の CSV の行になり、種目記録 1 件が「種目」の行 1 つ、間違い 1 件が「間違い」の行 1 つになる。子が無ければ「メモのみ」の 1 行。 -->

## 規則のまとめ（rules.md から作ったもの）

行の作り方 BR1.1〜BR1.7、並び順 BR2.1〜BR2.2、値の書き方 BR3.1〜BR3.5、書式 BR4.1〜BR4.3。詳しくは `rules.md`。

## U1 との関係

- `PracticeLogCsvTest` は U1 の最小版のテスト（見出し「日付」と 1 列）を、この仕様のテストに書き換える（約束 C1 で許されている）。`fileName()` のテストはそのまま残す。
- `AnalyticsViewModelTest` は CSV の中身を比べていない（`export` に渡された値が `build` の戻り値と同じかを見ている）ので、手を入れずに通るはず。

## 前提（質問せずに決めたこと）

- **崩れた音の並び順**: 入力の順ではなく、五十音の行の決まった順（ア行 → ワ行。`KanaRow` の並び）で書き、重複は 1 回にする。画面での選び方に左右されず、同じ記録はいつも同じセルになる。記録画面も保存時に同じ順に並べている（`RecordUiState` の `KanaRow.entries.filter`）ので、詳細画面の表示順とも一致する。後から 1 か所で変えられる。
- **並びのキーがすべて同じ場合**: ID は保存した記録ごとに一意なので、(日付, 作成日時, ID) がすべて同じになるのは保存前の記録（ID 0）を渡したときだけ。その場合は入力の順を保つ（安定ソート）。
- **テストで押さえる境界**（例に無いもの。レビューの指摘）: ダブルクォートを含むセル（AC2.4.2）、LF と CRLF の改行を含むセル（AC2.4.3）、メモのみの行（AC2.2.4）、BPM が 0 の行（「0」と書かれ空にならない）、崩れた音の重複と順。
- **数式に見える値（`=`・`+`・`-`・`@` で始まるメモなど）**: 手を加えずにそのまま書く（BR3.5、FR5.4 の「そのまま残す」）。書き出すのは本人の記録で、送り先も本人が選ぶため。表計算ソフトで数式として扱われるのを防ぐ加工（先頭に `'` を足すなど）は要件に無く、値が変わるので入れない。必要になれば要件として決め直す。
- **キャッシュの `exports/` の掃除**（U1 レビューの指摘）: U2 は純粋関数だけを担当するので扱わない。U3 の設計で決める。

## Sources

- 要件: `aidlc/spaces/default/intents/261205-csv-export-share/inception/requirements-analysis/requirements.md`（FR3〜FR5、NFR3、NFR4）
- ストーリー: `aidlc/spaces/default/intents/261205-csv-export-share/inception/user-stories/stories.md`（US2.1〜US2.4）
- 約束: `aidlc/spaces/default/intents/261205-csv-export-share/inception/contract-design/contract-summary.md`（C1、C6）
- Unit: `aidlc/spaces/default/intents/261205-csv-export-share/inception/units-generation/unit-of-work.md`
- 部品: `aidlc/spaces/default/intents/261205-csv-export-share/inception/domain-design/components.md`（`PracticeLogCsv` は `data/model/` の純粋関数で、Android に依存しない）
- 既存コード: `app/src/main/java/com/abekazuki/koelog/data/model/`（`PracticeSession`、`DrillRecord`、`Mistake`、`AccentType`、`KanaRow`、`PracticeLogCsv`）
