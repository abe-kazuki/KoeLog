# Code Generation Plan — U1 u1-export-skeleton（薄い版: ボタンから共有シートまで）

## Summary

- Builds: 分析画面の「CSV で書き出す」ボタンから、最小の CSV（見出しと日付の 1 列）をキャッシュに書き、FileProvider 経由で共有シートを開くまでの一通り
- Touches: `data/model/PracticeLogCsv.kt`・`data/export/`・`ui/analytics/`（ViewModel・画面・共有 Intent）・`KoeLogApplication.kt`・`MainActivity.kt`・`AndroidManifest.xml`・`res/xml/file_paths.xml`・`README.md`
- Tests: 新しいユニットテスト 4 ファイル・計 21 件（純粋関数 5、Exporter の Robolectric 6、ViewModel 7、共有 Intent の Robolectric 3）

実装するストーリー: US1.1（AC1.1.1〜AC1.1.6）、US1.2（AC1.2.1・AC1.2.2）。AC1.2.3 は U3。設計: `functional-design/functional-spec.md`、`frontend-components.md`、`nfr-design/performance-design.md`、`security-design.md`、約束 C1〜C5（`inception/contract-design/contract-summary.md`）。

テストの進め方は Testing Contract（methodology: custom）に従う: Android に依存しない純粋関数（`PracticeLogCsv`）はテストを先に書いて失敗を確かめてから実装する。それ以外（ファイル書き出し・共有・ViewModel）は実装してから同じコミットでテストを書いて実行する。

## Steps

