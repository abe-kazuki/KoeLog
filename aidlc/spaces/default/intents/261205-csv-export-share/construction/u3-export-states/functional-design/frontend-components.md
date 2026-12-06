# Frontend Components — U3 u3-export-states

## 部品の並び

```
AnalyticsScreen(viewModel, snackbarHostState)
├── ExportResultEffect           … 結果を 1 回だけ処理する（共有シート / Snackbar）
├── [データなし] Box（中央）
│   └── Column
│       ├── Text「データが溜まると分析結果が表示されます」（既存）
│       └── ExportCsvButton      … U3 で足す（画面 4）
└── [データあり] Column（既存のスクロール）
    ├── ExportCsvButton（右寄せ、U1）
    └── 既存の分析の各セクション
```

## ExportCsvButton（U1 の部品に見た目を足す）

| 引数 | 型 | 説明 |
|---|---|---|
| isExporting | Boolean | true のとき押せない。アイコンの代わりに `CircularProgressIndicator`（18dp、線の太さ 2dp）、文言「書き出し中…」 |
| onClick | () -> Unit | `viewModel::exportCsv` |
| modifier | Modifier | 置き場所（データありは右寄せ、データなしは中央） |

| 状態 | 見た目 |
|---|---|
| default | `OutlinedButton`、`Icons.Default.Share` + 「CSV で書き出す」 |
| loading | 押せない。回転表示 + 「書き出し中…」。読み上げは「書き出し中…、無効」（ボタンの無効状態と文言で自然にそうなる） |
| 結果のあと | default に戻る（失敗は Snackbar で知らせる） |

## ExportResultEffect（`AnalyticsScreen` の中の `LaunchedEffect(exportState.result)`）

| 結果 | すること |
|---|---|
| `Ready(uri)` | 共有シートを開く（U1）。開けない（`ActivityNotFoundException`）ときは失敗の Snackbar。最後に必ず `onExportResultHandled()` |
| `NoRecords` | 出ている Snackbar を消して「書き出す記録がありません」を出し始め、`onExportResultHandled()` |
| `Failed` | 出ている Snackbar を消して「書き出しに失敗しました。もう一度お試しください」を出し始め、`onExportResultHandled()` |
| なし | 何もしない |

- Snackbar は `LaunchedEffect` の中で待たずに出すため、`rememberCoroutineScope()` の別のコルーチンで `showSnackbar` を呼び、すぐに `onExportResultHandled()` を呼ぶ（functional-spec.md「Snackbar の扱い」）。
- 文言は Compose の中に日本語で書く（`team.md` Code Style）。

## 確かめ方

- 画面（Composable）のテストは書かない決まり（`team.md`）。次は PR の「未確認」欄に書き、エミュレータで確かめてもらう:
  - 書き出し中に回転表示と「書き出し中…」が出て、押せないこと
  - 記録 0 件で、案内の下にボタンが出て、押すと「書き出す記録がありません」が出ること
  - 失敗の Snackbar（確かめにくいので、受け取れるアプリが無い状態や容量の少ないエミュレータで）
  - 別のタブにいる間に終わった結果が、分析タブに戻ったときに 1 回だけ出ること
- ViewModel の振る舞い（0 件で `NoRecords`、例外で `Failed`、どの結果のあとでももう一度始められる、処理したあと結果が消える）と、古い CSV の掃除は、ユニットテストで確かめる。
