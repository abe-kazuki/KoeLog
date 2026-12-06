# Performance Requirements — U3 u3-export-states

U3 は表示と知らせを足すだけで、重い処理は増やさない。古い CSV の掃除だけがファイル操作として加わる。詳細 ID は U1・U2 と重ならないよう続き番号にする。

| ID | 要件 | 確かめ方 |
|---|---|---|
| NFR2.6 | 古い CSV の掃除は、書き込みと同じく `AndroidCsvFileExporter` の中の `Dispatchers.IO` で行い、メインスレッドでファイルを消さない | 掃除の処理が `export()` の `withContext(Dispatchers.IO)` の中にあること（コードレビュー）。Robolectric のテストで掃除の結果を確かめる |
| NFR2.7 | 書き出し中も分析画面のスクロールとタブの移動はできる（回転表示は Compose の標準の部品だけで、メインスレッドを待たせない） | エミュレータで確かめ、PR の「未確認」欄に書く（AC1.2.2 は U1 で ViewModel のテスト済み） |
| NFR2.8 | 結果の処理（共有シート・Snackbar）は 1 つの結果につき 1 回だけ。Snackbar の表示を待たずに `onExportResultHandled()` を呼ぶ | ViewModel のテスト: `onExportResultHandled()` のあと結果が `null`。画面での 1 回だけはエミュレータで確かめる |

## Sources

- `aidlc/spaces/default/intents/261205-csv-export-share/construction/u3-export-states/functional-design/functional-spec.md`
- `aidlc/spaces/default/intents/261205-csv-export-share/inception/requirements-analysis/requirements.md`（NFR2）
- `aidlc/spaces/default/intents/261205-csv-export-share/inception/contract-design/contract-summary.md`（C2、C3）
