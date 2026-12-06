# Tech Stack Decisions — U3 u3-export-states

既存の構成（`aidlc/spaces/default/codekb/KoeLog/technology-stack.md`: Kotlin、Jetpack Compose Material3、JUnit4、Robolectric、`kotlinx-coroutines-test`）のまま。新しく選ぶものは無い。

| ID | 決めたこと | 理由 |
|---|---|---|
| NFR1.6 | 回転表示は Material3 の `CircularProgressIndicator`、知らせは既存の共有 `SnackbarHostState`。ライブラリもアクセス許可も足さない | NFR1。既存の記録画面と同じ知らせ方にそろえる |
| NFR4.6 | ViewModel のテストは `AnalyticsViewModelTest` に足す（`kotlinx-coroutines-test` と偽の Repository・`FakeCsvFileExporter`）: 0 件で `NoRecords`、例外で `Failed`、`Failed`・`NoRecords`・`Ready` のどのあとでも次の `exportCsv()` が始まる、処理後に結果が消える、失敗で Repository に書き込みが無い | NFR4、`team.md` Testing Posture（ViewModel は実装してから同じコミットでテスト） |
| NFR4.7 | 古い CSV の掃除のテストは `AndroidCsvFileExporterTest`（Robolectric）に足す | ファイルと FileProvider の結合は U1 と同じく Robolectric で確かめる |
| NFR4.8 | 画面（Composable）のテストは書かない。書き出し中の見た目、0 件・失敗の Snackbar、0 件の案内の下のボタン、別タブで終わった結果が 1 回だけ出ることは PR の「未確認」欄に書く | `team.md`（画面のテストと instrumented test は書かない） |

## Sources

- `aidlc/spaces/default/codekb/KoeLog/technology-stack.md`
- `aidlc/spaces/default/intents/261205-csv-export-share/construction/u3-export-states/functional-design/functional-spec.md`
- `aidlc/spaces/default/intents/261205-csv-export-share/inception/requirements-analysis/requirements.md`（NFR1、NFR4）