- [x] **Step 1: 作業ブランチ** — 最新の `origin/main` を取得し、`feature/csv-export` を切る（`team.md` Way of Working）。（全体）
- [x] **Step 2: テストの実行環境を確かめる** — 既存の JUnit4・Robolectric 4.11.1・`kotlinx-coroutines-test` 1.7.1 の構成のまま、`unit-test-instructions.md` の Unit 用コマンドが動くことを確かめる（新しいファイルが無い段階では「テストが見つからない」で止まることを確認し、既存の `./gradlew testDebugUnitTest` が通ることを先に確かめる）。設定ファイルの変更は無い。
- [x] **Step 3: `PracticeLogCsv` のテストを先に書く（Red）** — `app/src/test/java/com/abekazuki/koelog/data/model/PracticeLogCsvTest.kt` を作る。5 件: BOM で始まる / 見出し行が「日付」で CRLF で終わる / 空の一覧は BOM + 見出し + CRLF だけ / セッションの日付が `yyyy-MM-dd` で 1 行ずつ並ぶ（日付の古い順） / `fileName(2026-12-05)` が `koelog_20261205.csv`。実行して、クラスが無いため失敗することを確かめる。（US1.1 AC1.1.4、C1）
- [x] **Step 4: `PracticeLogCsv` の最小版を実装する（Green）** — `app/src/main/java/com/abekazuki/koelog/data/model/PracticeLogCsv.kt` に `object PracticeLogCsv { fun build(sessions: List<PracticeSession>): String; fun fileName(date: LocalDate): String }`。中身は見出し「日付」と日付の 1 列（U2 で置き換える）。Step 3 のテストが通ることを確かめる。（US1.1、C1）
- [x] **Step 5: `CsvFileExporter` と Android 実装、FileProvider の宣言** — `data/export/CsvFileExporter.kt`（interface、`suspend fun export(csv: String, fileName: String): String`）、`data/export/AndroidCsvFileExporter.kt`（`cacheDir/exports/` に UTF-8 で上書き、`FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)` の文字列を返す、内側で `withContext(Dispatchers.IO)`、ファイル名は `[A-Za-z0-9_-]+\.csv` の許可リストと正規化パスの確認）。`AndroidManifest.xml` に `<provider>`（`exported=false`、`grantUriPermissions=true`）、新規 `res/xml/file_paths.xml`（`cache-path name="exports" path="exports/"` だけ）。（US1.1 AC1.1.3・AC1.1.6、NFR5.1〜5.4、NFR1.1、C2・C5）
- [x] **Step 6: Exporter のテスト** — `app/src/test/java/com/abekazuki/koelog/data/export/AndroidCsvFileExporterTest.kt`（Robolectric）。6 件: `exports/` にファイルができ中身が一致する / 同じ名前で 2 回書くと上書きされる / 返る URI が `content://com.abekazuki.koelog.fileprovider/exports/koelog_20261205.csv` / `../x.csv` は例外 / `a/b.csv` と `a\b.csv` は例外 / 空の名前と `.csv` 以外は例外。
- [x] **Step 7: ViewModel に書き出しを足す** — `ui/analytics/ExportState.kt` に `data class ExportState(isExporting, result)` と `sealed interface ExportResult { data class Ready(val uri: String); data object NoRecords; data object Failed }`。`AnalyticsViewModel` のコンストラクタを `(repository, csvFileExporter, today: () -> LocalDate = { LocalDate.now() }, ioDispatcher: CoroutineDispatcher = Dispatchers.IO)` にし、`exportState: StateFlow<ExportState>`、`exportCsv()`（`compareAndSet` で二重開始を防ぎ、開始時に前の結果を消す。読み出し・組み立て・書き込みは `withContext(ioDispatcher)`。0 件は `NoRecords`、`CancellationException` は投げ直し、それ以外の例外は `Failed`）、`onExportResultHandled()` を足す。既存の 7 つの `StateFlow` は変えない。（US1.1 AC1.1.2・AC1.1.5、US1.2 AC1.2.1・AC1.2.2、NFR2.1〜2.4、NFR3.1、C3）
- [x] **Step 8: ViewModel のテスト** — `app/src/test/java/com/abekazuki/koelog/ui/analytics/AnalyticsViewModelTest.kt`。テストの中に、書き出しに要る `getAllSessions()` だけを返す偽の Repository と、`FakeCsvFileExporter`（呼ばれた引数を記録し、URI を返すか指定の例外を投げる）を置く。7 件: 成功で `Ready(uri)` / `export` に `koelog_20261205.csv` と CSV が渡る / `ioDispatcher` を進めるまで読み出しも `export` も呼ばれない（メインで処理しない） / 書き出し中の 2 回目は無視され `export` は 1 回 / 0 件で `NoRecords`、`export` は呼ばれない / `IOException` で `Failed`、`isExporting` は false / `onExportResultHandled()` で結果が消え、次の `exportCsv()` で新しい書き出しが始まる。
- [x] **Step 9: 共有の Intent** — `ui/analytics/ShareIntent.kt` に `fun buildShareIntent(uri: Uri): Intent`（`ACTION_SEND`、`text/csv`、`EXTRA_STREAM`、`ClipData`、読み取りフラグを付け、`createChooser(…, "CSV を共有")` で包む）。テスト `app/src/test/java/com/abekazuki/koelog/ui/analytics/ShareIntentTest.kt`（Robolectric）3 件: chooser の中の Intent の action と type / `EXTRA_STREAM` と `clipData` に URI がある / 読み取りフラグがあり書き込みフラグが無い。（AC1.1.1・AC1.1.3、NFR5.3、C5）
- [x] **Step 10: 画面と配線** — `KoeLogApplication` に `val csvFileExporter: CsvFileExporter by lazy { AndroidCsvFileExporter(this) }`。`MainActivity` から `KoeLogApp(repository, csvFileExporter)` に渡し、分析タブで `AnalyticsViewModel(repository, csvFileExporter)` を作り、`AnalyticsScreen(viewModel, snackbarHostState)` に共有の `SnackbarHostState` を渡す。`AnalyticsScreen` は既存の `Column` の先頭に右寄せの `ExportCsvButton`（`OutlinedButton`、`Icons.Default.Share` + 「CSV で書き出す」、`isExporting` のあいだ無効）を置く。`LaunchedEffect(exportState.result)` で `Ready` なら `buildShareIntent(Uri.parse(uri))` を `startActivity`（`ActivityNotFoundException` は捕まえる）してから `onExportResultHandled()`、`NoRecords`・`Failed` は U3 まで `onExportResultHandled()` だけを呼ぶ。0 件の案内の画面は変えない（U3）。（US1.1 AC1.1.1、C4）
- [x] **Step 11: README を更新する** — 構成図に `data/export/`（`CsvFileExporter`）と `FileProvider` を足し、設計判断に「CSV は FileProvider で共有し、公開はキャッシュの `exports/` だけ」「書き出しの結果は状態で持ち、画面が処理したら消す」を足し、画面構成の分析画面に「CSV で書き出す」ボタンを足す（`CLAUDE.md`「Git と PR」）。
- [x] **Step 12: ビルドとテスト、コミット** — `unit-test-instructions.md` の Unit 用コマンドと、`JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew testDebugUnitTest assembleDebug --console=plain` を実行し、出力の `BUILD SUCCESSFUL` で判断する（パイプしない）。通ったら `Add: 分析画面から CSV を書き出して共有シートで送る薄い版を追加` でコミットする（本文に何を・なぜ）。

