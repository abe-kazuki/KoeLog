# Code Quality Assessment

## テスト

- ユニットテスト 12 ファイル・約 177 件（`app/src/test/`、JUnit4、日本語のバッククォート名）。instrumented test と Composable のテストは書かない方針
- 純粋関数: `PracticeLogCsvTest`(32), `RecordUiStateTest`(39), `SessionChangesTest`(14), `PracticeStatsTest`(12), `HistoryPeriodTest`(7), `SessionSummaryTest`(3), `ExercisePresetTest`(2)
- DB: `PracticeSessionRepositoryImplTest`(17) が Robolectric + `Room.inMemoryDatabaseBuilder` で本物の SQL・トランザクション・外部キーを確かめる
- ViewModel: `RecordViewModelTest`(25)、`AnalyticsViewModelTest`(11)。どちらもファイル内に private な `FakeRepository` を持つ（重複）
- その他: `AndroidCsvFileExporterTest`(12)、`ShareIntentTest`(3)
- 欠けているもの: `HistoryViewModel` のテスト、DAO の検索・期間クエリ（`search` / `searchBetween` など）を直接確かめるテスト（期間は Repository テストで一部確認）、Migration のテスト
- カバレッジの計測・下限: なし（チームの方針）

## 静的解析・CI

- Lint / フォーマッタ: ktlint・detekt なし。`kotlin.code.style=official`、Android Lint はデフォルト
- CI: なし。代わりに PR 作成前の Hook `.claude/hooks/pre-pr-check.sh` が `main` 上でないこと・未コミットが無いこと・ビルドとユニットテストの成功を確かめる。PR 前の自己点検にはレビュー専用サブエージェント `koelog-reviewer` を使う

## ドキュメント

- `README.md` が充実（構成図・データの流れ・設計判断の表・画面構成）。機能追加と同じコミットで更新するルールがあり、今回のスキャンでもコードと一致していた
- KDoc・コメントは「なぜ」を日本語で短く書いており、判断の理由が追いやすい
- `docs/session-edit/` に要件 → 設計 → タスク → レビューの記録がある

## 簡易評価（good / fair / poor）

| 観点 | 評価 | 根拠 |
|---|---|---|
| 命名の明確さ | good | 命名規約（`〜Screen` / `〜ViewModel` / `〜Entity` / `〜Row`）が一貫 |
| 関数の大きさ | good | ロジックは小さな純粋関数に分割。大きいのは Composable（`SessionForm.kt` 403 行、`AnalyticsScreen.kt` 365 行） |
| エラー処理 | good | 件数を `check()` で確かめて取り消し、`SessionNotFoundException`、CSV 失敗はログ + 状態。例外: `AccentType.fromCode()` が未知コードで落ちる |
| テストの有無 | fair | 計算・DB・主要 ViewModel は厚いが、履歴の ViewModel と検索クエリが薄い |
| 重複 | fair | 履歴の取得が条件の組み合わせごとに 4 本ずつ（DAO・Repository）、`FakeRepository` が 2 か所 |
| デッドコード | good | TODO/FIXME/HACK 0 件、コメントアウトされたコードは見当たらない |

## 技術的負債

1. 履歴の絞り込みが「条件の組み合わせごとにメソッド」方式（`PracticeSessionDao` 4 クエリ・Repository 4 メソッド・`HistoryViewModel` の `when` 4 分岐）。条件を足すと倍々に増える — 今回のインテントで直接ぶつかる
2. 検索の `LIKE` が `%` `_` をエスケープしない（`PracticeSessionDao.kt:40,60`）
3. `exportSchema = false` で Migration のテストが無い（`KoeLogDatabase.kt:18`）
4. `AccentType.fromCode()` が未知のコードで例外（`AccentType.kt:13-14`）
5. `mistakes` の索引は `sessionId` のみ。件数が少ない個人アプリのため現状は問題になりにくい
6. `AnalyticsViewModel.practiceStats` が注入された `today` を使っていない（`AnalyticsViewModel.kt:67`）
7. `MainActivity.viewModelFactory` の `@Suppress("UNCHECKED_CAST")`（手動 DI のための意図的なもの）
