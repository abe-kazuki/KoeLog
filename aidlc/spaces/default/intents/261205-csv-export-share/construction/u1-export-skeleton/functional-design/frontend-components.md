# Frontend Components — U1 u1-export-skeleton

画面は既存の分析画面（`AnalyticsScreen`）に部品を足すだけで、新しい画面は作らない。見た目は `aidlc/spaces/default/intents/261205-csv-export-share/inception/refined-mockups/mockups.md` の画面 1（通常のボタン）と画面 3（共有シート）。

## 部品の構成

```
AnalyticsScreen(viewModel, snackbarHostState)
├─ （データがあるとき）既存の Column + verticalScroll
│   ├─ ExportCsvButton            ← U1 で追加（先頭、右寄せ、画面と一緒にスクロール）
│   └─ 既存のカード群
├─ （データが無いとき）既存の案内文   ← ボタンは U3 で追加
└─ ExportResultEffect             ← U1 で追加（Ready を受けて共有シートを開く）
```

## ExportCsvButton

| 項目 | U1 での内容 |
|---|---|
| 見た目 | `OutlinedButton`、共有アイコン + 「CSV で書き出す」 |
| 入力 | `isExporting: Boolean`、`onClick: () -> Unit` |
| 有効・無効 | `isExporting` のあいだは無効（二重押しを画面側でも防ぐ。ViewModel でも無視する） |
| 書き出し中の見た目 | U1 では無効にするだけ。回転表示と「書き出し中…」は U3 |
| 読み上げ | ボタンの文言がそのまま読み上げられる（アイコンは飾りとして説明なし） |

## ExportResultEffect（結果の処理）

- `exportState.result` を見て、`Ready(uri)` なら `Intent.createChooser(ACTION_SEND …, "CSV を共有")` を `startActivity` で開き、すぐに `onExportResultHandled()` を呼ぶ。
- U1 では `NoRecords` と `Failed` も `onExportResultHandled()` を呼んで消すだけにする。U3 がここに Snackbar の表示を足す。
- 共有シートの起動に失敗したとき（受け取れるアプリが無いなど、`ActivityNotFoundException`）は、U1 では結果を消して何もしない。U3 で失敗の Snackbar に合わせるかを決める。

## 状態の受け取り方

- `val exportState by viewModel.exportState.collectAsState()`（既存の他の状態と同じ書き方）。
- `snackbarHostState` は引数として受け取るが、U1 では使わない。

## Sources

- 画面: `aidlc/spaces/default/intents/261205-csv-export-share/inception/refined-mockups/mockups.md`、`aidlc/spaces/default/intents/261205-csv-export-share/inception/refined-mockups/interaction-spec.md`
- 約束: `aidlc/spaces/default/intents/261205-csv-export-share/inception/contract-design/contract-summary.md`（C3、C4、C5）
- 既存の画面: `app/src/main/java/com/abekazuki/koelog/ui/analytics/AnalyticsScreen.kt`
- 共有シートの起動失敗の扱いは、U1 では結果を消すだけにする [assumption]
