# Performance Design — U3 u3-export-states

| ID | 設計 | 確かめ方 |
|---|---|---|
| NFR2.6 | 掃除は `AndroidCsvFileExporter.export()` の今の `withContext(Dispatchers.IO)` の中、`file.writeText(...)` のあとに置く private 関数 `deleteOtherCsvFiles(dir, keep)` で行う。ViewModel と画面は変えない | Robolectric のテスト（`AndroidCsvFileExporterTest`）で掃除の結果を確かめる。スレッドはコードレビュー |
| NFR2.7 | 回転表示は `ExportCsvButton` の中で、`isExporting` のときアイコンの代わりに `CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)` を出すだけ。重い処理は今までどおり ViewModel の `ioDispatcher` の中 | エミュレータで確かめる（PR の「未確認」欄） |
| NFR2.8 | `LaunchedEffect(exportState.result)` の中で、`NoRecords`・`Failed` のときは `rememberCoroutineScope()` の別のコルーチンで `snackbarHostState.currentSnackbarData?.dismiss()` → `showSnackbar(文言)` を始め、すぐに `viewModel.onExportResultHandled()` を呼ぶ。`showSnackbar` の完了は待たない | ViewModel のテスト: `onExportResultHandled()` のあと結果が `null` になり、同じ結果が二度処理されない。画面での 1 回だけはエミュレータで |

```text
// 形の目安
NoRecords -> { scope.launch { show("書き出す記録がありません") }; viewModel.onExportResultHandled() }
Failed    -> { scope.launch { show("書き出しに失敗しました。もう一度お試しください") }; viewModel.onExportResultHandled() }
Ready     -> try { startActivity(...) } catch (e: Exception) { Log.w(...); scope.launch { show(失敗の文言) } } finally { viewModel.onExportResultHandled() }
```

## Sources

- `aidlc/spaces/default/intents/261205-csv-export-share/construction/u3-export-states/nfr-requirements/performance-requirements.md`
- `aidlc/spaces/default/intents/261205-csv-export-share/construction/u3-export-states/functional-design/functional-spec.md`
- `aidlc/spaces/default/intents/261205-csv-export-share/inception/contract-design/contract-summary.md`（C3、C4）
