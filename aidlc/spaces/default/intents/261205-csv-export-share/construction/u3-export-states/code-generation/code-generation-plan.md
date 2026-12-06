# Code Generation Plan — U3 u3-export-states（書き出し中・記録なし・失敗の見せ方）

## Summary

- Builds: 書き出し中の回転表示と「書き出し中…」、記録 0 件と失敗の Snackbar、共有シートを開けないときの Snackbar、0 件の案内の下のボタン、失敗の原因のログ、書き出すたびに前の CSV を消す掃除
- Touches: `data/export/AndroidCsvFileExporter.kt`・`data/export/CsvFileExporter.kt`（KDoc）・`ui/analytics/AnalyticsViewModel.kt`・`ui/analytics/AnalyticsScreen.kt`・`README.md`
- Tests: 既存の 2 つのテストファイルに足す。`AndroidCsvFileExporterTest` に掃除の 6 件、`AnalyticsViewModelTest` に 4 件

実装するストーリー: US1.2（AC1.2.3）、US3.1（AC3.1.1・AC3.1.2）、US3.2（AC3.2.1〜AC3.2.3）。設計: `functional-design/functional-spec.md`・`frontend-components.md`・`functional-design-questions.md`（Q1: A）、`nfr-design/performance-design.md`・`security-design.md`・`logical-components.md`、約束 C2〜C4。

テストの進め方は Testing Contract（methodology: custom）に従う: この Unit に Android に依存しない純粋関数は無いので、どの層も実装してから同じコミットでテストを書いて実行する。画面（Composable）のテストは書かない。

## Steps

- [x] **Step 1: ブランチを確かめる** — `feature/csv-export` の上にいて、`git log origin/main..HEAD` が `6d8c9ed`・`d856473`・`0256a29` の 3 つだけであることを確かめる。（全体）
- [x] **Step 2: テストの実行環境を確かめる** — 既存の JUnit4・Robolectric・`kotlinx-coroutines-test` のまま。`unit-test-instructions.md` の Unit 用コマンドで、今の 2 つのテストクラス（6 件・7 件）が通ることを確かめる。設定ファイルの変更は無い。
- [x] **Step 3: 古い CSV の掃除を実装する** — `AndroidCsvFileExporter.export()` の `file.writeText(...)` のあとに private な `deleteOtherCsvFiles(dir, keep)` を呼ぶ。対象は `dir.listFiles()`（`null` なら何もしない）のうち、`isFile`・名前が `.csv` で終わる・`keep.name` と違う・`canonicalFile.parentFile == dir.canonicalFile` のものだけ。`delete()` の `false` や例外は `Log.w`（ファイル名だけ）に残して続ける。`CsvFileExporter` の KDoc に「書けたあと `exports/` のほかの CSV を消す」を足す（形は変えない）。（UC4、NFR2.6・NFR5.5〜5.7・NFR3.8、C2）
- [x] **Step 4: 掃除のテスト** — `AndroidCsvFileExporterTest.kt` に 6 件: 前の日付の CSV が消え新しい 1 つだけ残る / 同じ名前で 2 回書いても 1 つ / `memo.txt` と `old.csv` という名前のフォルダは残る / 不正な名前（`../x.csv`）では前の CSV が消えない / 今日の名前のフォルダを置いて書き込みを失敗させると例外になり前の CSV が残る / `exports/` の外の CSV を指すシンボリックリンク `link.csv` を作っても外の CSV が残る（`Files.createSymbolicLink` が使えない環境では `Assume` で飛ばす）。
- [x] **Step 5: ViewModel の失敗のログ** — `AnalyticsViewModel.exportCsv()` の `catch (e: Exception)` に `Log.w(TAG, "CSVの書き出しに失敗しました", e)` を足す。ほかは変えない。（UC3、NFR3.8）
- [x] **Step 6: ViewModel のテスト** — `AnalyticsViewModelTest.kt` に 4 件: `NoRecords` のあと次の `exportCsv()` で新しい書き出しが始まる / `Failed` のあと次の `exportCsv()` で書き出しをやり直せ、成功すれば `Ready` / 結果を処理する前でも次の `exportCsv()` が始まり前の結果が消える / 失敗しても偽の Repository の書き込み系の関数が呼ばれない（AC1.2.3、AC3.2.2、AC3.2.3、NFR3.7。偽の Repository に書き込みの呼び出しを数える仕組みが無ければ足す）。
- [x] **Step 7: 画面** — `AnalyticsScreen.kt`:
  - `ExportCsvButton` に回転表示（`isExporting` のときアイコンの代わりに `CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)`、文言「書き出し中…」、押せない）。
  - 結果の処理: `rememberCoroutineScope()` で、`NoRecords` は「書き出す記録がありません」、`Failed` は「書き出しに失敗しました。もう一度お試しください」を、出ている Snackbar を消してから出し始め、すぐ `onExportResultHandled()`。`Ready` の `startActivity` の `catch` を `Exception` に広げ、`Log.w` と失敗の Snackbar。`finally` の `onExportResultHandled()` は残す。
  - データなしの案内（`Box`）の下に、同じ `ExportCsvButton` を中央に置く。
  - `snackbarHostState` の `@Suppress("UNUSED_PARAMETER")` と、U1・U3 の暫定コメントを消す。
  （UC1〜UC3、AC3.1.2・AC3.2.1、NFR2.7・NFR2.8、C3・C4）
- [x] **Step 8: README を更新する** — 設計判断の CSV の行に「書き出すたびに、書けたあとで `exports/` の前の CSV を消す（最新の 1 つだけ残す）」を足す。画面構成の分析画面に「書き出し中は回転表示、記録 0 件と失敗は Snackbar、データが無いときも案内の下にボタン」を足す。（`CLAUDE.md`「Git と PR」）
- [x] **Step 9: ビルドとテスト、コミット** — Unit 用のコマンドと、`JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew testDebugUnitTest assembleDebug --console=plain` を実行し、出力の `BUILD SUCCESSFUL` で判断する（パイプしない）。既存のテストがすべて通ることを確かめる。通ったら `Add: CSV 書き出しの途中・記録なし・失敗の見せ方と古い CSV の掃除を追加` でコミットする（本文に何を・なぜ）。`aidlc/` と `.claude/` はコミットしない。

## Assumptions

- Step 4: シンボリックリンクのテストは、テストを動かす環境でリンクが作れないときは飛ばす（`security-design.md`）。
- Step 6: 偽の Repository に書き込みの呼び出しを数える仕組みが無ければ、`AnalyticsViewModelTest.kt` の中の偽物に足す（テストの中だけの変更）。
- Step 7: Snackbar の文言と回転表示の大きさは画面案のまま。後から 1 か所で変えられる。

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