## Assumptions

- Step 8: 偽の Repository は `RecordViewModelTest.kt` の private な `FakeRepository` を切り出さず、`AnalyticsViewModelTest.kt` の中に専用のものを置く。既存の偽物は保存の検証に特化しており、切り出すと既存のテストに手を入れることになるため（Functional Design では「切り出す」と書いていたものを変える）。
- Step 12: コミットに含めるのはアプリのコードと README だけにする。`aidlc/` の作業記録（`main` 上で未コミットの `team.md`・`project.md` の変更など）はこの PR に入れない。
- Step 10: 共有シートの起動に失敗したとき（`ActivityNotFoundException`）は、U1 では結果を消すだけにする。U3 で失敗の Snackbar にそろえるかを決める。

## Testing Contract

```json
{
  "version": 1,
  "methodology": "custom",
  "source": "team",
  "ordering": "Android に依存しない純粋関数（CSV の組み立てやカンマ・改行・ダブルクォートのエスケープなどの計算）はテストを先に書いて失敗を確かめてから実装し、それ以外の層（ファイル書き出し・共有・ViewModel・Repository）は実装してから同じコミットでテストを書いて実行する。",
  "scope": "classic",
  "test_strategy": "standard",
  "project_type": "brownfield",
  "applicable_notes": [
    {
      "layer": "org",
      "text": "We treat tests as a first-class deliverable in every Bolt. The specific\nmethodology (TDD, BDD, ATDD, or classic test-after) is affirmed at\npractices-discovery and recorded in `team.md` under this heading with explicit\n`Methodology` and `Ordering` fields; Code Generation resolves those fields\nindependently from coverage, tooling, and scope notes.\n\nWhen no posture has been affirmed, our default per scope is:\n- **Methodology**: test-after\n- **Ordering**: implement each applicable testable layer, then write and run\n  that layer's tests.\n- `mvp`, `enterprise`, `feature`, `infra` add an 80% line-coverage\n  floor and CI execution before merge.\n- `bugfix`, `security-patch` add a targeted regression for the specific\n  bug/vulnerability and require the existing suite to remain green.\n- `express` uses the Minimal strategy: requirement-driven unit tests (one per\n  requirement, with a happy-path floor per component); existing tests remain\n  green.\n- `poc`, `refactor`, `workshop`, `classic` add no extra new-test floor and require the\n  existing suite to remain green.\n\nThe active `Test Strategy` still applies in every scope and determines test\nvolume/types. Scope floors are additive; they never reduce or replace the\nselected strategy.\n\nBuild and Test verifies defined coverage floors and affirmed quality targets;\nthey may not be weakened to make a step pass.\n\nAffirm a stricter posture in `team.md` if the team commits to one."
    },
    {
      "layer": "team",
      "text": "- **Methodology**: custom\n- **Ordering**: Android に依存しない純粋関数（CSV の組み立てやカンマ・改行・ダブルクォートのエスケープなどの計算）はテストを先に書いて失敗を確かめてから実装し、それ以外の層（ファイル書き出し・共有・ViewModel・Repository）は実装してから同じコミットでテストを書いて実行する。\n- **Methodology evidence**: これまでは実装とテストを同じコミットに入れる test-after だった（#25 の T2〜T5、#19、#20）。インタビュー Q3 で「計算の部分だけはテストを先に、ほかは後に」を選んだため、2 つの進め方を組み合わせる `custom` とした。エスケープのような境界の多い計算は、例を先に並べると漏れにくい。\n- テストは JUnit4 で `app/src/test/` に置き、テスト名は日本語のバッククォート名にする（例: `` `今日未練習でも昨日まで続いていれば連続は途切れない` ``）。\n- 計算ロジックは Room や Android に依存しない純粋関数に切り出し、境界値（空・同日に複数件・区切り文字や改行を含む値など）を押さえたユニットテストを書く。\n- DB に触る処理は、Robolectric で本物の Room（メモリ上の DB）を使ってテストする。ViewModel は `kotlinx-coroutines-test` と、Repository を実装した偽物（`FakeRepository`）でテストする。\n- ビルドとテストは `JAVA_HOME` に Android Studio 同梱の JDK を指定して `./gradlew testDebugUnitTest assembleDebug --console=plain` で行い、成否は出力の `BUILD SUCCESSFUL` で判断する。\n- カバレッジ: 数値の下限は設けず、計測もしない（インタビュー Q4）。新しい計算には境界値付きのユニットテストを書き、既存のテストはすべて通り続けることを条件にする。\n- 画面（Composable）のテストと instrumented test は書かない。UI を変えたら、PR の「未確認」欄にエミュレータで確かめてほしい点を書く。\n- CI は無い。PR 作成前の Hook がビルドとユニットテストを毎回実行し、通らなければ PR を作らせない。"
    }
  ],
  "obligations": {
    "strategy": "standard",
    "strategy_volume": [
      "Five to eight tests per component.",
      "Unit tests plus integration tests for key boundaries.",
      "Add E2E, performance, or security tests when requirements demand them."
    ],
    "scope_floor": [
      "Keep the existing test suite green.",
      "This scope adds no extra new-test floor beyond the selected test strategy."
    ],
    "combination_rule": "Apply every selected-strategy obligation and every scope-floor obligation; neither replaces the other, and a targeted scope regression may add the narrowest necessary test type beyond the strategy default."
  },
  "plan_profile": {
    "methodology": "custom",
    "runner_step": "Verify the existing test runner/configuration and record the exact unit-scoped command.",
    "runner_ready_before_first_test": true,
    "testable_layers": [
      "Data model / database behavior",
      "Repository / data access",
      "Business logic",
      "API / endpoint",
      "Frontend behavior"
    ],
    "steps": [
      "Project structure and production configuration skeleton.",
      "Verify the existing test runner/configuration and record the exact unit-scoped command.",
      "Custom ordering - Android に依存しない純粋関数（CSV の組み立てやカンマ・改行・ダブルクォートのエスケープなどの計算）はテストを先に書いて失敗を確かめてから実装し、それ以外の層（ファイル書き出し・共有・ViewModel・Repository）は実装してから同じコミットでテストを書いて実行する。",
      "Implementation and tests - preserve that exact ordering; do not convert it to layer-local TDD.",
      "Environment/build configuration.",
      "Documentation and traceability."
    ]
  },
  "input_sha256": "sha256:e0aad3d9ce65a42e572dd86f5e572e2103f101b28dfd2c5aeb48cee1195db4ce",
  "contract_sha256": "sha256:829d2c664c00a08cbed0e3639c6601e70fb694a0fb6ca05ccab23a86ab4a252b"
}
```
