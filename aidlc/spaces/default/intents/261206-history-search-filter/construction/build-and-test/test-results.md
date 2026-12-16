# Test Results — 履歴の単語検索とアクセント型での絞り込み

実行日: 2026-12-16。ブランチ `feature/history-search-filter`（HEAD `bdc2f7b`）。実行場所: macOS のローカル JVM（Robolectric を含む JUnit4）。

## ビルド

| コマンド | 結果 |
|---|---|
| `JAVA_HOME=... ./gradlew testDebugUnitTest assembleDebug --console=plain` | `BUILD SUCCESSFUL`（44 タスク、テストは入力が変わっていないため UP-TO-DATE） |

## ユニットテスト

| コマンド | 結果 |
|---|---|
| `unit-test-instructions.md` の「この作業のテストの実行」（6 クラスを `--tests` で指定） | `BUILD SUCCESSFUL`、`testDebugUnitTest` を実行 |
| `JAVA_HOME=... ./gradlew testDebugUnitTest --rerun --console=plain`（全体をキャッシュなしでやり直し） | `BUILD SUCCESSFUL` |

全体の集計（`app/build/test-results/testDebugUnitTest/*.xml`、16 クラス）:

| 合計 | 成功 | 失敗 | エラー | スキップ |
|---|---|---|---|---|
| 199 | 199 | 0 | 0 | 0 |

今回追加・変更したテスト: `AccentGroupTest` 5、`LikeEscapeTest` 4、`PracticeSessionRepositoryImplTest` +8（合計 25）、`HistoryViewModelTest` 5（新規）。合わせて 22 件を追加。既存のテストはすべて通過。

失敗の詳細: なし。

## カバレッジ

計測しない（team.md の Testing Posture: 数値の下限は設けず、計測もしない）。代わりに要件ごとのテストの有無を `cross-unit-traceability.md` で確かめた。

## Target Verification Matrix

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| TC-STRATEGY-1 | `code-generation-plan.md` の Testing Contract（strategy minimal） | 要件ごとに少なくとも 1 つのテスト、コンポーネントごとに正常系のユニットテスト 1 つ以上 | FR1〜FR4・NFR1〜NFR4 のすべてにテストか実装の対応あり（Composable の FR2.1・FR3.3 は実装で対応） | `cross-unit-traceability.md`（未対応 0） | build-and-test | Met |
| TC-SCOPE-1 | Testing Contract の scope_floor（express） | 既存のテストがすべて通り続ける | 199 件中 199 件成功 | 上の `--rerun` の実行 | build-and-test | Met |
| TC-CI-1 | Testing Contract / org.md（CI で実行） | — | 計画に CI Pipeline は無く、express の scope_floor にも CI の義務は無い | `aidlc-state.md` | build-and-test | N/A（the plan runs no CI Pipeline） |
| REQ-NFR2 | `requirements.md` NFR2 | DB スキーマを変えない（version 3） | `KoeLogDatabase.kt`・`Migrations.kt`・`entity/` は origin/main と差分なし、`version = 3` | `git diff --stat origin/main..HEAD -- …`（出力なし） | build-and-test | Met |

## 実行していないもの

- Composable（アクセント型チップの見た目・操作、検索ボックスのラベル、0 件の文言）: team.md の方針で Composable のテストと instrumented test は書かない。PR の「未確認」欄に書いて、エミュレータで本人に確かめてもらう
