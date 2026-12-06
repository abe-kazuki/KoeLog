# ストーリーと Unit の対応 — 練習ログの CSV エクスポートと共有

ストーリーは `aidlc/spaces/default/intents/261205-csv-export-share/inception/user-stories/stories.md`、Unit は `unit-of-work.md`。

| Story | Unit ID | Directory | Reached through |
|---|---|---|---|
| US1.1 | U1 | u1-export-skeleton | |
| US1.2 | U1; U3 | u1-export-skeleton; u3-export-states | |
| US2.1 | U2 | u2-csv-format | existing: 分析画面の「CSV で書き出す」ボタン（U1 が作る） |
| US2.2 | U2 | u2-csv-format | existing: 分析画面の「CSV で書き出す」ボタン（U1 が作る） |
| US2.3 | U2 | u2-csv-format | existing: 分析画面の「CSV で書き出す」ボタン（U1 が作る） |
| US2.4 | U2 | u2-csv-format | existing: 分析画面の「CSV で書き出す」ボタン（U1 が作る） |
| US3.1 | U3 | u3-export-states | |
| US3.2 | U3 | u3-export-states | |

## 複数の Unit にまたがるもの

- **US1.2**: 二重開始を ViewModel で無視する処理（AC1.2.1）と、メインスレッドで重い処理をしないこと（AC1.2.2）は U1。書き出し中の見た目（回転表示と「書き出し中…」）と、どの結果のあとでももう一度始められること（AC1.2.3）は U3。

## 画面・操作と Unit

| 画面・操作（`refined-mockups/mockups.md`、`interaction-spec.md`） | Unit |
|---|---|
| 画面 1: 分析画面の「CSV で書き出す」ボタン（通常） | U1 |
| 画面 2: 書き出し中（回転表示・「書き出し中…」） | U3 |
| 画面 3: 共有シート | U1 |
| 画面 4: 記録 0 件（案内の下のボタン、Snackbar「書き出す記録がありません」） | U3 |
| 画面 5: 失敗（Snackbar「書き出しに失敗しました…」） | U3 |
| 受け取った CSV の中身 | U2 |

## Unit ごとの実装の順

- **U1**: `CsvFileExporter` の interface と Android 実装 → `FileProvider` の宣言とパス定義 → DI の配線 → ViewModel の `exportCsv()` と `ExportState`（`Ready`）→ ボタンと共有シート → ViewModel のテスト。
- **U2**: テスト（AC2.1〜AC2.4）を先に書いて失敗を確かめる → `PracticeLogCsv` を実装 → U1 の最低限の組み立てを置き換える。
- **U3**: ViewModel の `NoRecords`・`Failed`・`onExportResultHandled()` とテスト → 書き出し中の見た目 → 0 件の案内の下のボタン → Snackbar。

## 対応の確認

- ストーリー 8 本はすべていずれかの Unit に割り当てた。
- どの Unit にも 1 本以上のストーリーがある（U1: US1.1・US1.2、U2: US2.1〜US2.4、U3: US1.2・US3.1・US3.2）。

## Sources

- ストーリー: `aidlc/spaces/default/intents/261205-csv-export-share/inception/user-stories/stories.md`
- 要件: `aidlc/spaces/default/intents/261205-csv-export-share/inception/requirements-analysis/requirements.md`
- 部品: `aidlc/spaces/default/intents/261205-csv-export-share/inception/domain-design/components.md`, `aidlc/spaces/default/intents/261205-csv-export-share/inception/domain-design/decisions.md`
- 画面: `aidlc/spaces/default/intents/261205-csv-export-share/inception/refined-mockups/mockups.md`, `aidlc/spaces/default/intents/261205-csv-export-share/inception/refined-mockups/interaction-spec.md`
- 回答: `aidlc/spaces/default/intents/261205-csv-export-share/inception/units-generation/units-generation-questions.md`
