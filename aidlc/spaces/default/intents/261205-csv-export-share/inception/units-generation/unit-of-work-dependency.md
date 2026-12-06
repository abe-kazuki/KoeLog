# Unit の依存関係 — 練習ログの CSV エクスポートと共有

Unit は `unit-of-work.md` の 3 つ。ここでは、どの Unit がどの Unit に依存するかだけを示す（作る順番の決定は Delivery Planning で行う）。

```yaml
units:
  - name: u1-export-skeleton
    kind: ui
    depends_on: []
  - name: u2-csv-format
    kind: library
    depends_on: [u1-export-skeleton]
  - name: u3-export-states
    kind: ui
    depends_on: [u1-export-skeleton]
```

```mermaid
graph TD
    U2[U2 u2-csv-format] -->|依存| U1[U1 u1-export-skeleton]
    U3[U3 u3-export-states] -->|依存| U1
```
<!-- Text fallback: U2（CSV の中身）は U1（薄い版）に依存する。U3（状態と知らせ）も U1 に依存する。U2 と U3 のあいだに依存は無い。 -->

## 依存の理由

| 依存 | 理由 |
|---|---|
| U2 → U1 | U2 は U1 が作った `PracticeLogCsv` の入口（関数の名前と引数）と、それを呼ぶ ViewModel の流れを置き換える（Q2 [Q2]）。テストは純粋関数だけで通るが、置き換え先のコードは U1 にある |
| U3 → U1 | U3 は U1 が作った `ExportState`・`exportCsv()`・`ExportCsvButton`・DI の上に、結果の種類と見た目を足す |

## 接点（Unit をまたぐもの）

| 接点 | 決める Unit | 使う Unit | 形 |
|---|---|---|---|
| `PracticeLogCsv` の入口（`List<PracticeSession>` → CSV 文字列） | U1（入口） / U2（中身） | AnalyticsViewModel（U1） | Kotlin の関数呼び出し |
| `ExportState`（`isExporting`、`result`） | U1（`Ready` まで） / U3（`NoRecords`・`Failed`・`onExportResultHandled`） | AnalyticsScreen | `StateFlow` |
| `CsvFileExporter` | U1 | AnalyticsViewModel | interface の呼び出し（失敗は例外） |

## 並行して作れる組み合わせ

- U2 と U3 は互いに依存しないため、U1 のあとならどちらを先に作っても、並行して作ってもよい。どちらも `AnalyticsViewModel.kt` に触れる可能性があり（U2 は呼び出しの置き換え 1 か所、U3 は結果の分岐）、並行した場合は小さな衝突を解く必要がある。

## 薄い版（Walking Skeleton）

- 依存の無い U1 が最初の Unit になり、ボタン → CSV → ファイル → 共有シートの全部品をつないで単独で動く。U2・U3 が無くても、最低限の CSV で共有シートまで通せる。
- 確認はビルドとユニットテスト（`BUILD SUCCESSFUL`）に加え、エミュレータで共有シートが開くこと（`aidlc/spaces/default/memory/team.md` の Walking Skeleton）。

## Sources

- 回答: `aidlc/spaces/default/intents/261205-csv-export-share/inception/units-generation/units-generation-questions.md`（Q1 [Q1]、Q2 [Q2]）
- 部品: `aidlc/spaces/default/intents/261205-csv-export-share/inception/domain-design/components.md`
- 判断: `aidlc/spaces/default/intents/261205-csv-export-share/inception/domain-design/decisions.md`
- 要件: `aidlc/spaces/default/intents/261205-csv-export-share/inception/requirements-analysis/requirements.md`
- ストーリー: `aidlc/spaces/default/intents/261205-csv-export-share/inception/user-stories/stories.md`
