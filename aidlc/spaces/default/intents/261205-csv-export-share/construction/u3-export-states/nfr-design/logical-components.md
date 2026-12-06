# Logical Components — U3 u3-export-states

新しい部品は作らない。U1 の部品に手を入れる。

| 部品 | ファイル | U3 で変えること | 受け持つ ID |
|---|---|---|---|
| `AndroidCsvFileExporter` | `app/src/main/java/com/abekazuki/koelog/data/export/AndroidCsvFileExporter.kt` | 書いたあとに `deleteOtherCsvFiles()` | NFR2.6、NFR5.5〜5.7 |
| `CsvFileExporter`（interface） | `.../data/export/CsvFileExporter.kt` | KDoc に「書けたあと `exports/` のほかの CSV を消す」を足す（形は変えない） | C2 の記録 |
| `AnalyticsViewModel` | `.../ui/analytics/AnalyticsViewModel.kt` | `catch (e: Exception)` で `Log.w` を足すだけ | NFR3.7、NFR3.8 |
| `AnalyticsScreen` | `.../ui/analytics/AnalyticsScreen.kt` | `ExportCsvButton` の回転表示、結果の Snackbar、0 件の案内の下のボタン、共有シートの起動失敗の Snackbar（`catch` を `ActivityNotFoundException` から `Exception` に広げる）、`@Suppress("UNUSED_PARAMETER")` を外す | NFR2.7、NFR2.8 |
| テスト | `AnalyticsViewModelTest.kt`、`AndroidCsvFileExporterTest.kt` | 足す（NFR4.6、NFR4.7） | — |

```mermaid
flowchart LR
    B[ExportCsvButton] -->|exportCsv| VM[AnalyticsViewModel]
    VM -->|export| EX[AndroidCsvFileExporter]
    EX -->|書く → 古い CSV を消す| D[(cache/exports)]
    VM -->|exportState| FX[ExportResultEffect]
    FX -->|Ready| SS[共有シート]
    FX -->|NoRecords / Failed / 起動失敗| SB[共有 SnackbarHostState]
```
<!-- Text fallback: ボタンが ViewModel の exportCsv を呼び、ViewModel は Exporter で書き出す。Exporter は書いたあと古い CSV を消す。ViewModel の状態を画面の ExportResultEffect が見て、成功なら共有シート、0 件・失敗・起動失敗なら共有の Snackbar を出す。 -->

- 外部ライブラリとアクセス許可は足さない（NFR1.6）。
- README は設計判断の CSV の行に「書き出すたびに前の CSV を消す」、画面構成の分析画面に「書き出し中の表示・0 件と失敗の知らせ・案内の下のボタン」を足す。

## Sources

- `aidlc/spaces/default/intents/261205-csv-export-share/construction/u3-export-states/nfr-requirements/tech-stack-decisions.md`
- `aidlc/spaces/default/intents/261205-csv-export-share/construction/u3-export-states/functional-design/functional-spec.md`
- `aidlc/spaces/default/intents/261205-csv-export-share/inception/contract-design/contract-summary.md`
