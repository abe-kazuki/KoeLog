# Logical Components — U1 u1-export-skeleton

U1 はアプリ（`:app`）の中だけで動く。サーバーや別のプロセスは無い。部品ごとに、失敗したときに影響が及ぶ範囲をまとめる。

| 部品 | 置き場所 | 失敗したときの範囲 | 対処 |
|---|---|---|---|
| `PracticeLogCsv` | `data/model/`（純粋関数） | 例外を出さない（C1） | — |
| `CsvFileExporter` / `AndroidCsvFileExporter` | `data/export/` | 書き込みや URI の取得の失敗は例外として ViewModel に返る | ViewModel が `Failed` にする。記録の DB には触れないので記録は壊れない |
| `AnalyticsViewModel`（書き出し部分） | `ui/analytics/` | 書き出しの失敗は `exportState` の中だけに閉じ、既存の分析の状態（7 つの `StateFlow`）には影響しない | `Failed`（U3 で Snackbar）。キャンセルは投げ直す |
| `AnalyticsScreen` の結果処理 | `ui/analytics/` | 共有シートを開けない（受け取れるアプリが無い）とき、`ActivityNotFoundException` | 捕まえて結果を消す。アプリは落ちない |
| `FileProvider` の宣言 | `AndroidManifest.xml`、`res/xml/file_paths.xml` | authority の食い違いはすべての書き出しを失敗させる | Robolectric テストで検知する |
| DI の配線 | `KoeLogApplication`、`MainActivity`、`KoeLogApp` | 配線を誤るとビルドが通らない | ビルドで検知する |

## 共有する資源

- `cacheDir/exports/`: 書き出し専用のフォルダ。ほかの機能は使わない。
- 共有の `SnackbarHostState`: U1 では受け取るだけで使わない（U3 で使う）。

## Sources

- 部品: `aidlc/spaces/default/intents/261205-csv-export-share/inception/domain-design/components.md`
- 約束: `aidlc/spaces/default/intents/261205-csv-export-share/inception/contract-design/contract-summary.md`
- 要件: `aidlc/spaces/default/intents/261205-csv-export-share/construction/u1-export-skeleton/nfr-requirements/performance-requirements.md`, `aidlc/spaces/default/intents/261205-csv-export-share/construction/u1-export-skeleton/nfr-requirements/security-requirements.md`
- 振る舞い: `aidlc/spaces/default/intents/261205-csv-export-share/construction/u1-export-skeleton/functional-design/functional-spec.md`, `aidlc/spaces/default/intents/261205-csv-export-share/construction/u1-export-skeleton/functional-design/frontend-components.md`
