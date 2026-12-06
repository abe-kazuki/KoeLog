# Tech Stack Decisions — U1 u1-export-skeleton

新しいライブラリは足さない（NFR1）。すべて既存の依存で作る。

| ID | 使うもの | 理由 |
|---|---|---|
| NFR1.2 | `androidx.core.content.FileProvider`（既存の `core-ktx` 1.12.0） | `content://` で一時的な読み取り権限だけを渡せる。依存を増やさない |
| NFR1.3 | `Intent.ACTION_SEND` + `Intent.createChooser`（Android 標準） | 共有シートを開く標準の方法 |
| NFR1.4 | Kotlin Coroutines（`withContext(ioDispatcher)`、`Flow.first()`）、既存の ViewModel / `StateFlow` | 既存のコードと同じ書き方。`ioDispatcher` は差し替え可能にしてテストする |
| NFR4.1 | テスト: JUnit4、`kotlinx-coroutines-test` 1.7.1、Robolectric 4.11.1（`AndroidCsvFileExporter`） | 既存のテスト構成のまま。画面のテストは書かない（`team.md`） |
| NFR4.2 | U1 の `PracticeLogCsv` は入口の形（C1）を決める最小版で、純粋関数として `data/model/` に置く。全列・エスケープ・境界値のテストを先に書く作業は U2 が受け持ち、U1 の最小版とそのテストを置き換える | NFR4 の中心（テストを先に書く純粋関数）は U2 で満たす。U1 では既存のテストがすべて通ることを保つ |

既存の構成（Kotlin 1.9.22、`minSdk 26`、Compose、Room、手動の DI）は変えない。

## Sources

- 要件: `aidlc/spaces/default/intents/261205-csv-export-share/inception/requirements-analysis/requirements.md`（NFR1、NFR4）
- 技術: `aidlc/spaces/default/codekb/KoeLog/technology-stack.md`
- チームの決まり: `aidlc/spaces/default/memory/team.md`（Testing Posture、Code Style）
